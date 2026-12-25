package com.rogueclient.hud.core;

/**
 * Shared hit/damage bookkeeping for the Reach, Combo and Hit counter modules, so none of them
 * re-implements combat detection. Fed by the platform layer; allocation-free.
 */
public final class CombatTracker {
    private int hits, combo;
    private double lastReach = -1;
    private long lastHitMs = -1;
    private int comboTimeoutMs = 3000;

    /** Combo resets when no hit lands for this long (0 = never times out, only resets when you are hit). */
    public void setComboTimeoutMs(int ms) { this.comboTimeoutMs = Math.max(0, ms); }

    public void onHit(double reach, long nowMs) {
        if (comboTimeoutMs > 0 && lastHitMs >= 0 && nowMs - lastHitMs > comboTimeoutMs) combo = 0;
        hits++; combo++;
        lastReach = reach;
        lastHitMs = nowMs;
    }

    public void onDamageTaken() { combo = 0; }

    public int hits() { return hits; }

    public int combo(long nowMs) {
        if (comboTimeoutMs > 0 && lastHitMs >= 0 && nowMs - lastHitMs > comboTimeoutMs) return 0;
        return combo;
    }

    /** Distance of the last hit, or -1 if none yet / older than holdMs (holdMs <= 0 keeps it until the next hit). */
    public double lastReach(long nowMs, int holdMs) {
        if (lastHitMs < 0) return -1;
        if (holdMs > 0 && nowMs - lastHitMs > holdMs) return -1;
        return lastReach;
    }

    public void reset() { hits = 0; combo = 0; lastReach = -1; lastHitMs = -1; }
}
