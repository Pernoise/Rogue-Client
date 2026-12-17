package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.ClickTracker;
import com.rogueclient.hud.core.HudCategory;
import com.rogueclient.hud.core.HudContext;
import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.HudOption;
import com.rogueclient.hud.core.TextHudModule;

public final class CpsModule extends TextHudModule {
    private final HudOption mode = addOption(HudOption.choice("mode", "Buttons", "LMB", "LMB", "RMB", "Both"));
    private final HudOption label = addOption(HudOption.bool("label", "Show label", true));
    private int lastL = -1, lastR = -1;
    private String lastMode = "";
    private boolean lastLabel;
    private String cached = "";

    public CpsModule() {
        super("cps", "CPS", "Shows your clicks per second.", HudCategory.COMBAT, true, 4, 26);
    }

    @Override
    protected String text(HudContext ctx) {
        ClickTracker t = HudManager.get().clicks();
        long now = ctx.millis();
        int l = t.cps(ClickTracker.LEFT, now), r = t.cps(ClickTracker.RIGHT, now);
        String m = mode.getChoice();
        boolean lab = label.getBool();
        if (l != lastL || r != lastR || !m.equals(lastMode) || lab != lastLabel) {
            lastL = l; lastR = r; lastMode = m; lastLabel = lab;
            String v = switch (m) {
                case "RMB" -> Integer.toString(r);
                case "Both" -> l + " | " + r;
                default -> Integer.toString(l);
            };
            cached = lab ? v + " CPS" : v;
        }
        return cached;
    }
}
