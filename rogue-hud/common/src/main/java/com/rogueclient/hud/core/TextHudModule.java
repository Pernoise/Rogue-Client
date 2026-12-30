package com.rogueclient.hud.core;

import com.rogueclient.hud.style.HudStyle;

/**
 * Base for text modules (one or several lines, separated by '\n'). Subclasses return the text; the width
 * is re-measured only when the string or the text style changes, not every frame. Returning an empty
 * string hides the module for that frame.
 */
public abstract class TextHudModule extends HudModule {
    private String lastText;
    private String[] lines = {""};
    private int lineH, lastW, lastH;
    private float lastTextScale = -1;
    private boolean lastBold, lastItalic;
    private final int[] size = new int[2];

    protected TextHudModule(String id, String name, String description, HudCategory category,
                            boolean defaultEnabled, int defaultX, int defaultY) {
        super(id, name, description, category, defaultEnabled, defaultX, defaultY);
    }

    /** The text to show. Keep this cheap; cache formatted strings and rebuild them only when the value changes. */
    protected abstract String text(HudContext ctx);

    /** Optional dynamic colour (e.g. ping quality). Default: the style's text colour. */
    protected int textColor(HudContext ctx, HudStyle s) { return s.textArgb(); }

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        String t = text(ctx);
        if (t == null || t.isEmpty()) { size[0] = size[1] = 0; lastText = null; return size; }
        if (!t.equals(lastText) || s.textScale != lastTextScale || s.bold != lastBold || s.italic != lastItalic) {
            lastText = t; lastTextScale = s.textScale; lastBold = s.bold; lastItalic = s.italic;
            lines = t.split("\\n");
            lineH = c.lineHeight() + 1;
            int w = 0;
            for (String l : lines) w = Math.max(w, c.textWidth(l, s.bold, s.italic));
            lastW = Math.round(w * s.textScale);
            lastH = Math.round((lines.length * lineH - 1) * s.textScale);
        }
        size[0] = lastW; size[1] = lastH;
        return size;
    }

    @Override
    protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {
        if (lastText == null) return;
        int color = textColor(ctx, s);
        c.push();
        c.translate(x, y);
        c.scale(s.textScale);
        for (int i = 0; i < lines.length; i++) c.drawText(lines[i], 0, i * lineH, color, s.textShadow, s.bold, s.italic);
        c.pop();
    }
}
