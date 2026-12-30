package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class TotemCounterModule extends IconTextHudModule {
    private static final String TOTEM = "minecraft:totem_of_undying";
    private final HudOption showIcon = addOption(HudOption.bool("icon", "Show icon", true));
    private final HudOption hideZero = addOption(HudOption.bool("hideZero", "Hide at 0", false));
    private int last = -1; private String cached = "";

    public TotemCounterModule() {
        super("totems", "Totem Counter", "Counts the totems of undying in your inventory.", HudCategory.COMBAT, false, 62, 202);
    }

    @Override
    protected String text(HudContext ctx) {
        int n = ctx.itemCount(TOTEM);
        if (n == 0 && hideZero.getBool() && !ctx.preview()) return null;
        if (n != last) { last = n; cached = "x" + n; }
        return cached;
    }

    @Override protected Object icon(HudContext ctx) { return showIcon.getBool() ? ctx.itemIcon(TOTEM) : null; }

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        if (text(ctx) == null) return new int[]{0, 0};
        return super.measureContent(c, s, ctx);
    }
}
