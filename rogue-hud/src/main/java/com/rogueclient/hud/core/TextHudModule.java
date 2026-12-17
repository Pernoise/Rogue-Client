package com.rogueclient.hud.core;

import com.rogueclient.hud.style.HudStyle;

/**
 * Base for the common case: a module that shows one line of text. Subclasses just return the text;
 * its width is only re-measured when the string or the style changes, not every frame.
 */
public abstract class TextHudModule extends HudModule {
    private String lastText = "";
    private int lastWidth, lastHeight;
    private float lastTextScale = -1;
    private boolean lastBold, lastItalic;

    protected TextHudModule(String id, String name, String description, HudCategory category,
                            boolean defaultEnabled, int defaultX, int defaultY) {
        super(id, name, description, category, defaultEnabled, defaultX, defaultY);
    }

    /** The line to show. Keep this cheap; cache formatted strings and only rebuild them when the value changes. */
    protected abstract String text(HudContext ctx);

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        String t = text(ctx);
        if (!t.equals(lastText) || s.textScale != lastTextScale || s.bold != lastBold || s.italic != lastItalic) {
            lastText = t; lastTextScale = s.textScale; lastBold = s.bold; lastItalic = s.italic;
            lastWidth = Math.round(c.textWidth(t, s.bold, s.italic) * s.textScale);
            lastHeight = Math.round(c.lineHeight() * s.textScale);
        }
        return new int[]{lastWidth, lastHeight};
    }

    @Override
    protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {
        c.push();
        c.translate(x, y);
        c.scale(s.textScale);
        c.drawText(lastText, 0, 0, s.textArgb(), s.textShadow, s.bold, s.italic);
        c.pop();
    }
}
