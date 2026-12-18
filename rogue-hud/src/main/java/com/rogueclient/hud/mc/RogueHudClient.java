package com.rogueclient.hud.mc;

import com.rogueclient.hud.config.HudConfig;
import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.modules.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public final class RogueHudClient implements ClientModInitializer {
    private static final long AUTOSAVE_QUIET_MS = 1500;

    private final McCanvas canvas = new McCanvas();
    private final McContext context = new McContext();
    private boolean leftWasDown, rightWasDown;
    private int lastHurtTime;

    @Override
    public void onInitializeClient() {
        HudManager hud = HudManager.get();

        // Registering a module is the only step needed to add one. Order = order inside each menu category.
        hud.register(new FpsModule());
        hud.register(new CpsModule());
        hud.register(new KeystrokesModule());
        hud.register(new ArmorStatusModule());
        hud.register(new PotionEffectsModule());
        hud.register(new ClockModule());
        hud.register(new PingModule());
        hud.register(new CoordinatesModule());
        hud.register(new DirectionModule());
        hud.register(new SprintModule());
        hud.register(new ReachModule());
        hud.register(new ComboModule());
        hud.register(new HitCounterModule());
        hud.register(new TotemCounterModule());
        hud.register(new ItemCounterModule());
        hud.register(new MemoryModule());
        CrosshairModule crosshair = new CrosshairModule();
        hud.register(crosshair);

        // One config file, in the game's config dir. Loaded after registration so every module gets its saved state.
        HudConfig config = new HudConfig(FabricLoader.getInstance().getConfigDir().resolve("rogueclient").resolve("hud.json"), hud);
        config.load();

        // Main HUD layer.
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

        // Crosshair: replaces the vanilla one only while our module is enabled; otherwise vanilla draws as usual.
        HudElementRegistry.replaceElement(VanillaHudElements.CROSSHAIR, original -> (drawContext, tickCounter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (!crosshair.isEnabled()) { original.render(drawContext, tickCounter); return; }
            if (mc.options.hudHidden || !mc.options.getPerspective().isFirstPerson()) return; // same visibility rule as vanilla
            canvas.begin(drawContext, mc.textRenderer);
            try {
                crosshair.drawCrosshair(canvas, drawContext.getScaledWindowWidth() / 2, drawContext.getScaledWindowHeight() / 2);
            } finally {
                canvas.end();
            }
        });

        // Combat: every client-side attack on an entity counts as a hit (the integrated server fires this event too, hence the check).
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (world.isClient() && entity instanceof LivingEntity) {
                double reach = hitResult != null ? player.getEyePos().distanceTo(hitResult.getPos()) : player.distanceTo(entity);
                hud.combat().onHit(reach, System.currentTimeMillis());
            }
            return ActionResult.PASS;
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> hud.combat().reset());

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            pollMenuKey(mc, hud); // also polled per tick so a tap is never missed while the HUD is hidden
            context.refresh();
            if (mc.player != null) { // taking damage ends your combo
                int hurt = mc.player.hurtTime;
                if (hurt > lastHurtTime) hud.combat().onDamageTaken();
                lastHurtTime = hurt;
            }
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
     * Mouse input for CPS and the keystrokes display: polls the two buttons once per rendered frame and records rising
     * edges. No mixin needed (so it survives Minecraft input-API changes). Only while in the world with no screen open.
     */
    private void sampleMouse(MinecraftClient mc, HudManager hud) {
        if (mc.currentScreen != null || mc.world == null) {
            leftWasDown = rightWasDown = false;
            hud.input().lmb = hud.input().rmb = false;
            return;
        }
        long window = mc.getWindow().getHandle();
        long now = System.currentTimeMillis();
        boolean l = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
        boolean r = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_RIGHT) == GLFW.GLFW_PRESS;
        if (l && !leftWasDown) hud.clicks().onPress(0, now);
        if (r && !rightWasDown) hud.clicks().onPress(1, now);
        leftWasDown = l; rightWasDown = r;
        hud.input().lmb = l; hud.input().rmb = r;
    }
}
