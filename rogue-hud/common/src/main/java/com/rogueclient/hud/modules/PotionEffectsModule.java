package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

import com.rogueclient.hud.render.HudText;

import java.util.ArrayList;
import java.util.List;

/** Active status effects: colour dot, name + level, and remaining time. */
public final class PotionEffectsModule extends HudModule {
    private static final List<EffectView> SAMPLE = java.util.Collections.unmodifiableList(java.util.Arrays.asList(
            new EffectView("Speed", 1, 20 * 90, false, 0x7CAFC6),
            new EffectView("Strength", 0, 20 * 45, false, 0x932423)));

    private final HudOption showTime = addOption(HudOption.bool("time", "Show time", true));
    private final HudOption showLevel = addOption(HudOption.bool("level", "Show level", true));
    private final HudOption dots = addOption(HudOption.bool("dots", "Color dots", true));

    private List<EffectView> source;
    private int lastSecondBucket = -1;
    private final List<String> lines = new ArrayList<>();
    private final List<Integer> colors = new ArrayList<>();
    private final int[] size = new int[2];
    private int rowH, dotW;

    public PotionEffectsModule() {
        super("potions", "Potion Effects", "Shows your active status effects and their time left.", HudCategory.PLAYER, false, -4, 140);
    }

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        List<EffectView> fx = ctx.effects();
        if (fx.isEmpty() && ctx.preview()) fx = SAMPLE;
        int bucket = (int) (ctx.millis() / 250);
        if (fx != source || bucket != lastSecondBucket) { // rebuild text only when the effect list changes or the display could tick
            source = fx; lastSecondBucket = bucket;
            lines.clear(); colors.clear();
            for (EffectView e : fx) {
                StringBuilder sb = new StringBuilder(e.name());
                if (showLevel.getBool() && e.amplifier() > 0) sb.append(' ').append(HudFormat.roman(e.amplifier() + 1));
                if (showTime.getBool()) sb.append("  ").append(HudFormat.time(e.ticks(), e.infinite()));
                lines.add(sb.toString());
                colors.add(e.color());
            }
        }
        if (lines.isEmpty()) { size[0] = size[1] = 0; return size; }
        rowH = Math.round((c.lineHeight() + 2) * s.textScale);
        dotW = dots.getBool() ? Math.round(6 * s.textScale) + 3 : 0;
        int w = 0;
        for (String l : lines) w = Math.max(w, HudText.width(c, s, l, s.textScale));
        size[0] = dotW + w;
        size[1] = lines.size() * rowH - Math.round(2 * s.textScale);
        return size;
    }

    @Override
    protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {
        int th = HudText.height(c, s.textScale);
        for (int i = 0; i < lines.size(); i++) {
            int ry = y + i * rowH;
            if (dotW > 0) {
                int d = Math.round(6 * s.textScale);
                c.fillRect(x, ry + (th - d) / 2, x + d, ry + (th - d) / 2 + d, 0xFF000000 | colors.get(i));
            }
            HudText.draw(c, s, lines.get(i), x + dotW, ry, s.textScale, s.textArgb());
        }
    }
}
