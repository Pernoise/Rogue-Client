package com.rogueclient.hud.render;

import com.rogueclient.hud.core.HudCanvas;
import com.rogueclient.hud.style.HudStyle;

/** Scaled text helpers for modules that lay out their own content (Keystrokes, Armor, Potions...). */
public final class HudText {
    private HudText() {}

    public static int width(HudCanvas c, HudStyle s, String text, float scale) {
        return Math.round(c.textWidth(text, s.bold, s.italic) * scale);
    }
    public static int height(HudCanvas c, float scale) { return Math.round(c.lineHeight() * scale); }

    public static void draw(HudCanvas c, HudStyle s, String text, float x, float y, float scale, int argb) {
        c.push();
        c.translate(x, y);
        c.scale(scale);
        c.drawText(text, 0, 0, argb, s.textShadow, s.bold, s.italic);
        c.pop();
    }

    public static void drawCentered(HudCanvas c, HudStyle s, String text, int cx, int cy, float scale, int argb) {
        int w = width(c, s, text, scale), h = height(c, scale);
        draw(c, s, text, cx - w / 2f, cy - h / 2f, scale, argb);
    }
}
