package com.rogueclient.hud.core;

/** An active status effect. {@code color} is the effect's RGB colour, {@code ticks} the remaining duration. */
public final class EffectView {
    private final String name;
    private final int amplifier, ticks, color;
    private final boolean infinite;

    public EffectView(String name, int amplifier, int ticks, boolean infinite, int color) {
        this.name = name; this.amplifier = amplifier; this.ticks = ticks; this.infinite = infinite; this.color = color;
    }

    public String name() { return name; }
    public int amplifier() { return amplifier; }
    public int ticks() { return ticks; }
    public boolean infinite() { return infinite; }
    public int color() { return color; }
}
