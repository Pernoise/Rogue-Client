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
}
