package com.rogueclient.hud.render;

import java.util.List;
import java.util.Random;

/**
 * Chooses the quote under the title. A new random quote is picked every time the title screen is (re)opened
 * and then every {@link #ROTATE_MS}; consecutive quotes never repeat. Fades are exposed as an alpha value.
 */
public final class TitleQuote {
    public static final long ROTATE_MS = 30_000, FADE_MS = 700, REOPEN_GAP_MS = 2_000;

    private final List<String> quotes;
    private final Random rnd;
    private String current = "";
    private long shownAt = -1, lastSeen = -1;

    public TitleQuote(List<String> quotes, Random rnd) { this.quotes = quotes; this.rnd = rnd; }

    /** Call once per frame with the current time; returns the quote to show. */
    public String current(long now) {
        boolean reopened = lastSeen < 0 || now - lastSeen > REOPEN_GAP_MS; // the screen was not drawn for a while
        if (current.isEmpty() || reopened || now - shownAt >= ROTATE_MS) pick(now);
        lastSeen = now;
        return current;
    }

    /** 0..1 fade for the current quote (in at the start, out just before the next rotation). */
    public float alpha(long now) {
        long age = now - shownAt;
        float in = Math.min(1f, age / (float) FADE_MS);
        float out = Math.min(1f, (ROTATE_MS - age) / (float) FADE_MS);
        return Math.max(0f, Math.min(in, out));
    }

    private void pick(long now) {
        shownAt = now;
        if (quotes.isEmpty()) { current = ""; return; }
        String next = quotes.get(rnd.nextInt(quotes.size()));
        for (int i = 0; i < 8 && quotes.size() > 1 && next.equals(current); i++) next = quotes.get(rnd.nextInt(quotes.size()));
        current = next;
    }
}
