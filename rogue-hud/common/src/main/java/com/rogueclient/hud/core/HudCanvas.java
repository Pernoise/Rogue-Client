package com.rogueclient.hud.core;

/**
 * The only drawing surface modules and the panel renderer ever touch. The Minecraft-specific
 * implementation lives in {@code mc.McCanvas}; everything else is plain Java, so version-specific
 * rendering changes stay isolated to one class.
 */
public interface HudCanvas {
    void fillRect(int x1, int y1, int x2, int y2, int argb);
    int textWidth(String s, boolean bold, boolean italic);
    int lineHeight();
    void drawText(String s, int x, int y, int argb, boolean shadow, boolean bold, boolean italic);
    void push();
    void translate(float x, float y);
    void scale(float s);
    void pop();

    /** Selects the font (see HudFonts) for all following text measuring and drawing. Default: Minecraft's font. */
    default void font(String name) {}

    /** Draws a 16x16 item icon (the handle comes from {@link ItemView} / {@link HudContext#itemIcon}). */
    default void drawItem(Object handle, int x, int y) {}
}
