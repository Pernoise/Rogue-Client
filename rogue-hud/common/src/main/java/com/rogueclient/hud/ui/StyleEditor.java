package com.rogueclient.hud.ui;

import com.rogueclient.hud.style.HudColors;
import com.rogueclient.hud.style.HudFonts;
import com.rogueclient.hud.style.StyleKey;
import com.rogueclient.hud.style.StyleValues;

import java.util.HashSet;
import java.util.Set;

/**
 * Draws editable rows for every StyleKey. The SAME code edits the global style (parent == null) and a
 * module's overrides (parent == global): changing a value on a module simply creates an override, and
 * the per-row "reset" button removes it so the module inherits the global value again.
 */
public final class StyleEditor {
    static final int ROW = 16;
    private static final int[] PRESETS = {
            0x080404, 0x0F0F0F, 0x1A1A1A, 0x888888, 0xFFFFFF, 0xFF4D4D, 0xFF9F43,
            0xFFD93D, 0x4ADE80, 0x22D3EE, 0x4D7CFF, 0xA855F7, 0xF472B6};

    private final Set<String> openPickers = new HashSet<>();

    /** Draws all style groups and returns the y below them. */
    public int draw(Ui ui, String id, int x, int y, int w, StyleValues target, StyleValues parent, boolean showFont) {
        y = header(ui, "LAYOUT", x, y, w);
        y = floatRow(ui, id, x, y, w, target, parent, StyleKey.SCALE, "Scale", 0.05, "%.2fx");

        y = header(ui, "TEXT", x, y, w);
        if (showFont) y = fontRow(ui, x, y, w, target, parent);
        y = colorRow(ui, id, x, y, w, target, parent, StyleKey.TEXT_COLOR, "Text color");
        y = floatRow(ui, id, x, y, w, target, parent, StyleKey.TEXT_SCALE, "Text size", 0.05, "%.2fx");
        y = boolRow(ui, x, y, w, target, parent, StyleKey.TEXT_SHADOW, "Text shadow");
        y = boolRow(ui, x, y, w, target, parent, StyleKey.BOLD, "Bold");
        y = boolRow(ui, x, y, w, target, parent, StyleKey.ITALIC, "Italic");

        y = header(ui, "BACKGROUND", x, y, w);
        y = boolRow(ui, x, y, w, target, parent, StyleKey.BG_ENABLED, "Background");
        y = colorRow(ui, id, x, y, w, target, parent, StyleKey.BG_COLOR, "Color");
        y = floatRow(ui, id, x, y, w, target, parent, StyleKey.BG_OPACITY, "Opacity", 0.01, "%.0f%%");

        y = header(ui, "BORDER", x, y, w);
        y = boolRow(ui, x, y, w, target, parent, StyleKey.BORDER_ENABLED, "Border");
        y = colorRow(ui, id, x, y, w, target, parent, StyleKey.BORDER_COLOR, "Color");
        y = floatRow(ui, id, x, y, w, target, parent, StyleKey.BORDER_OPACITY, "Opacity", 0.01, "%.0f%%");

        y = header(ui, "SHAPE", x, y, w);
        y = intRow(ui, id, x, y, w, target, parent, StyleKey.CORNER_RADIUS, "Corner radius");
        y = intRow(ui, id, x, y, w, target, parent, StyleKey.PADDING, "Padding");

        y = header(ui, "SHADOW", x, y, w);
        y = boolRow(ui, x, y, w, target, parent, StyleKey.SHADOW_ENABLED, "Shadow");
        y = floatRow(ui, id, x, y, w, target, parent, StyleKey.SHADOW_OPACITY, "Opacity", 0.01, "%.0f%%");
        return y;
    }

    public static int header(Ui ui, String title, int x, int y, int w) {
        ui.text(title, x, y + 5, Palette.TEXT_DIM);
        ui.fill(x + ui.width(title) + 6, y + 9, x + w, y + 10, Palette.BORDER);
        return y + 17;
    }

    // ---- value access ----

    private static Object effective(StyleKey k, StyleValues target, StyleValues parent) {
        if (target.has(k)) return target.get(k);
        if (parent != null && parent.has(k)) return parent.get(k);
        return k.def;
    }

    /** Right-aligned "reset"/"global" cell for module rows; returns the x where controls must end. */
    private static int inheritCell(Ui ui, int x, int y, int w, StyleValues target, StyleValues parent, StyleKey k) {
        if (parent == null) return x + w;
        int cw = 40, cx = x + w - cw;
        if (target.has(k)) {
            if (ui.button(cx, y + 2, cw, 11, "reset", Ui.ButtonKind.GHOST)) target.clear(k);
        } else {
            ui.text("global", cx + 4, y + 4, Palette.TEXT_DISABLED);
        }
        return cx - 6;
    }

    // ---- rows ----

    /** Font choice: click to cycle through the available fonts. */
    private int fontRow(Ui ui, int x, int y, int w, StyleValues t, StyleValues p) {
        ui.text("Font", x, y + 4, Palette.TEXT);
        int right = inheritCell(ui, x, y, w, t, p, StyleKey.FONT);
        String cur = (String) effective(StyleKey.FONT, t, p);
        String label = cur.equals(HudFonts.LAUNCHER) ? "Launcher (JetBrains Mono)" : "Minecraft";
        if (ui.button(right - 130, y, 130, 14, label, Ui.ButtonKind.NORMAL)) {
            int i = HudFonts.ALL.indexOf(cur);
            t.set(StyleKey.FONT, HudFonts.ALL.get((i + 1) % HudFonts.ALL.size()));
        }
        return y + ROW;
    }

