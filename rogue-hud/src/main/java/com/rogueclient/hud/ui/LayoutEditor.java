package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.HudModule;
import com.rogueclient.hud.style.StyleKey;

import java.util.List;

/**
 * Visual HUD editor. The real HUD keeps rendering underneath (so what you see IS what you get);
 * this overlay adds selection outlines, drag-to-move with snapping, mouse-wheel scaling, and a bottom
 * bar with a chip per module (click to select, click the dot to enable/disable).
 */
public final class LayoutEditor {
    private static final int SNAP = 5, BAR_PAD = 6, CHIP_H = 14;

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
        int barH = barHeight(ui, mods, sw);
        int barTop = sh - barH;

        // --- hover/selection/drag on the real panels (above the bar's area only) ---
        boolean overBar = ui.my >= barTop;
        HudModule hovered = null;
        if (!overBar && !dragging) {
            for (int i = mods.size() - 1; i >= 0; i--) {
                HudModule m = mods.get(i);
                if (m.isEnabled() && inside(m, ui.mx, ui.my)) { hovered = m; break; }
            }
        }
        if (ui.pressed && !overBar && hovered != null) {
            selected = hovered;
            dragging = true;
            dragOffX = ui.mx - hovered.bounds[0];
            dragOffY = ui.my - hovered.bounds[1];
        } else if (ui.pressed && !overBar && hovered == null) {
            selected = null;
        }
        if (!ui.down) { dragging = false; guideX = guideY = -1; }

        if (dragging && selected != null && selected.isEnabled()) {
            int w = selected.bounds[2], h = selected.bounds[3];
            int nx = ui.mx - dragOffX, ny = ui.my - dragOffY;
            guideX = guideY = -1;
            // Snap panel edges / centre to the screen edges and centre lines.
            int[] xs = {0, (sw - w) / 2, sw - w};
            int[] ys = {0, (sh - h) / 2, sh - h};
            for (int c : xs) if (Math.abs(nx - c) <= SNAP) { nx = c; guideX = c == 0 ? 0 : c + w; if (c == (sw - w) / 2) guideX = sw / 2; }
            for (int c : ys) if (Math.abs(ny - c) <= SNAP) { ny = c; guideY = c == 0 ? 0 : c + h; if (c == (sh - h) / 2) guideY = sh / 2; }
            nx = Math.max(0, Math.min(sw - w, nx));
            ny = Math.max(0, Math.min(sh - h, ny));
            selected.setPosition(nx, ny);
        }

        // Mouse wheel over a panel scales it.
        if (wheel != 0 && !overBar) {
            HudModule target = hovered != null ? hovered : (selected != null && inside(selected, ui.mx, ui.my) ? selected : null);
            if (target != null && target.isEnabled()) {
                float cur = (Float) (target.overrides().has(StyleKey.SCALE) ? target.overrides().get(StyleKey.SCALE)
                        : hud.globalStyle().get(StyleKey.SCALE));
                target.setScale(Math.round((cur + (float) wheel * 0.05f) * 100f) / 100f);
                selected = target;
            }
        }

        // --- overlay drawing ---
        if (guideX >= 0) ui.fill(guideX, 0, guideX + 1, barTop, 0x88FFFFFF);
        if (guideY >= 0) ui.fill(0, guideY, sw, guideY + 1, 0x88FFFFFF);
        for (HudModule m : mods) {
            if (!m.isEnabled()) continue;
            boolean sel = m == selected, hov = m == hovered;
            int[] b = m.bounds;
            int col = sel ? 0xFFFFFFFF : hov ? 0xAAFFFFFF : 0x44FFFFFF;
            ui.outline(b[0] - 1, b[1] - 1, b[2] + 2, b[3] + 2, 2, col);
            if (sel) for (int[] p : new int[][]{{b[0] - 2, b[1] - 2}, {b[0] + b[2] - 1, b[1] - 2}, {b[0] - 2, b[1] + b[3] - 1}, {b[0] + b[2] - 1, b[1] + b[3] - 1}})
                ui.fill(p[0], p[1], p[0] + 3, p[1] + 3, 0xFFFFFFFF);
        }

        drawBar(ui, menu, mods, sw, barTop, barH);
    }

    private static boolean inside(HudModule m, int x, int y) {
        return x >= m.bounds[0] && y >= m.bounds[1] && x < m.bounds[0] + m.bounds[2] && y < m.bounds[1] + m.bounds[3];
    }

    // ---- bottom bar ----

    private int chipW(Ui ui, HudModule m) { return ui.width(m.name) + 24; }

    private int barHeight(Ui ui, List<HudModule> mods, int sw) {
        int rows = 1, x = BAR_PAD;
        for (HudModule m : mods) {
            int w = chipW(ui, m) + 3;
            if (x + w > sw - BAR_PAD) { rows++; x = BAR_PAD; }
            x += w;
        }
        return 24 + rows * (CHIP_H + 3) + BAR_PAD;
    }

    private void drawBar(Ui ui, MenuController menu, List<HudModule> mods, int sw, int top, int barH) {
        ui.fill(0, top, sw, top + barH, 0xF0080404);
        ui.fill(0, top, sw, top + 1, Palette.BORDER);

        // Top row: Done + info + actions for the selected module.
        int y = top + 5;
        if (ui.button(BAR_PAD, y, 46, 14, "Done", Ui.ButtonKind.PRIMARY)) menu.closeEditor();
        int x = BAR_PAD + 54;
        if (selected == null) {
            ui.text("Drag a panel to move it. Scroll over it to resize. Click a chip to select.", x, y + 3, Palette.TEXT_DIM);
        } else {
            String info = selected.name + "   X " + selected.getX() + "  Y " + selected.getY();
            ui.bold(info, x, y + 3, Palette.TEXT);
            int rx = sw - BAR_PAD;
            rx -= 62; if (ui.button(rx, y, 62, 14, "Settings", Ui.ButtonKind.NORMAL)) menu.openClientPage(selected.id);
            rx -= 100; if (ui.button(rx, y, 96, 14, "Reset position", Ui.ButtonKind.NORMAL)) selected.resetPosition();
            rx -= 100; if (ui.button(rx, y, 96, 14, "Reset settings", Ui.ButtonKind.NORMAL)) selected.resetAll();
        }

        // Chips.
        int cx = BAR_PAD, cy = top + 24;
        for (HudModule m : mods) {
            int cw = chipW(ui, m);
            if (cx + cw > sw - BAR_PAD) { cx = BAR_PAD; cy += CHIP_H + 3; }
            boolean sel = m == selected;
            boolean hovChip = ui.hover(cx, cy, cw, CHIP_H);
            ui.rect(cx, cy, cw, CHIP_H, 3, sel ? Palette.PRESSED : hovChip ? Palette.HOVER : Palette.PANEL);
            ui.outline(cx, cy, cw, CHIP_H, 3, sel ? Palette.SELECT : Palette.BORDER);
            // Status dot toggles enabled; clicking elsewhere on the chip selects.
            boolean dotHov = ui.hover(cx, cy, 14, CHIP_H);
            ui.rect(cx + 5, cy + 4, 6, 6, 3, m.isEnabled() ? Palette.ON : (dotHov ? Palette.KNOB_OFF : Palette.OFF));
            ui.text(m.name, cx + 17, cy + 3, m.isEnabled() ? Palette.TEXT : Palette.TEXT_DISABLED);
            if (dotHov && ui.pressed) m.setEnabled(!m.isEnabled());
            else if (hovChip && ui.pressed) { selected = m; dragging = false; }
            cx += cw + 3;
        }
    }
}
