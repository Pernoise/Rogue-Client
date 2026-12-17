package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudCanvas;

/** HudCanvas plus clipping, which the scrolling menu needs. clip() pushes a scissor, unclip() pops it. */
public interface UiCanvas extends HudCanvas {
    void clip(int x1, int y1, int x2, int y2);
    void unclip();
}
