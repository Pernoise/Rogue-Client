package com.rogueclient.hud.core;

/** An active status effect. {@code color} is the effect's RGB colour, {@code ticks} the remaining duration. */
public record EffectView(String name, int amplifier, int ticks, boolean infinite, int color) {}
