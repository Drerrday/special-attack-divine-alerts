package com.specialattackdivinealerts;

import java.io.File;
import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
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
        assertEquals(keys.length, SoundPickerPanel.Target.values().length);
        for (int i = 0; i < keys.length; i++)
        {
            ConfigManager config = mock(ConfigManager.class);
            SoundPickerPanel.Target.values()[i].select(config, wav);
            verify(config).setConfiguration(group, i == 4 ? "divinePath" : "path" + keys[i], wav.getAbsolutePath());
            if (i == 4)
                verify(config).setConfiguration(group, "warning", DivineSoundSelection.Custom);
            else
                verify(config).setConfiguration(group, "sound" + keys[i], SoundSelection.Custom);
            verifyNoMoreInteractions(config);
        }
    }

    @Test public void panelOpensWithoutChangingConfig() throws Exception
    {
        assertEquals(24, ImageIO.read(getClass().getResource("/alert-picker.png")).getWidth());
        ConfigManager manager = mock(ConfigManager.class);
        SwingUtilities.invokeAndWait(() -> new SoundPickerPanel(manager).deactivate());
        verifyNoInteractions(manager);
    }
}