    private int boolRow(Ui ui, int x, int y, int w, StyleValues t, StyleValues p, StyleKey k, String label) {
        ui.text(label, x, y + 4, Palette.TEXT);
        int right = inheritCell(ui, x, y, w, t, p, k);
        boolean cur = (Boolean) effective(k, t, p);
        boolean next = ui.toggle(right - 22, y + 2, cur);
        if (next != cur) t.set(k, next);
        return y + ROW;
    }

    private int floatRow(Ui ui, String id, int x, int y, int w, StyleValues t, StyleValues p, StyleKey k, String label, double step, String fmt) {
        ui.text(label, x, y + 4, Palette.TEXT);
        int right = inheritCell(ui, x, y, w, t, p, k);
        double cur = ((Float) effective(k, t, p)).doubleValue();
        boolean percent = fmt.contains("%%");
        String shown = String.format(fmt, percent ? cur * 100 : cur);
        ui.textRight(shown, right, y + 4, Palette.TEXT_DIM);
        double next = ui.slider(id + k.json, right - 36 - 84, y + 2, 84, cur, k.min, k.max, step);
        if (Math.abs(next - cur) > 1e-6) t.set(k, (float) next);
        return y + ROW;
    }

    private int intRow(Ui ui, String id, int x, int y, int w, StyleValues t, StyleValues p, StyleKey k, String label) {
        ui.text(label, x, y + 4, Palette.TEXT);
        int right = inheritCell(ui, x, y, w, t, p, k);
        int cur = (Integer) effective(k, t, p);
        ui.textRight(Integer.toString(cur), right, y + 4, Palette.TEXT_DIM);
        double next = ui.slider(id + k.json, right - 36 - 84, y + 2, 84, cur, k.min, k.max, 1);
        if ((int) Math.round(next) != cur) t.set(k, (int) Math.round(next));
        return y + ROW;
    }

    private int colorRow(Ui ui, String id, int x, int y, int w, StyleValues t, StyleValues p, StyleKey k, String label) {
        int right = inheritCellPre(ui, x, y, w, t, p, k);
        int cur = (Integer) effective(k, t, p);
        return pickerRow(ui, id + k.json, x, y, w, right, label, cur, v -> t.set(k, v));
    }

    /** Draws the inherit cell for a colour row first so the picker can use the remaining width. */
    private static int inheritCellPre(Ui ui, int x, int y, int w, StyleValues t, StyleValues p, StyleKey k) {
        return inheritCell(ui, x, y, w, t, p, k);
    }

    /**
     * Colour row: label, hex text and a swatch; clicking the swatch opens preset colours + RGB sliders.
     * Shared by style keys and colour options. {@code right} is the x where controls must end.
     */
    public int pickerRow(Ui ui, String key, int x, int y, int w, int right, String label, int cur, java.util.function.IntConsumer set) {
        ui.text(label, x, y + 4, Palette.TEXT);
        boolean open = openPickers.contains(key);

        int sx = right - 22;
        ui.rect(sx, y + 2, 22, 11, 3, 0xFF000000 | cur);
        ui.outline(sx, y + 2, 22, 11, 3, open || ui.hover(sx, y + 2, 22, 11) ? Palette.SELECT : Palette.BORDER_HOVER);
        ui.textRight(HudColors.toHex(cur), sx - 6, y + 4, Palette.TEXT_DIM);
        if (ui.hover(sx, y + 2, 22, 11) && ui.pressed) { if (open) openPickers.remove(key); else openPickers.add(key); open = !open; }
        y += ROW;
        if (!open) return y;

        int px = x + 8;
        for (int i = 0; i < PRESETS.length; i++) {
            int cx = px + i * 14;
            boolean sel = PRESETS[i] == cur;
            ui.rect(cx, y + 1, 11, 11, 2, 0xFF000000 | PRESETS[i]);
            ui.outline(cx, y + 1, 11, 11, 2, sel ? Palette.SELECT : ui.hover(cx, y + 1, 11, 11) ? Palette.BORDER_HOVER : Palette.BORDER);
            if (ui.hover(cx, y + 1, 11, 11) && ui.pressed) set.accept(PRESETS[i]);
        }
        y += 15;

        String[] names = {"R", "G", "B"};
        int[] shift = {16, 8, 0};
        int newColor = cur;
        int sw = Math.max(60, Math.min(150, w - 70));
        for (int i = 0; i < 3; i++) {
            int comp = (cur >> shift[i]) & 0xFF;
            ui.text(names[i], px, y + 2, Palette.TEXT_DIM);
            double v = ui.slider(key + "#" + i, px + 12, y, sw, comp, 0, 255, 1);
            ui.text(Integer.toString((int) Math.round(v)), px + 12 + sw + 8, y + 2, Palette.TEXT_DIM);
            newColor = (newColor & ~(0xFF << shift[i])) | (((int) Math.round(v) & 0xFF) << shift[i]);
            y += 13;
        }
        if (newColor != cur) set.accept(newColor);
        return y + 3;
    }
}
