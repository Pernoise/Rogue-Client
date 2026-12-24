package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudColors;
import com.rogueclient.hud.style.HudStyle;

import java.util.ArrayList;
import java.util.List;

/**
 * Custom crosshair. Not a placed panel: when enabled it replaces the vanilla crosshair, centred on the screen
 * (the Minecraft layer calls {@link #drawCrosshair}). It has its own options instead of the panel style.
 */
public final class CrosshairModule extends HudModule {
    private final HudOption shape = addOption(HudOption.choice("shape", "Shape", "Cross", "Cross", "Dot", "Circle", "Square"));
    private final HudOption color = addOption(HudOption.color("color", "Color", 0xFFFFFF));
    private final HudOption opacity = addOption(HudOption.intRange("opacity", "Opacity (%)", 90, 10, 100));
    private final HudOption length = addOption(HudOption.intRange("size", "Size", 5, 1, 24));
    private final HudOption thickness = addOption(HudOption.intRange("thickness", "Thickness", 1, 1, 6));
    private final HudOption gap = addOption(HudOption.intRange("gap", "Gap", 3, 0, 12));
    private final HudOption centerDot = addOption(HudOption.bool("centerDot", "Center dot", false));
    private final HudOption outline = addOption(HudOption.bool("outline", "Outline", true));

    private final List<int[]> rects = new ArrayList<>();

    public CrosshairModule() {
        super("crosshair", "Crosshair", "Replaces the vanilla crosshair with a customizable one.", HudCategory.VISUAL, false, 0, 0);
    }

    @Override public boolean hasPosition() { return false; }
    @Override public boolean usesPanel() { return false; }
    @Override public boolean usesStyle() { return false; }

    // Never drawn by the panel renderer (hasPosition() == false); required by the base class.
    @Override protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) { return new int[]{0, 0}; }
    @Override protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {}

    /** Draws the crosshair centred on (cx, cy). */
    public void drawCrosshair(HudCanvas c, int cx, int cy) {
        buildShape(cx, cy);
        int fill = HudColors.argb(color.getColor(), opacity.getInt() / 100f);
        if (outline.getBool()) {
            int oc = HudColors.argb(0x000000, Math.min(1f, opacity.getInt() / 100f * 0.85f));
            for (int[] r : rects) c.fillRect(r[0] - 1, r[1] - 1, r[2] + 1, r[3] + 1, oc);
        }
        for (int[] r : rects) c.fillRect(r[0], r[1], r[2], r[3], fill);
    }

    /** Rectangles (x1,y1,x2,y2) that make up the current shape, centred on (cx, cy). Exposed for tests. */
    List<int[]> buildShape(int cx, int cy) {
        rects.clear();
        int len = length.getInt(), t = thickness.getInt(), g = gap.getInt();
        int lo = t / 2, hi = t - lo; // thickness split around the centre line
        String sh = shape.getChoice();
        if (sh.equals("Dot")) {
            rects.add(new int[]{cx - len / 2, cy - len / 2, cx - len / 2 + len, cy - len / 2 + len});
        } else if (sh.equals("Circle")) {
            circle(cx, cy, len, t);
        } else if (sh.equals("Square")) {
            {
                int a = len;
                rects.add(new int[]{cx - a, cy - a, cx + a + 1, cy - a + t});          // top
                rects.add(new int[]{cx - a, cy + a + 1 - t, cx + a + 1, cy + a + 1});  // bottom
                rects.add(new int[]{cx - a, cy - a + t, cx - a + t, cy + a + 1 - t});  // left
                rects.add(new int[]{cx + a + 1 - t, cy - a + t, cx + a + 1, cy + a + 1 - t}); // right
            }
        } else {
            { // Cross: arms are measured from the edges of the centre cell, so all four are symmetric
                rects.add(new int[]{cx - lo, cy - lo - g - len, cx + hi, cy - lo - g});   // up
                rects.add(new int[]{cx - lo, cy + hi + g, cx + hi, cy + hi + g + len});   // down
                rects.add(new int[]{cx - lo - g - len, cy - lo, cx - lo - g, cy + hi});   // left
                rects.add(new int[]{cx + hi + g, cy - lo, cx + hi + g + len, cy + hi});   // right
            }
        }
        if (centerDot.getBool() && !shape.getChoice().equals("Dot")) rects.add(new int[]{cx - lo, cy - lo, cx + hi, cy + hi});
        return rects;
    }

    private void circle(int cx, int cy, int radius, int t) {
        int inner = Math.max(0, radius - t);
        for (int dy = -radius; dy <= radius; dy++) {
            int ow = (int) Math.round(Math.sqrt(Math.max(0, radius * radius - dy * dy)));
            int iw = Math.abs(dy) < inner ? (int) Math.round(Math.sqrt(inner * inner - dy * dy)) : -1;
            if (iw < 0) rects.add(new int[]{cx - ow, cy + dy, cx + ow + 1, cy + dy + 1});
            else if (ow > iw) {
                rects.add(new int[]{cx - ow, cy + dy, cx - iw, cy + dy + 1});
                rects.add(new int[]{cx + iw + 1, cy + dy, cx + ow + 1, cy + dy + 1});
            }
        }
    }
}
