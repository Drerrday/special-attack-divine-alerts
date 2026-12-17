package com.specialattackdivinealerts;

final class Recording
{
    final String resource;
    final String custom;

    private Recording(String resource, String custom)
    {
        this.resource = resource;
        this.custom = custom;
    }

    static Recording choose(int percent, SpecialAttackDivineAlertsConfig c)
    {
        switch (percent)
        {
            case 25: return spec(25, c.sound25(), c.path25());
            case 50: return spec(50, c.sound50(), c.path50());
            case 75: return spec(75, c.sound75(), c.path75());
            case 100: return spec(100, c.sound100(), c.path100());
            case 0: return new Recording("DivineExpire.wav",
                c.warning() == DivineSoundSelection.Custom ? c.divinePath() : null);
            default: throw new IllegalArgumentException();
        }
    }

    static Recording spec(int n, SoundSelection mode, String path)
    {
        String full = (n == 100 ? "spec" : "Spec") + n + "perc.wav";
        return new Recording(mode == SoundSelection.Short ? "spec" + n + " short.wav" : full,
            mode == SoundSelection.Custom ? path : null);
    }
}
