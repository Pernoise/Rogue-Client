package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.render.HudText;
import com.rogueclient.hud.style.HudStyle;

/**
 * Armor pieces with durability, modelled on Uku's Armor HUD: vertical or horizontal, durability as bar /
 * number / percentage, optional "damaged pieces only", reversed order, and a low-durability warning
 * (red text and a bobbing icon below a configurable threshold).
 */
public final class ArmorStatusModule extends HudModule {
    private static final int ICON = 16, GAP = 3;
    private static final String[] SAMPLE_IDS = {"minecraft:netherite_helmet", "minecraft:netherite_chestplate",
            "minecraft:netherite_leggings", "minecraft:netherite_boots"};
    private static final float[] SAMPLE_FRAC = {0.92f, 0.64f, 0.35f, 0.12f};

    private final HudOption orientation = addOption(HudOption.choice("orientation", "Orientation", "Vertical", "Vertical", "Horizontal"));
    private final HudOption durability = addOption(HudOption.choice("durability", "Durability", "Bar", "Bar", "Numeric", "Percentage", "Bar + Percentage", "None"));
    private final HudOption shown = addOption(HudOption.choice("shown", "Show", "Worn pieces", "Worn pieces", "Damaged only"));
    private final HudOption reversed = addOption(HudOption.bool("reversed", "Reversed (boots first)", false));
    private final HudOption dynamic = addOption(HudOption.bool("dynamicColor", "Color text by durability", true));
    private final HudOption warning = addOption(HudOption.bool("warning", "Low durability warning", true));
    private final HudOption warnBelow = addOption(HudOption.intRange("warnBelow", "Warn below (%)", 15, 1, 50));

    // Per-frame layout state (computed in measure, consumed by draw in the same frame).
    private final Object[] handle = new Object[4];
    private final float[] frac = new float[4];
    private final boolean[] hasDura = new boolean[4];
    private final int[] remaining = new int[4];
    private final String[] text = new String[4];
    private final int[] textW = new int[4];
    private final String[] cacheKey = new String[4];
    private int count;
    private boolean horizontal, bar, hasText;
    private int textH;
    private final int[] size = new int[2];

    public ArmorStatusModule() {
        super("armor", "Armor Status", "Shows your armor pieces and their durability.", HudCategory.PLAYER, true, -4, 70);
    }

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        horizontal = orientation.getChoice().equals("Horizontal");
        String mode = durability.getChoice();
        bar = mode.equals("Bar") || mode.equals("Bar + Percentage");
        boolean numeric = mode.equals("Numeric");
        boolean percent = mode.equals("Percentage") || mode.equals("Bar + Percentage");
        hasText = numeric || percent;
        boolean damagedOnly = shown.getChoice().equals("Damaged only");
        textH = HudText.height(c, s.textScale);

        count = 0;
        for (int n = 0; n < 4; n++) {
            int slot = reversed.getBool() ? 3 - n : n;
            ItemView v = ctx.armor(slot);
            float f; Object h; boolean dura; int rem;
            if (v == null) {
                if (!ctx.preview()) continue;
                h = ctx.itemIcon(SAMPLE_IDS[slot]);
                if (h == null) continue;
                f = SAMPLE_FRAC[slot]; dura = true; rem = Math.round(f * 100);
            } else {
                h = v.handle(); f = v.fraction(); dura = v.damageable() && v.maxDamage() > 0; rem = v.remaining();
            }
            if (damagedOnly && !ctx.preview() && (!dura || f >= 1f)) continue;
            handle[count] = h; frac[count] = f; hasDura[count] = dura; remaining[count] = rem;
            String t = "";
            if (dura && hasText) t = numeric ? Integer.toString(rem) : Math.round(f * 100) + "%";
            // Re-measure only when the string changed.
            if (!t.equals(cacheKey[count])) { cacheKey[count] = t; textW[count] = t.isEmpty() ? 0 : HudText.width(c, s, t, s.textScale); }
            text[count] = t;
            count++;
        }
        if (count == 0) { size[0] = size[1] = 0; return size; }

        int w = 0, h = 0;
        if (horizontal) {
            for (int i = 0; i < count; i++) {
                w += Math.max(ICON, textW[i]) + (i > 0 ? GAP : 0);
                h = Math.max(h, ICON + (textW[i] > 0 ? 1 + textH : 0));
            }
        } else {
            for (int i = 0; i < count; i++) {
                w = Math.max(w, ICON + (textW[i] > 0 ? GAP + textW[i] : 0));
                h += ICON + (i > 0 ? 1 : 0);
            }
        }
        size[0] = w; size[1] = h;
        return size;
    }

    @Override
    protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {
        int cx = x, cy = y;
        for (int i = 0; i < count; i++) {
            boolean warn = warning.getBool() && hasDura[i] && frac[i] * 100f < warnBelow.getInt();
            int bob = warn ? (int) Math.round(Math.sin(ctx.millis() / 120.0)) : 0;
            int colW = horizontal ? Math.max(ICON, textW[i]) : ICON;
            int ix = horizontal ? cx + (colW - ICON) / 2 : cx;
            c.drawItem(handle[i], ix, cy + bob);

            if (bar && hasDura[i]) { // vanilla-style durability bar overlaid on the icon's bottom edge
                int bw = Math.round(13 * frac[i]);
                c.fillRect(ix + 2, cy + 13, ix + 15, cy + 15, 0xFF000000);
                c.fillRect(ix + 2, cy + 13, ix + 2 + bw, cy + 14, 0xFF000000 | HudFormat.durabilityColor(frac[i]));
            }
            if (textW[i] > 0) {
                int color = warn ? 0xFFFF4D4D : (dynamic.getBool() && hasDura[i] ? 0xFF000000 | HudFormat.durabilityColor(frac[i]) : s.textArgb());
                if (horizontal) HudText.draw(c, s, text[i], cx + (colW - textW[i]) / 2f, cy + ICON + 1, s.textScale, color);
                else HudText.draw(c, s, text[i], cx + ICON + GAP, cy + (ICON - textH) / 2f, s.textScale, color);
            }
            if (horizontal) cx += colW + GAP; else cy += ICON + 1;
        }
    }
}
