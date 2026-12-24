package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

/**
 * Toggle-sprint indicator: tells you whether sprint is toggled on (Minecraft's "Toggle Sprint" accessibility
 * option), held, or off, rather than reporting what the player is doing.
 */
public final class SprintModule extends TextHudModule {
    private final HudOption showOff = addOption(HudOption.bool("showOff", "Show when off", true));
    private final HudOption colorize = addOption(HudOption.bool("colorize", "Color by state", false));
    private SprintKeyState last = SprintKeyState.OFF;

    public SprintModule() {
        super("sprint", "Sprint Status", "Shows whether sprint is toggled on.", HudCategory.PLAYER, false, 62, 70);
    }

    @Override
    protected String text(HudContext ctx) {
        SprintKeyState st = ctx.preview() ? SprintKeyState.TOGGLED : ctx.sprintKey();
        last = st;
        return switch (st) {
            case TOGGLED -> "Sprint: Toggled";
            case HELD -> "Sprint: Held";
            case OFF -> showOff.getBool() ? "Sprint: Off" : "";
        };
    }

    @Override
    protected int textColor(HudContext ctx, HudStyle s) {
        if (!colorize.getBool()) return s.textArgb();
        return switch (last) {
            case TOGGLED, HELD -> 0xFF4ADE80;
            case OFF -> 0xFF888888;
        };
    }
}
