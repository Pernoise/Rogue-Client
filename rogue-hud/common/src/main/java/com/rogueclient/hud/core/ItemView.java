package com.rogueclient.hud.core;

/** Platform-independent view of an item stack. {@code handle} is opaque to the core and only the canvas can draw it. */
public final class ItemView {
    private final Object handle;
    private final int damage, maxDamage;
    private final boolean damageable;

    public ItemView(Object handle, int damage, int maxDamage, boolean damageable) {
        this.handle = handle; this.damage = damage; this.maxDamage = maxDamage; this.damageable = damageable;
    }

    public Object handle() { return handle; }
    public int damage() { return damage; }
    public int maxDamage() { return maxDamage; }
    public boolean damageable() { return damageable; }

    /** Remaining durability, 0..1. 1 for items without durability. */
    public float fraction() {
        if (!damageable || maxDamage <= 0) return 1f;
        return Math.max(0f, Math.min(1f, (maxDamage - damage) / (float) maxDamage));
    }
    public int remaining() { return Math.max(0, maxDamage - damage); }
}
