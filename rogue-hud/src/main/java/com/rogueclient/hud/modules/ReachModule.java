package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class ReachModule extends TextHudModule {
    private final HudOption decimals = addOption(HudOption.intRange("decimals", "Decimals", 2, 1, 3));
    private final HudOption hold = addOption(HudOption.intRange("holdSeconds", "Hold (seconds, 0 = until next hit)", 0, 0, 30));
    private final HudOption label = addOption(HudOption.bool("label", "Show label", true));
    private double lastReach = -2;
    private int lastDec = -1; private boolean lastLabel;
    private String cached = "";

    public ReachModule() {
        super("reach", "Reach", "Shows the distance of your last hit.", HudCategory.COMBAT, false, 62, 136);
    }

    @Override
    protected String text(HudContext ctx) {
        double r = HudManager.get().combat().lastReach(ctx.millis(), hold.getInt() * 1000);
        if (ctx.preview() && r < 0) r = 3.0;
        int dec = decimals.getInt(); boolean lab = label.getBool();
        if (r != lastReach || dec != lastDec || lab != lastLabel) {
            lastReach = r; lastDec = dec; lastLabel = lab;
            String v = r < 0 ? "-" : String.format("%." + dec + "f", r);
            cached = lab ? v + " blocks" : v;
        }
        return cached;
    }
}
