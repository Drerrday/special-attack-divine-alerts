package com.specialattackdivinealerts;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public final class DeveloperLauncher
{
    public static void main(String[] args) throws Exception
    {
        ExternalPluginManager.loadBuiltin(SpecialAttackDivineAlertsPlugin.class);
        RuneLite.main(args);
    }
}
