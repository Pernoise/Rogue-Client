package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.HudCategory;
import com.rogueclient.hud.core.HudContext;
import com.rogueclient.hud.core.HudOption;
import com.rogueclient.hud.core.TextHudModule;

public final class FpsModule extends TextHudModule {
    private final HudOption format = addOption(
            HudOption.choice("format", "Format", "{fps} FPS", "{fps} FPS", "FPS: {fps}", "{fps}"));
    private int lastFps = -1;
    private String lastFormat = "";
    private String cached = "";

    public FpsModule() {
        super("fps", "FPS", "Shows your current frames per second.", HudCategory.PERFORMANCE, true, 4, 4);
    }

    @Override
    protected String text(HudContext ctx) {
        int fps = ctx.fps();
        String f = format.getChoice();
        // Rebuild the string only when the number or format changes (the game updates FPS about once a second).
        if (fps != lastFps || !f.equals(lastFormat)) {
            lastFps = fps; lastFormat = f;
            cached = f.replace("{fps}", Integer.toString(fps));
        }
        return cached;
    }
}
