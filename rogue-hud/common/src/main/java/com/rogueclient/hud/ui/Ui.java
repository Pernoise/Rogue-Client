package com.rogueclient.hud.ui;

import com.rogueclient.hud.render.HudPanel;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Tiny immediate-mode widget toolkit. Every frame the menu "asks" for widgets (button, toggle, slider...)
 * and gets the new value / click result back, so there is no widget tree to keep in sync with the config.
 * Setting {@link #dry} turns every call into a layout-only no-op, which lets a page measure itself
 * (e.g. an expanded settings block) with the exact same code that later draws it.
 */
public final class Ui {
    public UiCanvas c;
    public int mx, my;
    public boolean down, pressed, released;
    public boolean dry;
    private double wheel;
    private boolean prevDown;
    private String active;
    private final Deque<int[]> clips = new ArrayDeque<>();

    public enum ButtonKind { NORMAL, PRIMARY, GHOST }

    public void begin(UiCanvas canvas, int mx, int my, boolean down, double wheel) {
        this.c = canvas; this.mx = mx; this.my = my; this.down = down; this.wheel = wheel;
        this.pressed = down && !prevDown;
        this.released = !down && prevDown;
        this.prevDown = down;
        if (!down) active = null;
        clips.clear();
        dry = false;
    }

    // ---- hit testing ----

    public boolean hover(int x, int y, int w, int h) {
        if (dry || mx < x || my < y || mx >= x + w || my >= y + h) return false;
        int[] cl = clips.peek();
        return cl == null || (mx >= cl[0] && my >= cl[1] && mx < cl[2] && my < cl[3]);
    }

    public boolean isActive(String id) { return id.equals(active); }

    // ---- primitives ----

    public void rect(int x, int y, int w, int h, int r, int argb) { if (!dry) HudPanel.roundRect(c, x, y, w, h, r, argb); }
    public void outline(int x, int y, int w, int h, int r, int argb) { if (!dry) HudPanel.roundOutline(c, x, y, w, h, r, argb); }
    public void fill(int x1, int y1, int x2, int y2, int argb) { if (!dry) c.fillRect(x1, y1, x2, y2, argb); }
    public void card(int x, int y, int w, int h, int r, int bg, int border) { rect(x, y, w, h, r, bg); outline(x, y, w, h, r, border); }

    public void image(String name, int x, int y, int w, int h) { if (!dry) c.drawImage(name, x, y, w, h); }
    public void player(int x1, int y1, int x2, int y2, int size) { if (!dry) c.drawPlayer(x1, y1, x2, y2, size, mx, my); }

    public void text(String s, int x, int y, int argb) { if (!dry) c.drawText(s, x, y, argb, false, false, false); }
    public void bold(String s, int x, int y, int argb) { if (!dry) c.drawText(s, x, y, argb, false, true, false); }
    public int width(String s) { return c.textWidth(s, false, false); }
    public int lineH() { return c.lineHeight(); }
    public void textRight(String s, int right, int y, int argb) { text(s, right - width(s), y, argb); }

    /** Shortens a string with an ellipsis so it fits maxW. */
    public String fit(String s, int maxW) {
        if (width(s) <= maxW) return s;
        while (s.length() > 1 && width(s + "...") > maxW) s = s.substring(0, s.length() - 1);
        return s + "...";
    }

    public void pushClip(int x, int y, int w, int h) {
        int x2 = x + w, y2 = y + h;
        int[] cl = clips.peek();
        if (cl != null) { x = Math.max(x, cl[0]); y = Math.max(y, cl[1]); x2 = Math.min(x2, cl[2]); y2 = Math.min(y2, cl[3]); }
        clips.push(new int[]{x, y, Math.max(x, x2), Math.max(y, y2)});
        if (!dry) c.clip(x, y, Math.max(x, x2), Math.max(y, y2));
    }

    public void popClip() { clips.pop(); if (!dry) c.unclip(); }

    // ---- widgets ----

    /** Returns true on the frame the button is pressed. */
    public boolean button(int x, int y, int w, int h, String label, ButtonKind kind) {
        boolean hov = hover(x, y, w, h);
        boolean held = hov && down;
        int bg, border, fg;
        if (kind == ButtonKind.PRIMARY) {
            bg = held ? 0xFFBDBDBD : hov ? 0xFFFFFFFF : 0xFFE6E6E6; border = bg; fg = 0xFF080404;
        } else if (kind == ButtonKind.GHOST) {
            bg = held ? Palette.PRESSED : hov ? Palette.HOVER : 0; border = hov ? Palette.BORDER_HOVER : 0; fg = hov ? Palette.TEXT : Palette.TEXT_DIM;
        } else {
            bg = held ? Palette.PRESSED : hov ? Palette.HOVER : Palette.PANEL; border = hov ? Palette.BORDER_HOVER : Palette.BORDER; fg = Palette.TEXT;
        }
        if (!dry) {
            if ((bg >>> 24) != 0) rect(x, y, w, h, 3, bg);
            if ((border >>> 24) != 0 && kind != ButtonKind.PRIMARY) outline(x, y, w, h, 3, border);
            String l = fit(label, w - 6);
            text(l, x + (w - width(l)) / 2, y + (h - lineH()) / 2 + 1, fg);
        }
        return hov && pressed;
    }

    public boolean toggle(int x, int y, boolean value) {
        int w = 22, h = 11;
        boolean hov = hover(x - 1, y - 1, w + 2, h + 2);
        if (!dry) {
            rect(x, y, w, h, 5, value ? Palette.ON : Palette.OFF);
            if (!value) outline(x, y, w, h, 5, hov ? Palette.BORDER_HOVER : Palette.BORDER);
            int kx = value ? x + w - 9 : x + 2;
            rect(kx, y + 2, 7, 7, 3, value ? 0xFF080404 : Palette.KNOB_OFF);
        }
        return (hov && pressed) != value;
    }

    /** Draggable slider. Returns the (possibly new) value. Value text is the caller's business. */
    public double slider(String id, int x, int y, int w, double value, double min, double max, double step) {
        boolean hov = hover(x - 2, y, w + 4, 11);
        if (hov && pressed) active = id;
        if (!dry && id.equals(active) && down) {
            double t = Math.max(0, Math.min(1, (mx - x) / (double) w));
            value = min + t * (max - min);
            if (step > 0) value = Math.round(value / step) * step;
            value = Math.max(min, Math.min(max, value));
        }
        if (!dry) {
            double t = max > min ? Math.max(0, Math.min(1, (value - min) / (max - min))) : 0;
            int kx = x + (int) Math.round(t * w);
            rect(x, y + 4, w, 3, 1, Palette.OFF);
            if (kx > x) rect(x, y + 4, kx - x, 3, 1, 0xFFB5B5B5);
            boolean on = hov || id.equals(active);
            rect(kx - 2, y + 1, 5, 9, 2, on ? 0xFFFFFFFF : 0xFFD0D0D0);
        }
        return value;
    }

    /** Starts a scrolling region; returns the y at which content should start (already scrolled). */
    public int scrollBegin(ScrollState s, int x, int y, int w, int h) {
        if (!dry && wheel != 0 && mx >= x && mx < x + w && my >= y && my < y + h) {
            s.offset -= (int) Math.round(wheel * 16);
            wheel = 0;
        }
        int max = Math.max(0, s.contentH - h);
        s.offset = Math.max(0, Math.min(max, s.offset));
        pushClip(x, y, w, h);
        return y - s.offset;
    }

    public void scrollEnd(ScrollState s, int x, int y, int w, int h, int contentBottomY) {
        popClip();
        s.contentH = contentBottomY - (y - s.offset);
        int max = s.contentH - h;
        if (max > 0 && !dry) {
            int barH = Math.max(14, h * h / s.contentH);
            int barY = y + (int) ((h - barH) * (s.offset / (double) max));
            rect(x + w - 3, barY, 2, barH, 1, 0xFF3A3A3A);
        }
    }
}
