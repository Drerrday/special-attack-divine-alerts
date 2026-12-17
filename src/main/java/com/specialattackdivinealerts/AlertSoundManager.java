package com.specialattackdivinealerts;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import javax.sound.sampled.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class AlertSoundManager implements AutoCloseable
{
    private static final Logger LOG = LoggerFactory.getLogger(AlertSoundManager.class);
    private final Lane special = new Lane();
    private final Lane divine = new Lane();

    // Only gameplay events use this gate. Zero identifies the shared divine warning.
    private final Map<Integer, Long> lastTrigger = new HashMap<>();

    void playAutomatic(int threshold, SpecialAttackDivineAlertsConfig config)
    {
        if (config.volume() > 0 && acceptTrigger(threshold, System.nanoTime()))
            play(threshold, config);
    }

    boolean acceptTrigger(int threshold, long now)
    {
        Long previous = lastTrigger.get(threshold);
        if (previous != null && now - previous < TimeUnit.SECONDS.toNanos(10))
            return false;
        lastTrigger.put(threshold, now);
        return true;
    }

    void play(int threshold, SpecialAttackDivineAlertsConfig config)
    {
        int volume = Math.min(100, config.volume());
        if (volume > 0)
            (threshold == 0 ? divine : special).submit(Recording.choose(threshold, config), volume);
    }

    void cancel()
    {
        special.cancel();
        divine.cancel();
    }

    @Override
    public void close()
    {
        cancel();
        special.worker.shutdownNow();
        divine.worker.shutdownNow();
    }

    // Each category can interrupt itself, but cannot starve the other category.
    static final class Lane
    {
        final ThreadPoolExecutor worker = new ThreadPoolExecutor(1, 1, 10, TimeUnit.SECONDS,
            new ArrayBlockingQueue<>(1), task -> {
                Thread thread = new Thread(task, "Special and divine audio");
                thread.setDaemon(true);
                return thread;
            }, new ThreadPoolExecutor.DiscardOldestPolicy());
        private volatile long generation;
        private final Map<String, Sample> defaults = new HashMap<>();
        private final Map<String, Sample> overrides = new HashMap<>();
        private final Map<String, String> failures = new HashMap<>();
        private boolean deviceError;

        Lane() { worker.allowCoreThreadTimeOut(true); }

        void cancel()
        {
            generation++;
            worker.getQueue().clear();
        }

        void submit(Recording recording, int volume)
        {
            long token = ++generation;
            worker.execute(() -> {
                try
                {
                    Sample sample = resolve(recording);
                    if (token != generation) return;
                    byte[] data = scale(sample.bytes, volume);
                    try (SourceDataLine line = AudioSystem.getSourceDataLine(sample.format))
                    {
                        line.open(sample.format, 8192);
                        line.start();
                        for (int offset = 0; offset < data.length && generation == token;)
                        {
                            int written = line.write(data, offset, Math.min(4096, data.length - offset));
                            if (written <= 0) break;
                            offset += written;
                        }
                        if (generation == token) line.drain();
                        else line.flush();
                        deviceError = false;
                    }
                }
                catch (Exception e)
                {
                    if (!deviceError) LOG.warn("Alert audio unavailable ({})", e.getClass().getSimpleName());
                    deviceError = true;
                }
            });
        }

        Sample resolve(Recording r) throws Exception
        {
            if (r.custom != null)
            {
                try
                {
                    Path path = Paths.get(r.custom.trim());
                    if (!Files.isRegularFile(path) || !path.toString().toLowerCase(Locale.ROOT).endsWith(".wav"))
                        throw new IOException();
                    String key = path + "|" + Files.getLastModifiedTime(path) + "|" + Files.size(path);
                    Sample sample = overrides.get(r.resource);
                    if (sample == null || !key.equals(sample.key))
                    {
                        sample = decode(Files.newInputStream(path), key);
                        overrides.put(r.resource, sample);
                    }
                    failures.remove(r.resource);
                    return sample;
                }
                catch (Exception e)
                {
                    if (!r.custom.equals(failures.put(r.resource, r.custom)))
                        LOG.warn("Custom WAV unavailable ({}), using {}", e.getClass().getSimpleName(), r.resource);
                }
            }
            Sample sample = defaults.get(r.resource);
            if (sample == null)
            {
                sample = decode(AlertSoundManager.class.getResourceAsStream("/sounds/" + r.resource), r.resource);
                defaults.put(r.resource, sample);
            }
            return sample;
        }
    }

    static final class Sample
    {
        final String key;
        final AudioFormat format;
        final byte[] bytes;

        Sample(String key, AudioFormat format, byte[] bytes)
        {
            this.key = key;
            this.format = format;
            this.bytes = bytes;
        }
    }

    private static Sample decode(InputStream raw, String key) throws Exception
    {
        try (BufferedInputStream stream = new BufferedInputStream(Objects.requireNonNull(raw)))
        {
            stream.mark(16);
            if (new DataInputStream(stream).readInt() != 0x52494646) throw new IOException();
            stream.reset();
            try (AudioInputStream input = AudioSystem.getAudioInputStream(stream))
            {
                AudioFormat f = input.getFormat();
                long frames = input.getFrameLength();
                if (!AudioFormat.Encoding.PCM_SIGNED.equals(f.getEncoding()) || f.isBigEndian()
                    || f.getSampleSizeInBits() != 16 || f.getChannels() < 1 || f.getChannels() > 2
                    || f.getFrameSize() != 2 * f.getChannels() || frames <= 0
                    || (f.getSampleRate() != 44100 && f.getSampleRate() != 48000)
                    || frames > f.getSampleRate() * 15)
                    throw new UnsupportedAudioFileException();
                byte[] bytes = new byte[(int) frames * f.getFrameSize()];
                new DataInputStream(input).readFully(bytes);
                return new Sample(key, f, bytes);
            }
        }
    }

    static byte[] scale(byte[] original, int volume)
    {
        int percent = Math.max(0, Math.min(100, volume));
        if (percent == 100) return original;
        byte[] copy = new byte[original.length];
        for (int i = 0; i < copy.length; i += 2)
        {
            int sample = (original[i] & 255) | (original[i + 1] << 8);
            int scaled = sample * percent / 100;
            copy[i] = (byte) scaled;
            copy[i + 1] = (byte) (scaled >> 8);
        }
        return copy;
    }
}
