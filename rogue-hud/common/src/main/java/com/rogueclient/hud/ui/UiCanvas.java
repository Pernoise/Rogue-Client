package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudCanvas;

/** HudCanvas plus clipping, which the scrolling menu needs. clip() pushes a scissor, unclip() pops it. */
public interface UiCanvas extends HudCanvas {
    void clip(int x1, int y1, int x2, int y2);
    void unclip();

    /** Draws a bundled GUI image by name (e.g. "logo") scaled to w x h. Platforms without images may ignore it. */
    default void drawImage(String name, int x, int y, int w, int h) {}
    /** Draws the local player's character in the box (x1,y1)-(x2,y2); it turns toward the mouse. */
    default void drawPlayer(int x1, int y1, int x2, int y2, int size, float mouseX, float mouseY) {}
}
