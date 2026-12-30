package com.rogueclient.hud.core;

/**
 * Clicks-per-second tracking with zero allocation: a fixed ring buffer of press timestamps per
 * button. Counting walks only the presses inside the last second.
 */
public final class ClickTracker {
    public static final int LEFT = 0, RIGHT = 1;
    private static final int CAP = 128; // power of two; 128 presses/second is far beyond human limits
    private final long[][] times = new long[2][CAP];
    private final int[] head = new int[2];   // next write index
    private final int[] size = new int[2];

    public void onPress(int button, long nowMs) {
        if (button < 0 || button > 1) return;
        times[button][head[button]] = nowMs;
        head[button] = (head[button] + 1) & (CAP - 1);
        if (size[button] < CAP) size[button]++;
    }

    public int cps(int button, long nowMs) {
        if (button < 0 || button > 1) return 0;
        int n = 0, idx = head[button];
        for (int i = 0; i < size[button]; i++) {
            idx = (idx - 1) & (CAP - 1);
            if (nowMs - times[button][idx] <= 1000) n++; else break; // older entries are older still
        }
        return n;
    }
}
