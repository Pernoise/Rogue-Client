package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * The Rogue Client menu: dark window with a left sidebar (Client / Settings / About / Links) and a
 * page area, plus the drag-and-drop layout editor mode. Pure Java: the Minecraft screen only feeds it
 * mouse state and a canvas each frame.
 */
public final class MenuController {
    public enum Mode { WINDOW, EDITOR }

    private static final int SIDEBAR_W = 108;

    private final HudManager hud;
    private final Ui ui = new Ui();
    private final List<MenuPage> pages = new ArrayList<>();
    private final ClientPage clientPage;
    private final LayoutEditor editor;
    private final SettingsPage settingsPage;
    private int pageIndex = 0; // Client is the default page
    private Mode mode = Mode.WINDOW;
    private boolean closeRequested;
    private int screenW, screenH;
    private double pendingWheel;
    private final String versionLine;

    public MenuController(HudManager hud, Consumer<String> urlOpener, MenuInfo info) {
        this.hud = hud;
        this.clientPage = new ClientPage(hud);
        this.settingsPage = new SettingsPage(hud);
        this.editor = new LayoutEditor(hud);
        pages.add(clientPage);
        pages.add(settingsPage);
        pages.add(new AboutPage(info));
        pages.add(new LinksPage(urlOpener));
        this.versionLine = "v" + info.hudVersion().split("\\+")[0];
    }

    public SettingsPage settings() { return settingsPage; }
    public int screenW() { return screenW; }
    public int screenH() { return screenH; }
    public Mode mode() { return mode; }
    public boolean closeRequested() { return closeRequested; }
    public void requestClose() { closeRequested = true; }
    public int pageIndex() { return pageIndex; }
    public void selectPage(int i) { if (i >= 0 && i < pages.size()) pageIndex = i; }

    public void openEditor(String moduleId) { mode = Mode.EDITOR; editor.select(moduleId); }
    public void closeEditor() { mode = Mode.WINDOW; }
    public void openClientPage(String expandModuleId) {
        mode = Mode.WINDOW; pageIndex = 0; clientPage.expand(expandModuleId);
    }

    /** Accumulates scroll input between frames. */
    public void addWheel(double v) { pendingWheel += v; }

    public static String keyName(int glfwCode) {
        return switch (glfwCode) {
            case 344 -> "Right Shift"; case 340 -> "Left Shift"; case 345 -> "Right Ctrl";
            case 341 -> "Left Ctrl"; case 346 -> "Right Alt"; case 342 -> "Left Alt";
            case 258 -> "Tab"; case 280 -> "Caps Lock";
            default -> glfwCode >= 65 && glfwCode <= 90 ? String.valueOf((char) glfwCode) : "Key " + glfwCode;
        };
    }

    public void frame(UiCanvas c, int sw, int sh, int mx, int my, boolean down) {
        screenW = sw; screenH = sh;
        double wheel = pendingWheel; pendingWheel = 0;
        ui.begin(c, mx, my, down, wheel);

        if (mode == Mode.EDITOR) { editor.frame(ui, this, sw, sh, wheel); return; }

        ui.fill(0, 0, sw, sh, Palette.DIM);

        int ww = Math.min(sw - 24, 580), wh = Math.min(sh - 24, 380);
        int wx = (sw - ww) / 2, wy = (sh - wh) / 2;
        ui.card(wx, wy, ww, wh, 6, Palette.BACKGROUND, Palette.BORDER);

        drawSidebar(wx, wy, wh);
        pages.get(pageIndex).draw(ui, this, wx + SIDEBAR_W + 1, wy, ww - SIDEBAR_W - 1, wh);
    }

    private void drawSidebar(int x, int y, int h) {
        ui.rect(x + 1, y + 1, SIDEBAR_W - 1, h - 2, 5, Palette.PANEL);
        ui.fill(x + SIDEBAR_W, y + 6, x + SIDEBAR_W + 1, y + h - 6, Palette.BORDER);

        ui.bold("ROGUE", x + 14, y + 14, Palette.TEXT);
        ui.text("CLIENT", x + 14, y + 25, Palette.TEXT_DIM);
        ui.fill(x + 14, y + 40, x + SIDEBAR_W - 14, y + 41, Palette.BORDER);

        int ny = y + 50;
        for (int i = 0; i < pages.size(); i++) {
            int ix = x + 8, iw = SIDEBAR_W - 16, ih = 20;
            boolean sel = i == pageIndex, hov = ui.hover(ix, ny, iw, ih);
            if (sel || hov) ui.rect(ix, ny, iw, ih, 3, sel ? Palette.HOVER : 0xFF121212);
            if (sel) ui.rect(ix, ny + 4, 2, ih - 8, 1, Palette.SELECT);
            ui.text(pages.get(i).title(), ix + 10, ny + 6, sel ? Palette.TEXT : (hov ? 0xFFCCCCCC : Palette.TEXT_DIM));
            if (hov && ui.pressed) pageIndex = i;
            ny += ih + 2;
        }
        ui.text(versionLine, x + 14, y + h - 16, Palette.TEXT_DISABLED);
    }
}
