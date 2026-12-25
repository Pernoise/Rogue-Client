package com.rogueclient.hud.core;

/** Platform-independent view of an item stack. {@code handle} is opaque to the core and only the canvas can draw it. */
public record ItemView(Object handle, int damage, int maxDamage, boolean damageable) {
    /** Remaining durability, 0..1. 1 for items without durability. */
    public float fraction() {
        if (!damageable || maxDamage <= 0) return 1f;
        return Math.max(0f, Math.min(1f, (maxDamage - damage) / (float) maxDamage));
    }
    public int remaining() { return Math.max(0, maxDamage - damage); }
}
