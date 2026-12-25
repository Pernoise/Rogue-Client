package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class HitCounterModule extends TextHudModule {
    private int last = -1;
    private String cached = "";

    public HitCounterModule() {
        super("hits", "Hit Counter", "Counts the hits you land (reset when you join a world).", HudCategory.COMBAT, false, 62, 180);
    }

    @Override
    protected String text(HudContext ctx) {
        int h = HudManager.get().combat().hits();
        if (h != last) { last = h; cached = "Hits: " + h; }
        return cached;
    }
}
