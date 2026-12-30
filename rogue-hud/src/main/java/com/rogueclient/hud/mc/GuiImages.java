package com.rogueclient.hud.mc;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.util.Identifier;

/** The two non-text draw calls the menu needs (a bundled image and the player model), isolated for easy version fixes. */
final class GuiImages {
    private static final Identifier LOGO = Identifier.of("rogueclient_hud", "textures/gui/logo.png");
    private static final int LOGO_PX = 96;

    private static final Identifier TITLE = Identifier.of("rogueclient_hud", "textures/gui/title_logo.png");

    private GuiImages() {}

    static void image(DrawContext ctx, String name, int x, int y, int w, int h) {
        if ("title".equals(name)) {
            texture(ctx, TITLE, x, y, w, h, 0f, 0f, 720, 63, 720, 63);
            return;
        }
        if (!"logo".equals(name)) return;
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, LOGO, x, y, 0f, 0f, w, h, LOGO_PX, LOGO_PX, LOGO_PX, LOGO_PX);
    }

    /** Draws a region (u,v,rw,rh) of a texture of size texW x texH stretched over the box (x,y,w,h). */
    static void texture(DrawContext ctx, Identifier id, int x, int y, int w, int h, float u, float v, int rw, int rh, int texW, int texH) {
        ctx.drawTexture(RenderPipelines.GUI_TEXTURED, id, x, y, u, v, w, h, rw, rh, texW, texH);
    }

    static void player(DrawContext ctx, int x1, int y1, int x2, int y2, int size, float mouseX, float mouseY) {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        InventoryScreen.drawEntity(ctx, x1, y1, x2, y2, size, 0.0625F, mouseX, mouseY, mc.player);
    }
}
