package com.specialattackdivinealerts;

import java.nio.file.*;
import net.runelite.client.audio.AudioPlayer;
import static org.mockito.Mockito.*;
import java.util.concurrent.*;
import java.util.jar.JarFile;
import org.junit.*;
import org.junit.rules.TemporaryFolder;
import static org.junit.Assert.*;

public class AudioTest
{
    @Rule public TemporaryFolder folder = new TemporaryFolder();
    private final AudioPlayer player = mock(AudioPlayer.class);
    private final AlertSoundManager.Lane lane = new AlertSoundManager.Lane(player);
    @After public void stop() { lane.worker.shutdownNow(); }

    @Test public void exactMappingsAndJarStreams() throws Exception
    {
        String[] names = {"DivineExpire.wav", "Spec25perc.wav", "spec25 short.wav",
            "Spec50perc.wav", "spec50 short.wav", "Spec75perc.wav", "spec75 short.wav",
            "spec100perc.wav", "spec100 short.wav"};
        try (JarFile jar = new JarFile(System.getProperty("pluginJar")))
        {
            assertEquals(9, jar.stream().filter(e -> e.getName().endsWith(".wav")).count());
            for (int i = 0; i < names.length; i++)
            {
                Recording r = i == 0 ? Recording.choose(0, new SpecialAttackDivineAlertsConfig() {}) :
                    Recording.spec((i + 1) / 2 * 25, i % 2 == 1 ? SoundSelection.Full : SoundSelection.Short, "ignored");
                assertNull(r.custom);
                assertEquals(names[i], r.resource);
                String name = "sounds/" + r.resource;
                try (java.io.InputStream in = jar.getInputStream(jar.getJarEntry(name)))
                {
                    assertArrayEquals(Files.readAllBytes(Paths.get("src/main/resources", name)), in.readAllBytes());
                }
                assertEquals(1, lane.resolve(r).channels);
                assertSame(lane.resolve(r), lane.resolve(r));
            }
        }
    }

    @Test public void mixedSelectionsAndFallback() throws Exception
    {
        Path path = folder.getRoot().toPath().resolve("example.wav");
        SpecialAttackDivineAlertsConfig c = new SpecialAttackDivineAlertsConfig()
        {
            public SoundSelection sound25() { return SoundSelection.Short; }
            public SoundSelection sound75() { return SoundSelection.Custom; }
            public String path75() { return path.toString(); }
            public DivineSoundSelection warning() { return DivineSoundSelection.Custom; }
            public String divinePath() { return path.toString(); }
        };
        assertEquals("spec25 short.wav", Recording.choose(25, c).resource);
        assertEquals("Spec50perc.wav", Recording.choose(50, c).resource);
        Recording spec = Recording.choose(75, c);
        Recording divine = Recording.choose(0, c);
        assertEquals("Spec75perc.wav", lane.resolve(spec).key);
        Files.writeString(path, "broken");
        assertEquals("Spec75perc.wav", lane.resolve(spec).key);
        assertEquals("DivineExpire.wav", lane.resolve(divine).key);
        byte[] data = Files.readAllBytes(Paths.get("src/main/resources/sounds/Spec25perc.wav"));
        java.nio.ByteBuffer header = java.nio.ByteBuffer.wrap(data).order(java.nio.ByteOrder.LITTLE_ENDIAN);
        header.putInt(24, 44100).putInt(28, 88200);
        Files.write(path, data);
        assertEquals(44100, lane.resolve(spec).rate, 0);
        assertArrayEquals(lane.resolve(spec).bytes, lane.resolve(divine).bytes);
        assertSame(lane.resolve(spec), lane.resolve(spec));
    }

    private byte[] scaled(byte[] data, int volume)
    {
        byte[] copy = data.clone();
        AlertSoundManager.scale(copy, 0, copy.length, volume);
        return copy;
    }

    @Test public void forwardsPlayableWavToRuneLite() throws Exception
    {
        Recording r = Recording.spec(25, SoundSelection.Full, "");
        AlertSoundManager.Sample sample = lane.resolve(r);
        lane.submit(r, 50);
        lane.worker.submit(() -> {}).get(5, TimeUnit.SECONDS);
        org.mockito.ArgumentCaptor<java.io.InputStream> in =
            org.mockito.ArgumentCaptor.forClass(java.io.InputStream.class);
        verify(player).play(in.capture(), eq(0f));
        try (javax.sound.sampled.AudioInputStream wav = javax.sound.sampled.AudioSystem.getAudioInputStream(in.getValue()))
        {
            assertArrayEquals(scaled(java.util.Arrays.copyOfRange(sample.bytes, sample.offset,
                sample.offset + sample.length), 50), wav.readAllBytes());
        }
    }

    @Test public void softwareVolume()
    {
        byte[] data = {0, -128, 0, 64};
        assertArrayEquals(new byte[4], scaled(data, 0));
        assertArrayEquals(new byte[]{0, -64, 0, 32}, scaled(data, 50));
        assertArrayEquals(data, scaled(data, 100));
    }

    @Test public void boundedPlaybackAndShutdown() throws Exception
    {
        CountDownLatch hold = new CountDownLatch(1);
        lane.worker.execute(() -> {
            try { hold.await(); }
            catch (InterruptedException e) { Thread.currentThread().interrupt(); }
        });
        for (int i = 0; i < 500; i++)
            lane.submit(Recording.spec(25, SoundSelection.Full, ""), 50);
        assertEquals(1, lane.worker.getQueue().size());
        lane.cancel();
        assertTrue(lane.worker.getQueue().isEmpty());
        stop();
        assertTrue(lane.worker.awaitTermination(2, TimeUnit.SECONDS));
        try (AlertSoundManager manager = new AlertSoundManager(player))
        {
            manager.play(0, new SpecialAttackDivineAlertsConfig() { public int volume() { return 0; } });
        }
    }

    @Test public void independentCooldownsDoNotExtendOnSuppressedEvents()
    {
        try (AlertSoundManager manager = new AlertSoundManager(player))
        {
            long start = -1000L;
            long duration = TimeUnit.SECONDS.toNanos(10);
            for (int target : new int[]{25, 50, 75, 100, 0})
            {
                assertTrue(manager.acceptTrigger(target, start));
                assertFalse(manager.acceptTrigger(target, start));
                assertFalse(manager.acceptTrigger(target, start + duration - 1));
                assertTrue(manager.acceptTrigger(target, start + duration));
            }
        }
    }
}
