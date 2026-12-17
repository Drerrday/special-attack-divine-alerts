package com.specialattackdivinealerts;

import java.awt.Toolkit;
import java.awt.event.MouseEvent;
import javax.swing.JCheckBox;
import javax.swing.SwingUtilities;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.ProfileChanged;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.mockito.*;
import org.mockito.junit.MockitoJUnitRunner;
import static org.mockito.Mockito.*;

@RunWith(MockitoJUnitRunner.class)
public class PreviewTest
{
    @Mock AlertSoundManager audio;
    @Mock SpecialAttackDivineAlertsConfig config;
    @InjectMocks SpecialAttackDivineAlertsPlugin plugin;

    @Test public void bothClicksPreviewButProfileSwitchCancels() throws Exception
    {
        when(config.target()).thenReturn(AlertTarget.SPEC75);
        JCheckBox box = new JCheckBox();
        box.setSize(30, 30);
        box.addActionListener(action -> {
            ConfigChanged event = new ConfigChanged();
            event.setGroup("specialattackdivinealerts");
            event.setKey("preview");
            event.setNewValue(Boolean.toString(box.isSelected()));
            plugin.onConfigChanged(event);
            if (box.getName() != null) plugin.onProfileChanged(new ProfileChanged());
        });
        for (int i = 0; i < 3; i++)
        {
            if (i == 2) box.setName("switch profile");
            for (int id : new int[]{MouseEvent.MOUSE_PRESSED, MouseEvent.MOUSE_RELEASED})
                Toolkit.getDefaultToolkit().getSystemEventQueue().postEvent(new MouseEvent(
                    box, id, System.currentTimeMillis(), 0, 10, 10, 1, false, MouseEvent.BUTTON1));
            SwingUtilities.invokeAndWait(() -> {});
            SwingUtilities.invokeAndWait(() -> {});
            verify(audio, times(Math.min(i + 1, 2))).play(75, config);
        }
    }
}
