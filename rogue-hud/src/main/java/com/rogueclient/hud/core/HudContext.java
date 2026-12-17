package com.rogueclient.hud.core;

/** Read-only game state supplied by the platform layer. Modules never touch Minecraft classes directly. */
public interface HudContext {
    int fps();
    long millis();
    boolean inWorld();
}
