package com.specialattackdivinealerts;

import net.runelite.client.config.*;

@ConfigGroup("specialattackdivinealerts")
public interface SpecialAttackDivineAlertsConfig extends Config
{
    @ConfigSection(name = "Special Attack Alerts", description = "Special Attack Alerts", position = 0)
    String SPEC = "SPEC";

    @ConfigItem(keyName = "special", name = "Enable Special Attack Alerts",
        description = "Mute or enable all four thresholds without changing their settings.", section = SPEC, position = 1)
    default boolean special() { return true; }

    @ConfigItem(keyName = "enable25", name = "Enable 25% Special Attack Alert",
        description = "Play when energy rises through 25% and no higher enabled threshold.", section = SPEC, position = 2)
    default boolean enable25() { return true; }

    @ConfigItem(keyName = "sound25", name = "25% Sound",
        description = "Choose the recording for this threshold.", section = SPEC, position = 3)
    default SoundSelection sound25() { return SoundSelection.Full; }

    @ConfigItem(keyName = "path25", name = "Custom 25% WAV File",
        description = "Local WAV path for Custom Sound. Invalid files use Full Sound.", section = SPEC, position = 4)
    default String path25() { return ""; }

    @ConfigItem(keyName = "enable50", name = "Enable 50% Special Attack Alert",
        description = "Play when energy rises through 50% and no higher enabled threshold.", section = SPEC, position = 5)
    default boolean enable50() { return true; }

    @ConfigItem(keyName = "sound50", name = "50% Sound",
        description = "Choose the recording for this threshold.", section = SPEC, position = 6)
    default SoundSelection sound50() { return SoundSelection.Full; }

    @ConfigItem(keyName = "path50", name = "Custom 50% WAV File",
        description = "Local WAV path for Custom Sound. Invalid files use Full Sound.", section = SPEC, position = 7)
    default String path50() { return ""; }

    @ConfigItem(keyName = "enable75", name = "Enable 75% Special Attack Alert",
        description = "Play when energy rises through 75% and no higher enabled threshold.", section = SPEC, position = 8)
    default boolean enable75() { return true; }

    @ConfigItem(keyName = "sound75", name = "75% Sound",
        description = "Choose the recording for this threshold.", section = SPEC, position = 9)
    default SoundSelection sound75() { return SoundSelection.Full; }

    @ConfigItem(keyName = "path75", name = "Custom 75% WAV File",
        description = "Local WAV path for Custom Sound. Invalid files use Full Sound.", section = SPEC, position = 10)
    default String path75() { return ""; }

    @ConfigItem(keyName = "enable100", name = "Enable 100% Special Attack Alert",
        description = "Play when energy rises through 100% and no higher enabled threshold.", section = SPEC, position = 11)
    default boolean enable100() { return true; }

    @ConfigItem(keyName = "sound100", name = "100% Sound",
        description = "Choose the recording for this threshold.", section = SPEC, position = 12)
    default SoundSelection sound100() { return SoundSelection.Full; }

    @ConfigItem(keyName = "path100", name = "Custom 100% WAV File",
        description = "Local WAV path for Custom Sound. Invalid files use Full Sound.", section = SPEC, position = 13)
    default String path100() { return ""; }

    @ConfigSection(name = "Divine Potion Alerts", description = "Divine Potion Alerts", position = 13)
    String DIVINE = "DIVINE";

    @ConfigItem(keyName = "divine", name = "Enable Divine Potion Alerts",
        description = "Warn once before a divine effect ends.", section = DIVINE, position = 14)
    default boolean divine() { return true; }

    @Range(min = 5, max = 20)
    @Units(Units.SECONDS)
    @ConfigItem(keyName = "seconds", name = "Warning Before Expiration",
        description = "Seconds before expiry, rounded to game ticks.", section = DIVINE, position = 15)
    default int seconds() { return 10; }

    @ConfigItem(keyName = "warning", name = "Divine Warning Sound",
        description = "One recording for all divine potions.", section = DIVINE, position = 16)
    default DivineSoundSelection warning() { return DivineSoundSelection.Default; }

    @ConfigItem(keyName = "divinePath", name = "Custom Divine WAV File",
        description = "Local WAV path for Custom Sound. Invalid files use the default.", section = DIVINE, position = 17)
    default String divinePath() { return ""; }

    @ConfigSection(name = "Audio", description = "Audio", position = 17)
    String AUDIO = "AUDIO";

    @Range(min = 0, max = 100)
    @Units(Units.PERCENT)
    @ConfigItem(keyName = "volume", name = "Master Alert Volume",
        description = "Volume for both alert types. Zero mutes all alerts.", section = AUDIO, position = 18)
    default int volume() { return 100; }

    @ConfigSection(name = "Sound tools", description = "Click either checkbox again to repeat.", position = 19)
    String TOOLS = "TOOLS";

    @ConfigItem(keyName = "target", name = "Alert to edit",
        description = "Select the alert for both actions below.", section = TOOLS, position = 20)
    default AlertTarget target() { return AlertTarget.SPEC25; }

    @ConfigItem(keyName = "browse", name = "Choose WAV (click)",
        description = "Every click opens a local file picker and choosing a file sets Custom Sound. Reopen settings to refresh fields.",
        section = TOOLS, position = 21)
    default boolean browse() { return false; }

    @ConfigItem(keyName = "preview", name = "Preview (click)",
        description = "Every click plays the selected alert at master volume. Enable the plugin first.",
        section = TOOLS, position = 22)
    default boolean preview() { return false; }
}
