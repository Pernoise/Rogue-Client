package com.rogueclient.hud.mc;

import com.rogueclient.hud.render.PanoramaLayout;
import com.rogueclient.hud.style.HudColors;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.Identifier;

/** Draws the Rogue background (two flat images, slow pan, dip to ebony between them) in place of the rotating cube. */
public final class TitleBackground {
    private static final Identifier[] IMAGES = {
            Identifier.of("rogueclient_hud", "textures/gui/title/panorama_1.png"),
            Identifier.of("rogueclient_hud", "textures/gui/title/panorama_2.png")};
    private static final long START = System.currentTimeMillis();

    private TitleBackground() {}

    public static void draw(DrawContext ctx, int width, int height) {
        PanoramaLayout.Frame f = PanoramaLayout.at(System.currentTimeMillis() - START, width, height);
        GuiImages.texture(ctx, IMAGES[f.image()], 0, 0, width, height, f.u(), f.v(), f.regionW(), f.regionH(),
                PanoramaLayout.TEX_W, PanoramaLayout.TEX_H);
        // A constant light dim keeps the buttons readable; the dip overlay hides the image swap.
        float dim = Math.min(1f, 0.20f + f.darkness() * 0.80f);
        ctx.fill(0, 0, width, height, HudColors.argb(0x080404, dim));
    }
}
