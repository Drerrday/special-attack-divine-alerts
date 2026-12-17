package com.specialattackdivinealerts;

import java.io.File;
import net.runelite.client.config.ConfigManager;
import org.junit.Test;
import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

public class SoundPickerTest
{
    @Test public void eachButtonUpdatesOnlyItsOwnPathAndMode()
    {
        String group = "specialattackdivinealerts";
        File wav = new File("my sound.wav");
        String[] keys = {"25", "50", "75", "100", "divine"};
        assertEquals(keys.length, AlertTarget.values().length);
        for (int i = 0; i < keys.length; i++)
        {
            ConfigManager config = mock(ConfigManager.class);
            AlertTarget.values()[i].select(config, wav);
            verify(config).setConfiguration(group, i == 4 ? "divinePath" : "path" + keys[i], wav.getAbsolutePath());
            if (i == 4)
                verify(config).setConfiguration(group, "warning", DivineSoundSelection.Custom);
            else
                verify(config).setConfiguration(group, "sound" + keys[i], SoundSelection.Custom);
            verifyNoMoreInteractions(config);
        }
    }

    @Test public void previewUsesMatchingRecording()
    {
        SpecialAttackDivineAlertsConfig config = new SpecialAttackDivineAlertsConfig() {};
        String[] names = {"Spec25perc.wav", "Spec50perc.wav", "Spec75perc.wav", "spec100perc.wav", "DivineExpire.wav"};
        for (AlertTarget target : AlertTarget.values())
            assertEquals(names[target.ordinal()], Recording.choose(target.percent, config).resource);
    }
}
