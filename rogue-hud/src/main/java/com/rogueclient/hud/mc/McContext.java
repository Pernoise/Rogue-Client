package com.rogueclient.hud.mc;

import com.rogueclient.hud.core.HudContext;
import net.minecraft.client.MinecraftClient;

public final class McContext implements HudContext {
    private final MinecraftClient mc = MinecraftClient.getInstance();

    @Override public int fps() { return mc.getCurrentFps(); } // already computed by the game; no extra work
    @Override public long millis() { return System.currentTimeMillis(); }
    @Override public boolean inWorld() { return mc.world != null && mc.player != null; }
}
