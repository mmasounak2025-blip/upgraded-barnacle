package com.example.chargeloader.block;

import java.util.Locale;

public enum LoaderStatus {
    NO_RACK,
    RACK_OUT_OF_RANGE,
    RACK_MISSING,
    NO_LINK,
    OUT_OF_RANGE,
    MOUNT_MISSING,
    NOT_ASSEMBLED,
    NOT_BIG_CANNON,
    CANNON_NOT_EMPTY,
    BARREL_TOO_SHORT,
    NO_PROPELLANT,
    BAD_PROPELLANT,
    NO_SHELL,
    BAD_SHELL,
    NO_POWER,
    LOADING,
    READY;

    public String translationKey() {
        return "status.chargeloader." + name().toLowerCase(Locale.ROOT);
    }

    public static LoaderStatus byOrdinal(int i) {
        LoaderStatus[] v = values();
        return i >= 0 && i < v.length ? v[i] : NO_RACK;
    }
}
