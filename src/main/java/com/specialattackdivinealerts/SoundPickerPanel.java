package com.specialattackdivinealerts;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.io.File;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.ui.PluginPanel;

final class SoundPickerPanel extends PluginPanel
{
    enum Target
    {
        SPEC25("25% special attack", "path25", "sound25"),
        SPEC50("50% special attack", "path50", "sound50"),
        SPEC75("75% special attack", "path75", "sound75"),
        SPEC100("100% special attack", "path100", "sound100"),
        DIVINE("Divine warning", "divinePath", "warning");

        final String label;
        final String pathKey;
        final String modeKey;

        Target(String label, String pathKey, String modeKey)
        {
            this.label = label;
            this.pathKey = pathKey;
            this.modeKey = modeKey;
        }

        void select(ConfigManager manager, File file)
        {
            String group = "specialattackdivinealerts";
            manager.setConfiguration(group, pathKey, file.getAbsolutePath());
            if (this == DIVINE)
                manager.setConfiguration(group, modeKey, DivineSoundSelection.Custom);
            else
                manager.setConfiguration(group, modeKey, SoundSelection.Custom);
        }
    }

    private volatile boolean active = true;

    SoundPickerPanel(ConfigManager manager)
    {
        setLayout(new BorderLayout());
        JPanel controls = new JPanel(new GridLayout(0, 1, 0, 6));
        controls.add(new JLabel("Choose a local WAV file"));
        for (Target target : Target.values())
        {
            JButton button = new JButton(target.label + "…");
            button.addActionListener(event -> choose(manager, target, button));
            controls.add(button);
        }
        controls.add(new JLabel("Enables Custom Sound."));
        add(controls, BorderLayout.NORTH);
    }

    void deactivate()
    {
        active = false;
    }

    private void choose(ConfigManager manager, Target target, JButton button)
    {
        if (!active) return;
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose WAV for " + target.label);
        chooser.setAcceptAllFileFilterUsed(false);
        chooser.setFileFilter(new FileNameExtensionFilter("WAV audio (*.wav)", "wav"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION || !active) return;

        File file = chooser.getSelectedFile();
        if (file == null || !file.isFile() || !file.canRead() || !chooser.getFileFilter().accept(file))
        {
            JOptionPane.showMessageDialog(this, "Choose a readable .wav file.", "Sound file",
                JOptionPane.WARNING_MESSAGE);
            return;
        }
        target.select(manager, file);
        button.setToolTipText(file.getName());
    }
}
