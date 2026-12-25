package com.rogueclient.hud.render;

import com.rogueclient.hud.style.HudColors;
import com.rogueclient.hud.style.HudFonts;
import com.rogueclient.hud.ui.UiCanvas;

import java.util.List;

/**
 * The "Rogue Client" title block for the main menu, laid out like the launcher's centre panel: the icon and
 * the name in the display font, and a quote in italic bold underneath. Pure drawing code on a UiCanvas.
 */
public final class TitleArt {
    private TitleArt() {}

    public static final String NAME = "Rogue Client";
    public static final int TOP = 14;        // top of the block (vanilla's logo started at 30)
    public static final int CAP = 21;        // cap height of the title font in GUI pixels (JetBrains Mono 28px: 0.73 x 28 = ~20)
    static final int TEXT_DY = CAP - 7; // the font's baseline sits ~7px under the draw y, so the capitals end at TOP + CAP
    public static final int ICON = 28, GAP = 8;
    static final int QUOTE_LINE = 11, QUOTE_MAX_LINES = 4;

    /** @param alpha the screen's fade-in (0..1), applied to everything */
    public static void draw(UiCanvas c, int screenW, float alpha, long nowMs, TitleQuote quote) {
        float a = Math.max(0f, Math.min(1f, alpha));
        if (a <= 0.01f) return;

        c.font(HudFonts.TITLE);
        int tw = c.textWidth(NAME, false, false);
        int total = ICON + GAP + tw;
        int x0 = (screenW - total) / 2;
        if (a >= 0.6f) c.drawImage("logo", x0, TOP - (ICON - CAP) / 2, ICON, ICON);
        c.drawText(NAME, x0 + ICON + GAP, TOP + TEXT_DY, HudColors.argb(0xFFFFFF, 0.92f * a), true, false, false);

        c.font(HudFonts.LAUNCHER);
        String q = quote.current(nowMs);
        float qa = a * quote.alpha(nowMs) * 0.85f;
        if (!q.isEmpty() && qa > 0.02f) {
            int maxW = Math.max(120, Math.min(420, screenW - 40));
            List<String> lines = TextWrap.wrap(c, q, maxW, true, true, QUOTE_MAX_LINES);
            int y = TOP + CAP + 10;
            for (String line : lines) {
                int w = c.textWidth(line, true, true);
                c.drawText(line, (screenW - w) / 2, y, HudColors.argb(0xFFFFFF, qa), true, true, true);
                y += QUOTE_LINE;
            }
        }
        c.font(HudFonts.DEFAULT);
    }
}
