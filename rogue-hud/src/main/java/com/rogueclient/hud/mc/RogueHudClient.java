package com.rogueclient.hud.mc;

import com.rogueclient.hud.config.HudConfig;
import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.modules.ClockModule;
import com.rogueclient.hud.modules.CpsModule;
import com.rogueclient.hud.modules.FpsModule;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class RogueHudClient implements ClientModInitializer {
    private static final long AUTOSAVE_QUIET_MS = 1500;

    private final McCanvas canvas = new McCanvas();
    private final McContext context = new McContext();
    private boolean leftWasDown, rightWasDown;

    @Override
    public void onInitializeClient() {
        HudManager hud = HudManager.get();

        // Registering a module is the only step needed to add one. Part 2 adds the rest here.
        hud.register(new FpsModule());
        hud.register(new CpsModule());
        hud.register(new ClockModule());

        // One config file, in the game's config dir. Loaded after registration so every module gets its saved state.
        HudConfig config = new HudConfig(FabricLoader.getInstance().getConfigDir().resolve("rogueclient").resolve("hud.json"), hud);
        config.load();

        HudElementRegistry.addLast(Identifier.of("rogueclient_hud", "hud"), (drawContext, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            pollMenuKey(mc, hud);
            if (mc.options.hudHidden) return; // respects F1
            sampleMouse(mc, hud);
            canvas.begin(drawContext, mc.textRenderer);
            try {
                hud.render(canvas, context, drawContext.getScaledWindowWidth(), drawContext.getScaledWindowHeight());
            } finally {
                canvas.end();
            }
        });

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            pollMenuKey(mc, hud); // also polled per tick so a tap is never missed while the HUD is hidden
            hud.tick(context);
            if (hud.saveDue(System.currentTimeMillis(), AUTOSAVE_QUIET_MS)) config.save(); // debounced, off the render path
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> { if (hud.isDirty()) config.save(); });
    }

    /** Opens the Rogue menu (Right Shift by default) while playing: in a world, with no other screen open. */
    private void pollMenuKey(MinecraftClient mc, HudManager hud) {
        if (mc.currentScreen instanceof RogueMenuScreen) return; // the menu screen polls the key itself (to close)
        if (mc.world == null || mc.currentScreen != null) { MenuKey.pollPressed(mc.getWindow().getHandle(), hud.menuKey()); return; }
        if (MenuKey.pollPressed(mc.getWindow().getHandle(), hud.menuKey())) mc.setScreen(new RogueMenuScreen());
    }

    /**
     * CPS input: polls the two mouse buttons once per rendered frame and records rising edges. This needs no
     * mixin (so it survives Minecraft input-API changes) and is precise enough since frames are far more
     * frequent than clicks. Only counted while in the world with no screen open.
     */
    private void sampleMouse(MinecraftClient mc, HudManager hud) {
        if (mc.currentScreen != null || mc.world == null) { leftWasDown = rightWasDown = false; return; }
        long window = mc.getWindow().getHandle();
        long now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftWasDown) hud.clicks().onPress(0, now);
        if (r && !rightWasDown) hud.clicks().onPress(1, now);
        leftWasDown = l; rightWasDown = r;
    }
}
