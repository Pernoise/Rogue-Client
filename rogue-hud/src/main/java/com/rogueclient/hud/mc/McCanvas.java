package com.rogueclient.hud.mc;

import com.rogueclient.hud.style.HudFonts;
import com.rogueclient.hud.ui.UiCanvas;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;

/**
 * HudCanvas on top of Minecraft's DrawContext. This (with McContext) is the only place that depends
 * on the rendering API of a specific Minecraft version. Targets 1.21.11 (2D matrix stack, ARGB colours).
 */
public final class McCanvas implements UiCanvas {
    private DrawContext ctx;
    private TextRenderer font;
    private String fontName = HudFonts.DEFAULT;

    public void begin(DrawContext ctx, TextRenderer font) { this.ctx = ctx; this.font = font; this.fontName = HudFonts.DEFAULT; }
    public void end() { this.ctx = null; this.font = null; }

    @Override public void fillRect(int x1, int y1, int x2, int y2, int argb) { ctx.fill(x1, y1, x2, y2, argb); }

    @Override public void font(String name) { this.fontName = name == null ? HudFonts.DEFAULT : name; }

    @Override public int textWidth(String s, boolean bold, boolean italic) { return font.getWidth(styled(s, bold, italic)); }
    @Override public int lineHeight() { return font.fontHeight; }

    @Override
    public void drawText(String s, int x, int y, int argb, boolean shadow, boolean bold, boolean italic) {
        ctx.drawText(font, styled(s, bold, italic), x, y, argb, shadow);
    }

    @Override public void clip(int x1, int y1, int x2, int y2) { ctx.enableScissor(x1, y1, x2, y2); }
    @Override public void unclip() { ctx.disableScissor(); }

    @Override
    public void drawItem(Object handle, int x, int y) {
        if (handle instanceof ItemStack stack && !stack.isEmpty()) ctx.drawItem(stack, x, y);
    }

    @Override public void drawImage(String name, int x, int y, int w, int h) { GuiImages.image(ctx, name, x, y, w, h); }

    @Override
    public void drawPlayer(int x1, int y1, int x2, int y2, int size, float mouseX, float mouseY) {
        GuiImages.player(ctx, x1, y1, x2, y2, size, mouseX, mouseY);
    }

    @Override public void push() { ctx.getMatrices().pushMatrix(); }
    @Override public void translate(float x, float y) { ctx.getMatrices().translate(x, y); }
    @Override public void scale(float s) { ctx.getMatrices().scale(s, s); }
    @Override public void pop() { ctx.getMatrices().popMatrix(); }

    private Text styled(String s, boolean bold, boolean italic) {
        Text t = Text.literal(s);
        return FontCompat.style(t, fontName, bold, italic);
    }
}
