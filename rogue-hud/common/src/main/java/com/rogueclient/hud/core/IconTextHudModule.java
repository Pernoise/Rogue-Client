package com.rogueclient.hud.core;

import com.rogueclient.hud.style.HudStyle;

/** Base for "[item icon] text" modules (Totem Counter, Item Counter). The icon is optional. */
public abstract class IconTextHudModule extends HudModule {
    private static final int ICON = 16, GAP = 3;
    private String lastText = "";
    private int lastTw, lastTh;
    private float lastTextScale = -1;
    private boolean lastBold, lastItalic;
    private boolean hasIcon;
    private final int[] size = new int[2];

    protected IconTextHudModule(String id, String name, String description, HudCategory category,
                                boolean defaultEnabled, int defaultX, int defaultY) {
        super(id, name, description, category, defaultEnabled, defaultX, defaultY);
    }

    protected abstract String text(HudContext ctx);
    /** Icon handle (see {@link HudContext#itemIcon}) or null for text only. */
    protected abstract Object icon(HudContext ctx);

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        String t = text(ctx);
        hasIcon = icon(ctx) != null;
        if (t == null) t = "";
        if (!t.equals(lastText) || s.textScale != lastTextScale || s.bold != lastBold || s.italic != lastItalic) {
            lastText = t; lastTextScale = s.textScale; lastBold = s.bold; lastItalic = s.italic;
            lastTw = Math.round(c.textWidth(t, s.bold, s.italic) * s.textScale);
            lastTh = Math.round(c.lineHeight() * s.textScale);
        }
        size[0] = (hasIcon ? ICON + (lastTw > 0 ? GAP : 0) : 0) + lastTw;
        size[1] = Math.max(hasIcon ? ICON : 0, lastTh);
        return size;
    }

    @Override
    protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {
        int h = Math.max(hasIcon ? ICON : 0, lastTh);
        int tx = x;
        if (hasIcon) { c.drawItem(icon(ctx), x, y + (h - ICON) / 2); tx += ICON + GAP; }
        if (lastTw > 0) {
            c.push();
            c.translate(tx, y + (h - lastTh) / 2f);
            c.scale(s.textScale);
            c.drawText(lastText, 0, 0, s.textArgb(), s.textShadow, s.bold, s.italic);
            c.pop();
        }
    }
}
