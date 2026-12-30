package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class DirectionModule extends TextHudModule {
    private final HudOption format = addOption(HudOption.choice("format", "Format", "Short", "Short", "Full", "Full + axis"));
    private final HudOption eight = addOption(HudOption.bool("eightWay", "8 directions", false));
    private String lastDir = "";
    private String lastFormat = "";
    private String cached = "";

    public DirectionModule() {
        super("direction", "Direction", "Shows the direction you are facing.", HudCategory.INFORMATION, false, 62, 92);
    }

    @Override
    protected String text(HudContext ctx) {
        String f = format.getChoice();
        String dir = HudFormat.direction(ctx.yaw(), eight.getBool(), !f.equals("Short"));
        String ax = f.equals("Full + axis") ? HudFormat.axis(ctx.yaw()) : "";
        String key = dir + ax;
        if (!key.equals(lastDir) || !f.equals(lastFormat)) {
            lastDir = key; lastFormat = f;
            cached = ax.isEmpty() ? dir : dir + " (" + ax + ")";
        }
        return cached;
    }
}
