package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class SprintModule extends TextHudModule {
    private final HudOption showWalking = addOption(HudOption.bool("showWalking", "Show when walking", true));

    public SprintModule() {
        super("sprint", "Sprint Status", "Shows whether you are sprinting, sneaking or walking.", HudCategory.PLAYER, false, 62, 70);
    }

    @Override
    protected String text(HudContext ctx) {
        PlayerState st = ctx.preview() ? PlayerState.SPRINTING : ctx.playerState();
        return switch (st) {
            case SPRINTING -> "Sprinting";
            case SNEAKING -> "Sneaking";
            case FLYING -> "Flying";
            case WALKING, STANDING -> showWalking.getBool() ? (st == PlayerState.WALKING ? "Walking" : "Standing") : "";
        };
    }
}
