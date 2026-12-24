package com.rogueclient.hud.render;

import com.rogueclient.hud.core.HudCanvas;
import com.rogueclient.hud.style.HudStyle;

/**
 * The shared panel chrome: shadow, background, border, rounded corners. Every module is drawn
 * through this, so any style change applies uniformly. Rounded shapes are built from horizontal
 * spans and consecutive identical spans are merged, so a typical panel is only a handful of fills.
 */
public final class HudPanel {
    private HudPanel() {}

    private static final int SHADOW_OFFSET = 2;

    public static void draw(HudCanvas c, int w, int h, HudStyle s) {
        int r = Math.max(0, Math.min(s.cornerRadius, Math.min(w, h) / 2));

        if (s.shadowEnabled && s.shadowOpacity > 0f) {
            fillShape(c, SHADOW_OFFSET, SHADOW_OFFSET, w, h, r, s.shadowArgb());
        }

        boolean border = s.borderEnabled && s.borderOpacity > 0f && w > 2 && h > 2;
        boolean bg = s.bgEnabled && s.bgOpacity > 0f;

        if (border) {
            ring(c, w, h, r, s.borderArgb());
            if (bg) fillShape(c, 1, 1, w - 2, h - 2, Math.max(0, r - 1), s.bgArgb());
        } else if (bg) {
            fillShape(c, 0, 0, w, h, r, s.bgArgb());
        }
    }

    /** Horizontal inset of row {@code y} in a w*h rounded rect of radius r (0 when not in a corner). */
    static int inset(int y, int h, int r) {
        if (r <= 0) return 0;
        int d = y < r ? r - y : (y >= h - r ? y - (h - r - 1) : 0);
        if (d <= 0) return 0;
        double dy = d - 0.5;
        return (int) Math.ceil(r - Math.sqrt(Math.max(0, r * r - dy * dy)) - 1e-6);
    }

    /** Filled rounded rectangle at (x, y); reused by the menu UI. */
    public static void roundRect(HudCanvas c, int x, int y, int w, int h, int r, int argb) {
        if (w <= 0 || h <= 0) return;
        fillShape(c, x, y, w, h, Math.max(0, Math.min(r, Math.min(w, h) / 2)), argb);
    }

    /** 1px rounded outline at (x, y); reused by the menu UI. */
    public static void roundOutline(HudCanvas c, int x, int y, int w, int h, int r, int argb) {
        if (w <= 2 || h <= 2) return;
        c.push(); c.translate(x, y);
        ring(c, w, h, Math.max(0, Math.min(r, Math.min(w, h) / 2)), argb);
        c.pop();
    }

    /** Filled rounded rectangle at (ox, oy). */
    static void fillShape(HudCanvas c, int ox, int oy, int w, int h, int r, int argb) {
        int runStart = 0, runInset = inset(0, h, r);
        for (int y = 1; y <= h; y++) {
            int in = y < h ? inset(y, h, r) : -1;
            if (in != runInset) {
                c.fillRect(ox + runInset, oy + runStart, ox + w - runInset, oy + y, argb);
                runStart = y; runInset = in;
            }
        }
    }

    /**
     * 1px border ring. Draws only the ring pixels (never underneath the background), so a
     * translucent background and a translucent border never blend into each other.
     */
    static void ring(HudCanvas c, int w, int h, int r, int argb) {
        int ir = Math.max(0, r - 1);
        // Open rects for the left/right segments, merged while consecutive rows share the same x-range.
        int lx0 = 0, lx1 = 0, ly0 = -1, rx0 = 0, rx1 = 0, ry0 = -1;
        for (int y = 0; y < h; y++) {
            int oi = inset(y, h, r);
            if (y == 0 || y == h - 1) {
                flush(c, lx0, lx1, ly0, y, argb); ly0 = -1;
                flush(c, rx0, rx1, ry0, y, argb); ry0 = -1;
                c.fillRect(oi, y, w - oi, y + 1, argb);
                continue;
            }
            int ii = 1 + inset(y - 1, h - 2, ir);
            if (ii < oi) ii = oi;
            int a0 = oi, a1 = ii, b0 = w - ii, b1 = w - oi;
            if (ly0 >= 0 && (a0 != lx0 || a1 != lx1)) { flush(c, lx0, lx1, ly0, y, argb); ly0 = -1; }
            if (ly0 < 0) { lx0 = a0; lx1 = a1; ly0 = y; }
            if (ry0 >= 0 && (b0 != rx0 || b1 != rx1)) { flush(c, rx0, rx1, ry0, y, argb); ry0 = -1; }
            if (ry0 < 0) { rx0 = b0; rx1 = b1; ry0 = y; }
        }
        flush(c, lx0, lx1, ly0, h - 1, argb);
        flush(c, rx0, rx1, ry0, h - 1, argb);
    }

    private static void flush(HudCanvas c, int x0, int x1, int y0, int yEnd, int argb) {
        if (y0 >= 0 && yEnd > y0 && x1 > x0) c.fillRect(x0, y0, x1, yEnd, argb);
    }
}
