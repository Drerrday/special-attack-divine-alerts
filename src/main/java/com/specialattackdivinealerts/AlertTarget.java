package com.specialattackdivinealerts;

import java.io.File;
import net.runelite.client.config.ConfigManager;

public enum AlertTarget
{
    SPEC25(25, "25% special attack", "path25", "sound25"),
    SPEC50(50, "50% special attack", "path50", "sound50"),
    SPEC75(75, "75% special attack", "path75", "sound75"),
    SPEC100(100, "100% special attack", "path100", "sound100"),
    DIVINE(0, "Divine warning", "divinePath", "warning");

    final int percent;
    final String label;

    @Override
    public String toString() { return label; }

    final String pathKey;
    final String modeKey;

    AlertTarget(int percent, String label, String pathKey, String modeKey)
    {
        this.percent = percent;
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
