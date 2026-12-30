package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class ComboModule extends TextHudModule {
    private final HudOption timeout = addOption(HudOption.intRange("timeoutSeconds", "Reset after (seconds, 0 = only when hit)", 3, 0, 10));
    private final HudOption hideZero = addOption(HudOption.bool("hideZero", "Hide at 0", false));
    private int last = -1; private boolean lastLabel = true;
    private String cached = "";

    public ComboModule() {
        super("combo", "Combo Counter", "Counts your consecutive hits until you are hit.", HudCategory.COMBAT, false, 62, 158);
    }

    @Override
    protected String text(HudContext ctx) {
        CombatTracker t = HudManager.get().combat();
        t.setComboTimeoutMs(timeout.getInt() * 1000);
        int c = t.combo(ctx.millis());
        if (ctx.preview() && c == 0) c = 5;
        if (c == 0 && hideZero.getBool()) return "";
        if (c != last) { last = c; cached = "Combo: " + c; }
        return cached;
    }
}
