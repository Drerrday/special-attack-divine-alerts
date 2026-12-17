package com.specialattackdivinealerts;

import org.junit.Test;
import static org.junit.Assert.*;
import static net.runelite.api.gameval.VarbitID.*;

public class MonitorTest
{
    private int mask = 15;
    private boolean enabled = true;
    private final SpecialAttackDivineAlertsConfig c = new SpecialAttackDivineAlertsConfig()
    {
        public boolean special() { return enabled; }
        public boolean enable25() { return (mask & 1) != 0; }
        public boolean enable50() { return (mask & 2) != 0; }
        public boolean enable75() { return (mask & 4) != 0; }
        public boolean enable100() { return (mask & 8) != 0; }
    };
    private final SpecialAttackMonitor energy = new SpecialAttackMonitor();
    private final DivinePotionMonitor potion = new DivinePotionMonitor();

    @Test public void highestEnabledForEveryCombination()
    {
        for (mask = 0; mask < 16; mask++)
        {
            assertEquals(0, energy.update(200, c));
            assertEquals(25 * (32 - Integer.numberOfLeadingZeros(mask)), energy.update(1000, c));
        }
    }

    @Test public void boundariesRearmAndSessionReset()
    {
        for (int n = 250; n <= 1000; n += 250)
        {
            energy.reset();
            assertEquals(0, energy.update(n, c));
            for (int i = 0; i < 2; i++)
            {
                assertEquals(0, energy.update(n - 1, c));
                assertEquals(n / 10, energy.update(n, c));
                assertEquals(0, energy.update(n, c));
            }
        }
    }

    @Test public void toggleDoesNotReplay()
    {
        energy.update(0, c);
        enabled = false;
        assertEquals(0, energy.update(500, c));
        enabled = true;
        assertEquals(0, energy.update(510, c));
        mask = 8;
        assertEquals(0, energy.update(750, c));
        mask = 15;
        assertEquals(0, energy.update(760, c));
        assertEquals(100, energy.update(1000, c));
    }

    private boolean tick(int ticks, int seconds)
    {
        return potion.update(id -> id == DIVINEATTACK_POTION_TIME ? ticks : 0, seconds, enabled);
    }

    @Test public void allWarningTimesAndDuplicateTicks()
    {
        for (int seconds = 5; seconds <= 20; seconds++)
        {
            int at = (seconds * 5 + 1) / 3;
            for (int t = 500; t >= 0; t--)
            {
                assertEquals(t == at, tick(t, seconds));
                assertFalse(tick(t, seconds));
            }
        }
    }

    @Test public void refreshAndSettings()
    {
        assertFalse(tick(18, 10));
        assertFalse(tick(500, 10));
        assertFalse(tick(26, 10));
        assertTrue(tick(25, 15));
        assertFalse(tick(16, 10));
        assertFalse(tick(500, 10));
        assertFalse(tick(20, 10));
        assertFalse(tick(19, 15));
        assertTrue(tick(17, 10));
    }

    @Test public void resetUnknownExpiryAndMute()
    {
        assertFalse(tick(20, 10));
        potion.reset();
        assertFalse(tick(15, 10));
        assertFalse(tick(20, 10));
        assertFalse(tick(0, 10));
        assertFalse(tick(-1, 10));
        assertFalse(tick(17, 10));
        assertFalse(tick(18, 10));
        enabled = false;
        assertFalse(tick(17, 10));
        enabled = true;
        assertFalse(tick(8, 5));
    }

    @Test public void simultaneousComponentsAndMoonlight()
    {
        assertFalse(potion.update(id -> 18, 10, true));
        assertTrue(potion.update(id -> 17, 10, true));
        assertFalse(potion.update(id -> 17, 10, true));
        potion.reset();
        for (int t = 20; t >= 1; t--)
        {
            int value = t;
            assertFalse(potion.update(id -> id == DIVINEDEFENCE_POTION_TIME ? value :
                id == MOONLIGHT_POTION_TIME ? value - 1 : 0, 10, true));
        }
    }
}
