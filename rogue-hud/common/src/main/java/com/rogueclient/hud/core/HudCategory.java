package com.rogueclient.hud.core;

public enum HudCategory {
    COMBAT("Combat"), HUD("HUD"), PLAYER("Player"), INFORMATION("Information"),
    VISUAL("Visual"), PERFORMANCE("Performance");

    public final String label;
    HudCategory(String label) { this.label = label; }
}
