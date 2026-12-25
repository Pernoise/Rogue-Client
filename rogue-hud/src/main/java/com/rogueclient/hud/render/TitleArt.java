package com.rogueclient.hud.render;

import com.rogueclient.hud.style.HudColors;
import com.rogueclient.hud.style.HudFonts;
import com.rogueclient.hud.ui.UiCanvas;

import java.util.List;

/**
 * The "Rogue Client" title block for the main menu, laid out like the launcher's centre panel: the logo image
 * with a small quote in the Minecraft font underneath. Pure drawing code on a UiCanvas.
 */
public final class TitleArt {
    private TitleArt() {}

    public static final int TOP = 14;                  // top of the block (vanilla's logo started at 30)
    public static final int LOGO_W = 240, LOGO_H = 21; // wordmark: client icon as the R (title_logo.png)
    public static final float QUOTE_SCALE = 0.75f;
    static final int QUOTE_LINE = 11, QUOTE_MAX_LINES = 4; // line height before scaling

    /** @param alpha the screen's fade-in (0..1) */
    public static void draw(UiCanvas c, int screenW, float alpha, long nowMs, TitleQuote quote) {
        float a = Math.max(0f, Math.min(1f, alpha));
        if (a <= 0.01f) return;

        int w = Math.min(LOGO_W, screenW - 16);
        int h = Math.round(w * (float) LOGO_H / LOGO_W);
        if (a >= 0.6f) c.drawImage("title", (screenW - w) / 2, TOP, w, h); // images cannot be tinted

        c.font(HudFonts.DEFAULT);
        String q = quote.current(nowMs);
        float qa = a * quote.alpha(nowMs) * 0.85f;
        if (!q.isEmpty() && qa > 0.02f) {
            int maxW = Math.max(120, Math.min(420, screenW - 40));
            List<String> lines = TextWrap.wrap(c, q, Math.round(maxW / QUOTE_SCALE), false, false, QUOTE_MAX_LINES);
            c.push();
            c.translate(screenW / 2f, TOP + h + 6);
            c.scale(QUOTE_SCALE);
            int y = 0;
            for (String line : lines) {
                c.drawText(line, -c.textWidth(line, false, false) / 2, y, HudColors.argb(0xFFFFFF, qa), true, false, false);
                y += QUOTE_LINE;
            }
            c.pop();
        }
    }
}
