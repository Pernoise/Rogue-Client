package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.HudModule;
import com.rogueclient.hud.style.StyleKey;

import java.util.List;

/**
 * Lunar-style layout mode: your real HUD stays on screen and you simply drag things around.
 * - Drag a panel to move it (snaps to screen edges/centre); scroll over it to resize it.
 * - A slim toolbar at the top centre opens the menu pages (Client / Settings / About / Links).
 * - Selecting a module shows a small floating bar next to it (Settings / Reset / Disable).
 * There is no large window in this mode.
 */
public final class LayoutEditor {
    private static final int SNAP = 5;
    private static final int TOOL_Y = 4, TOOL_H = 22, BTN_H = 16;

    private final HudManager hud;
    private HudModule selected;
    private boolean dragging;
    private int dragOffX, dragOffY;
    private int guideX = -1, guideY = -1;

    public LayoutEditor(HudManager hud) { this.hud = hud; }

    public void select(String moduleId) { selected = moduleId == null ? null : hud.module(moduleId); dragging = false; }
    public HudModule selected() { return selected; }

    public void frame(Ui ui, MenuController menu, int sw, int sh, double wheel) {
        List<HudModule> mods = hud.modules();

        // --- toolbar / floating-bar geometry (these areas must not start a drag) ---
        List<String> titles = menu.pageTitles();
        int btnGap = 2, pad = 3, logo = 14, total = pad * 2 - btnGap + logo + 5;
        int[] bw = new int[titles.size()];
        for (int i = 0; i < bw.length; i++) { bw[i] = ui.width(titles.get(i)) + 18; total += bw[i] + btnGap; }
        int tx = (sw - total) / 2;

        int[] fl = floatingFor(ui, sw);
        boolean overUi = inRect(ui.mx, ui.my, tx, TOOL_Y, total, TOOL_H) || (fl != null && inRect(ui.mx, ui.my, fl[0], fl[1], fl[2], fl[3]));

        // --- hover / selection / drag on the real panels ---
        HudModule hovered = null;
        if (!overUi && !dragging) {
            for (int i = mods.size() - 1; i >= 0; i--) {
                HudModule m = mods.get(i);
                if (m.isEnabled() && m.hasPosition() && inside(m, ui.mx, ui.my)) { hovered = m; break; }
            }
        }
        if (ui.pressed && !overUi) {
            if (hovered != null) {
                selected = hovered;
                dragging = true;
                dragOffX = ui.mx - hovered.bounds[0];
                dragOffY = ui.my - hovered.bounds[1];
            } else {
                selected = null; // click on empty space deselects
            }
        }
        if (!ui.down) { dragging = false; guideX = guideY = -1; }

        if (dragging && selected != null && selected.isEnabled()) {
            int w = selected.bounds[2], h = selected.bounds[3];
            int nx = ui.mx - dragOffX, ny = ui.my - dragOffY;
            guideX = guideY = -1;
            int[] xs = {0, (sw - w) / 2, sw - w};
            int[] ys = {0, (sh - h) / 2, sh - h};
            for (int c : xs) if (Math.abs(nx - c) <= SNAP) { nx = c; guideX = c == (sw - w) / 2 ? sw / 2 : (c == 0 ? 0 : sw - 1); }
            for (int c : ys) if (Math.abs(ny - c) <= SNAP) { ny = c; guideY = c == (sh - h) / 2 ? sh / 2 : (c == 0 ? 0 : sh - 1); }
            nx = Math.max(0, Math.min(sw - w, nx));
            ny = Math.max(0, Math.min(sh - h, ny));
            selected.setPosition(nx, ny);
        }

        // Mouse wheel over a panel scales it.
        if (wheel != 0 && !overUi) {
            HudModule target = hovered != null ? hovered : (selected != null && inside(selected, ui.mx, ui.my) ? selected : null);
            if (target != null && target.isEnabled()) {
                float cur = (Float) (target.overrides().has(StyleKey.SCALE) ? target.overrides().get(StyleKey.SCALE)
                        : hud.globalStyle().get(StyleKey.SCALE));
                target.setScale(Math.round((cur + (float) wheel * 0.05f) * 100f) / 100f);
                selected = target;
            }
        }

        // --- drawing ---
        if (hud.showCharacter()) drawCharacter(ui, sw, sh);
        if (guideX >= 0) ui.fill(guideX, 0, guideX + 1, sh, 0x66FFFFFF);
        if (guideY >= 0) ui.fill(0, guideY, sw, guideY + 1, 0x66FFFFFF);
        for (HudModule m : mods) {
            if (!m.isEnabled() || !m.hasPosition() || m.bounds[2] <= 0) continue;
            boolean sel = m == selected, hov = m == hovered;
            int[] b = m.bounds;
            int col = sel ? 0xFFFFFFFF : hov ? 0xAAFFFFFF : 0x44FFFFFF;
            ui.outline(b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, 2, col);
            if (sel) for (int[] p : new int[][]{{b[0] - 2, b[1] - 2}, {b[0] + b[2] - 1, b[1] - 2}, {b[0] - 2, b[1] + b[3] - 1}, {b[0] + b[2] - 1, b[1] + b[3] - 1}})
                ui.fill(p[0], p[1], p[0] + 3, p[1] + 3, 0xFFFFFFFF);
        }

        // Top toolbar.
        ui.card(tx, TOOL_Y, total, TOOL_H, 5, 0xE6080404, Palette.BORDER);
        ui.image("logo", tx + pad + 1, TOOL_Y + (TOOL_H - logo) / 2, logo, logo);
        int x = tx + pad + logo + 5;
        for (int i = 0; i < bw.length; i++) {
            if (ui.button(x, TOOL_Y + 3, bw[i], BTN_H, titles.get(i), Ui.ButtonKind.GHOST)) menu.openPage(i);
            x += bw[i] + btnGap;
        }
        if (selected == null) {
            String hint = "Drag to move   Scroll to resize   Esc to close";
            ui.text(hint, (sw - ui.width(hint)) / 2, TOOL_Y + TOOL_H + 6, Palette.TEXT_DIM);
        }

        // Floating bar for the selected module. Selection can change during this frame (click on empty space,
        // new selection), so the geometry is recomputed from the current selection instead of reusing the start-of-frame one.
        int[] fl2 = floatingFor(ui, sw);
        if (fl2 != null) drawFloating(ui, menu, fl2);
    }

