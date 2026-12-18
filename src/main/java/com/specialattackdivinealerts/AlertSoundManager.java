package com.specialattackdivinealerts;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import net.runelite.client.audio.AudioPlayer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

final class AlertSoundManager implements AutoCloseable
{
    private static final Logger LOG = LoggerFactory.getLogger(AlertSoundManager.class);
    private final Lane special;
    private final Lane divine;

    AlertSoundManager(AudioPlayer player)
    {
        special = new Lane(player);
        divine = new Lane(player);
    }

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

    // Each category has one pending slot. RuneLite owns clips once playback starts.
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

        private final AudioPlayer player;
        private final Deque<Long> finishes = new ArrayDeque<>();

        Lane(AudioPlayer player)
        {
            this.player = player;
            worker.allowCoreThreadTimeOut(true);
        }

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
                    long now = System.nanoTime();
                    finishes.removeIf(end -> now - end >= 0);
                    if (finishes.size() >= 2) return;
                    InputStream stream = sample.stream(volume);
                    if (token != generation) return;
                    player.play(stream, 0f);
                    finishes.add(System.nanoTime() + sample.durationNanos());
                    deviceError = false;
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
        final byte[] bytes;
        final int rate, channels, offset, length;

        Sample(String key, byte[] bytes, int rate, int channels, int offset, int length)
        {
            this.key = key;
            this.bytes = bytes;
            this.rate = rate;
            this.channels = channels;
            this.offset = offset;
            this.length = length;
        }

        long durationNanos()
        {
            return TimeUnit.SECONDS.toNanos(length) / (rate * channels * 2);
        }

        InputStream stream(int volume)
        {
            if (volume >= 100) return new ByteArrayInputStream(bytes);
            byte[] adjusted = bytes.clone();
            scale(adjusted, offset, length, volume);
            return new ByteArrayInputStream(adjusted);
        }
    }

    // Validate the supported PCM subset and locate samples for software volume.
    // Preserve the RIFF header and metadata for RuneLite's decoder.
    private static Sample decode(InputStream raw, String key) throws IOException
    {
        final int max = 3 * 1024 * 1024;
        byte[] bytes;
        try (InputStream input = Objects.requireNonNull(raw))
        {
            bytes = input.readNBytes(max + 1);
        }
        ByteBuffer b = ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN);
        if (bytes.length < 44 || bytes.length > max || b.getInt(0) != 0x46464952
            || b.getInt(8) != 0x45564157 || b.getInt(4) != bytes.length - 8)
            throw new IOException("Invalid RIFF WAVE");
        int rate = 0, channels = 0;
        for (int pos = 12; pos <= bytes.length - 8;)
        {
            int id = b.getInt(pos);
            int size = b.getInt(pos + 4);
            pos += 8;
            if (size < 0 || size > bytes.length - pos) throw new IOException("Truncated chunk");
            if (id == 0x20746d66) // fmt
            {
                if (size < 16 || rate != 0) throw new IOException("Invalid format chunk");
                channels = b.getShort(pos + 2);
                rate = b.getInt(pos + 4);
                if (b.getShort(pos) != 1 || channels < 1 || channels > 2
                    || (rate != 44100 && rate != 48000) || b.getShort(pos + 14) != 16
                    || b.getShort(pos + 12) != channels * 2 || b.getInt(pos + 8) != rate * channels * 2)
                    throw new IOException("Unsupported PCM format");
            }
            else if (id == 0x61746164) // data
            {
                if (rate == 0 || size == 0 || size > 15 * rate * channels * 2 || size % (channels * 2) != 0)
                    throw new IOException("Invalid sample length");
                return new Sample(key, bytes, rate, channels, pos, size);
            }
            pos += size + (size & 1);
        }
        throw new IOException("Missing audio data");
    }

    static void scale(byte[] data, int offset, int length, int volume)
    {
        int percent = Math.max(0, Math.min(100, volume));
        for (int i = offset; i < offset + length; i += 2)
        {
            int sample = (data[i] & 255) | (data[i + 1] << 8);
            int scaled = sample * percent / 100;
            data[i] = (byte) scaled;
            data[i + 1] = (byte) (scaled >> 8);
        }
    }
}
