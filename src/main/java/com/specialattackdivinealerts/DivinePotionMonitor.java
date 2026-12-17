package com.specialattackdivinealerts;

import java.util.Arrays;
import java.util.function.IntUnaryOperator;
import static net.runelite.api.gameval.VarbitID.*;

final class DivinePotionMonitor
{
    private static final int[] TIMERS = {
        DIVINEATTACK_POTION_TIME, DIVINESTRENGTH_POTION_TIME, DIVINEDEFENCE_POTION_TIME,
        DIVINERANGE_POTION_TIME, DIVINEMAGIC_POTION_TIME, DIVINECOMBAT_POTION_TIME,
        DIVINEBASTION_POTION_TIME, DIVINEBATTLEMAGE_POTION_TIME
    };
    private final int[] previous = new int[TIMERS.length];
    private final boolean[] warned = new boolean[TIMERS.length];

    void reset()
    {
        Arrays.fill(previous, 0);
        Arrays.fill(warned, false);
    }

    // Read a coherent end-of-tick snapshot. Combination potions also set component timers.
    boolean update(IntUnaryOperator read, int seconds, boolean enabled)
    {
        int limit = Math.round(Math.max(5, Math.min(seconds, 20)) / 0.6f);
        boolean play = false;
        for (int i = 0; i < TIMERS.length; i++)
        {
            int id = TIMERS[i];
            int now = read.applyAsInt(id);
            if (id == DIVINEDEFENCE_POTION_TIME && now <= read.applyAsInt(MOONLIGHT_POTION_TIME) + 1)
                now = 0;
            int old = previous[i];
            previous[i] = now;
            if (now <= 0 || now > old)
                warned[i] = false;
            else if (!warned[i] && old > limit && now <= limit)
            {
                warned[i] = true;
                play = true;
            }
        }
        return enabled && play;
    }
}
