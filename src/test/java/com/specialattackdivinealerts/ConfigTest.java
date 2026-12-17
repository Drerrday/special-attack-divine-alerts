package com.specialattackdivinealerts;

import java.util.concurrent.ScheduledExecutorService;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.*;
import org.mockito.junit.MockitoJUnitRunner;
import static org.mockito.Mockito.*;
import static org.junit.Assert.*;

@RunWith(MockitoJUnitRunner.class)
public class ConfigTest
{
    @Mock ScheduledExecutorService executor;

    @Test public void runeLiteProfileRoundTrip()
    {
        ConfigManager manager = mock(ConfigManager.class, withSettings()
            .useConstructor(null, executor, null, null, null, null, null, null)
            .defaultAnswer(CALLS_REAL_METHODS));
        String group = "specialattackdivinealerts";
        // Replace only profile storage. Exercise RuneLite's serializer and config proxy.
        java.util.Map<String, String> profile = new java.util.HashMap<>();
        doAnswer(i -> profile.put(i.getArgument(2), i.getArgument(3)))
            .when(manager).setConfiguration(eq(group), isNull(), anyString(), anyString());
        doAnswer(i -> profile.get((String)i.getArgument(1)))
            .when(manager).getConfiguration(eq(group), anyString());
        manager.setConfiguration(group, "sound50", SoundSelection.Short);
        manager.setConfiguration(group, "enable25", false);
        manager.setConfiguration(group, "seconds", 19);
        SpecialAttackDivineAlertsConfig config = manager.getConfig(SpecialAttackDivineAlertsConfig.class);
        assertEquals(SoundSelection.Short, config.sound50());
        assertEquals(SoundSelection.Full, config.sound75());
        assertFalse(config.enable25());
        assertEquals(19, config.seconds());
        assertEquals(100, config.volume());
        assertTrue(config.divine());
        assertTrue(config.special());
    }
}
