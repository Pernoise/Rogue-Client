package com.rogueclient.hud.mc;

import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.ui.MenuController;
import com.rogueclient.hud.ui.MenuInfo;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

/**
 * The only Minecraft Screen subclass. All menu logic lives in the pure-Java {@link MenuController};
 * this adapter feeds it the canvas, the mouse position and the left-button state every frame. Mouse
 * buttons are polled (not overridden) so this class does not depend on Minecraft's input-event
 * signatures, which change between versions. Escape closes via the default Screen behaviour.
 */
public final class RogueMenuScreen extends Screen {
    // Persist the controller so the selected page / expanded module survive closing and reopening.
    private static MenuController controller;

    private final McCanvas canvas = new McCanvas();

    public RogueMenuScreen() { super(Text.literal("Rogue Client")); }

    private static MenuController controller() {
        if (controller == null) {
            FabricLoader fl = FabricLoader.getInstance();
            String hudV = fl.getModContainer("rogueclient_hud").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("dev");
            String mcV = fl.getModContainer("minecraft").map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("?");
            controller = new MenuController(HudManager.get(), BrowserOpener::open, new MenuInfo(hudV, mcV));
        }
        return controller;
    }

    private boolean started;

    @Override
    protected void init() {
        // Right Shift lands on the layout editor (like Lunar). init() also runs on window resize; only start once.
        if (!started) { started = true; controller().openEditor(null); }
        HudManager.get().setPreview(true); // modules show sample content while the menu is open
    }

    @Override
    public void removed() {
        HudManager.get().setPreview(false);
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        MenuController menu = controller();
        long window = MinecraftClient.getInstance().getWindow().getHandle();
        boolean down = GLFW.glfwGetMouseButton(window, GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;

        canvas.begin(context, this.textRenderer);
        try {
            menu.frame(canvas, context.getScaledWindowWidth(), context.getScaledWindowHeight(), mouseX, mouseY, down);
        } finally {
            canvas.end();
        }

        if (MenuKey.pollPressed(window, HudManager.get().menuKey()) || menu.closeRequested()) close();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        controller().addWheel(verticalAmount);
        return true;
    }

    @Override
    public void renderBackground(DrawContext context, int mouseX, int mouseY, float deltaTicks) {
        // The menu draws its own dimming; skip the vanilla blurred background.
    }
}
