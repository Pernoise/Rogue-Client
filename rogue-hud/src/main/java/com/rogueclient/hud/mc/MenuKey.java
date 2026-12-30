package com.rogueclient.hud.mc;

import org.lwjgl.glfw.GLFW;

/**
 * Edge-detected polling of the menu key. Polled by both the HUD frame callback, the client tick and
 * the menu screen itself (they share the state), so a quick tap cannot be missed and holding the key
 * does not re-trigger. Polling keeps the key independent of Minecraft's keybinding API.
 */
final class MenuKey {
    private static boolean wasDown;
    private MenuKey() {}

    /** True exactly once per physical press. */
    static boolean pollPressed(long window, int keyCode) {
        boolean down = GLFW.glfwGetKey(window, keyCode) == GLFW.GLFW_PRESS;
        boolean edge = down && !wasDown;
        wasDown = down;
        return edge;
    }
}
