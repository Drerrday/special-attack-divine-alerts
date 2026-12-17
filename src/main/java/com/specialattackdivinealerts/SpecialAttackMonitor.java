package com.specialattackdivinealerts;

final class SpecialAttackMonitor
{
    private int previous = -1;

    void reset() { previous = -1; }

    int update(int energy, SpecialAttackDivineAlertsConfig c)
    {
        int old = previous;
        previous = energy >= 0 && energy <= 1000 ? energy : -1;
        if (old < 0 || energy > 1000 || energy <= old || !c.special()) return 0;
        // Compare in tenths to retain fractional energy below each boundary.
        if (old < 1000 && energy >= 1000 && c.enable100()) return 100;
        if (old < 750 && energy >= 750 && c.enable75()) return 75;
        if (old < 500 && energy >= 500 && c.enable50()) return 50;
        return old < 250 && energy >= 250 && c.enable25() ? 25 : 0;
    }
}