    // ---- character ----

    /** The player model, standing right of centre so it stays clear of the default HUD positions at the edges. */
    private void drawCharacter(Ui ui, int sw, int sh) {
        int bh = Math.min(sh * 55 / 100, 260), bw = bh * 7 / 10;
        int cx = sw * 68 / 100, y2 = sh * 82 / 100;
        ui.player(cx - bw / 2, y2 - bh, cx + bw / 2, y2, bh * 3 / 7);
    }

    // ---- floating bar ----

    /** Geometry of the floating bar for the CURRENT selection, or null when nothing selectable is selected. */
    private int[] floatingFor(Ui ui, int sw) {
        if (selected == null || !selected.isEnabled() || !selected.hasPosition() || selected.bounds[2] <= 0) return null;
        return floatingRect(ui, sw);
    }

    private int[] floatingRect(Ui ui, int sw) {
        int w = floatingWidth(ui), h = 20;
        int[] b = selected.bounds;
        int y = b[1] - h - 4;
        if (y < TOOL_Y + TOOL_H + 4) y = b[1] + b[3] + 4;           // no room above: put it below the panel
        int x = Math.max(2, Math.min(b[0], sw - w - 2));
        return new int[]{x, y, w, h};
    }

    private int floatingWidth(Ui ui) {
        return 8 + ui.width(selected.name) + 10 + btnW(ui, "Settings") + 2 + btnW(ui, "Reset") + 2 + btnW(ui, "Disable") + 4;
    }
    private static int btnW(Ui ui, String s) { return ui.width(s) + 12; }

    private void drawFloating(Ui ui, MenuController menu, int[] r) {
        ui.card(r[0], r[1], r[2], r[3], 5, 0xF0080404, Palette.BORDER);
        int x = r[0] + 8, y = r[1] + 2;
        ui.bold(selected.name, x, r[1] + 6, Palette.TEXT);
        x += ui.width(selected.name) + 10;
        if (ui.button(x, y, btnW(ui, "Settings"), BTN_H, "Settings", Ui.ButtonKind.GHOST)) { menu.openClientPage(selected.id); return; }
        x += btnW(ui, "Settings") + 2;
        if (ui.button(x, y, btnW(ui, "Reset"), BTN_H, "Reset", Ui.ButtonKind.GHOST)) selected.resetPosition();
        x += btnW(ui, "Reset") + 2;
        if (ui.button(x, y, btnW(ui, "Disable"), BTN_H, "Disable", Ui.ButtonKind.GHOST)) { selected.setEnabled(false); selected = null; dragging = false; }
    }

    private static boolean inRect(int px, int py, int x, int y, int w, int h) { return px >= x && py >= y && px < x + w && py < y + h; }

    private static boolean inside(HudModule m, int x, int y) {
        return x >= m.bounds[0] && y >= m.bounds[1] && x < m.bounds[0] + m.bounds[2] && y < m.bounds[1] + m.bounds[3];
    }
}
