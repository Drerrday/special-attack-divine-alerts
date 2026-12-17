package com.specialattackdivinealerts;

public enum SoundSelection
{
    Full, Short, Custom;

    @Override
    public String toString()
    {
        return name() + " Sound";
    }
}
