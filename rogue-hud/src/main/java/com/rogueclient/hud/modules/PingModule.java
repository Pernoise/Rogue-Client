package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class PingModule extends TextHudModule {
    private final HudOption colorByValue = addOption(HudOption.bool("colorByValue", "Color by quality", false));
    private final HudOption label = addOption(HudOption.bool("label", "Show label", true));
    private int lastPing = Integer.MIN_VALUE;
    private boolean lastLabel;
    private String cached = "";

    public PingModule() {
        super("ping", "Ping", "Shows your latency to the server.", HudCategory.INFORMATION, false, 62, 4);
    }

    @Override
    protected String text(HudContext ctx) {
        int ping = ctx.ping();
        boolean lab = label.getBool();
        if (ping != lastPing || lab != lastLabel) {
            lastPing = ping; lastLabel = lab;
            String v = ping < 0 ? "-" : Integer.toString(ping);
            cached = lab ? v + " ms" : v;
        }
        return cached;
    }

    @Override
    protected int textColor(HudContext ctx, HudStyle s) {
        if (!colorByValue.getBool() || lastPing < 0) return s.textArgb();
        int rgb = lastPing < 60 ? 0x4ADE80 : lastPing < 120 ? 0xFFD93D : lastPing < 200 ? 0xFF9F43 : 0xFF4D4D;
        return 0xFF000000 | rgb;
    }
}
