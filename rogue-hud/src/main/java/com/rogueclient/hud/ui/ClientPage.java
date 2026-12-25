package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudCategory;
import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.HudModule;
import com.rogueclient.hud.core.HudOption;

import java.util.List;

/** The default page: global style + every module grouped by category, each with toggle and expandable settings. */
public final class ClientPage implements MenuPage {
    private static final String GLOBAL = "__global__";
    private static final int PAD = 10;

    private final HudManager hud;
    private final StyleEditor styles = new StyleEditor();
    private final ScrollState scroll = new ScrollState();
    private String expanded;

    public ClientPage(HudManager hud) { this.hud = hud; }

    @Override public String title() { return "Client"; }

    public void expand(String moduleId) { expanded = moduleId; }

    @Override
    public void draw(Ui ui, MenuController menu, int x, int y, int w, int h) {
        ui.bold("Client", x + PAD, y + PAD, Palette.TEXT);
        ui.text("Configure your HUD modules.", x + PAD, y + PAD + 11, Palette.TEXT_DIM);
        if (ui.button(x + w - PAD - 64, y + PAD, 64, 18, "Layout", Ui.ButtonKind.PRIMARY)) menu.openEditor(null);

        int top = y + 38, viewH = h - 38;
        int cy = ui.scrollBegin(scroll, x, top, w, viewH) + 2;
        int cx = x + PAD, cw = w - PAD * 2 - 4;

        cy = globalCard(ui, menu, cx, cy, cw);
        for (HudCategory cat : HudCategory.values()) {
            List<HudModule> mods = hud.modules(cat);
            if (mods.isEmpty()) continue;
            ui.text(cat.label.toUpperCase(), cx, cy + 4, Palette.TEXT_DIM);
            cy += 16;
            for (HudModule m : mods) cy = moduleCard(ui, menu, cx, cy, cw, m);
        }
        ui.scrollEnd(scroll, x, top, w, viewH, cy + 8);
    }

    // ---- cards ----

    private int globalCard(Ui ui, MenuController menu, int x, int y, int w) {
        boolean open = GLOBAL.equals(expanded);
        int blockH = open ? measureGlobal(ui, menu, x, w) : 0;
        int cardH = 30 + (open ? blockH + 6 : 0);
        ui.card(x, y, w, cardH, 4, Palette.PANEL, Palette.BORDER);
        ui.bold("Global style", x + 10, y + 6, Palette.TEXT);
        ui.text(ui.fit("Defaults for every module. Modules can override any value.", w - 120), x + 10, y + 17, Palette.TEXT_DIM);
        if (ui.button(x + w - 70, y + 7, 62, 16, open ? "Close" : "Settings", Ui.ButtonKind.NORMAL)) expanded = open ? null : GLOBAL;
        if (open) {
            int ix = x + 10, iw = w - 20, iy = y + 32;
            ui.rect(x + 4, iy - 2, w - 8, blockH + 4, 3, Palette.PANEL_INNER);
            drawGlobalBlock(ui, menu, ix, iy, iw);
        }
        return y + cardH + 6;
    }

    private int moduleCard(Ui ui, MenuController menu, int x, int y, int w, HudModule m) {
        boolean open = m.id.equals(expanded);
        int blockH = open ? measureModule(ui, menu, x, w, m) : 0;
        int cardH = 30 + (open ? blockH + 6 : 0);
        ui.card(x, y, w, cardH, 4, Palette.PANEL, Palette.BORDER);

        boolean on = ui.toggle(x + 9, y + 10, m.isEnabled());
        if (on != m.isEnabled()) m.setEnabled(on);
        ui.bold(m.name, x + 40, y + 6, on ? Palette.TEXT : Palette.TEXT_DIM);
        ui.text(ui.fit(m.description, w - 40 - 78), x + 40, y + 17, Palette.TEXT_DIM);
        if (ui.button(x + w - 70, y + 7, 62, 16, open ? "Close" : "Settings", Ui.ButtonKind.NORMAL)) expanded = open ? null : m.id;

        if (open) {
            int iy = y + 32;
            ui.rect(x + 4, iy - 2, w - 8, blockH + 4, 3, Palette.PANEL_INNER);
            drawModuleBlock(ui, menu, x + 10, iy, w - 20, m);
        }
        return y + cardH + 4;
    }

    // ---- expanded blocks (drawn twice: dry to measure, then for real) ----

    private int measureGlobal(Ui ui, MenuController menu, int x, int w) {
        boolean was = ui.dry; ui.dry = true;
        int h = drawGlobalBlock(ui, menu, x, 0, w - 20);
        ui.dry = was; return h;
    }

    private int measureModule(Ui ui, MenuController menu, int x, int w, HudModule m) {
        boolean was = ui.dry; ui.dry = true;
        int h = drawModuleBlock(ui, menu, x, 0, w - 20, m);
        ui.dry = was; return h;
    }

    private int drawGlobalBlock(Ui ui, MenuController menu, int x, int y, int w) {
        int y0 = y;
        ui.text("Theme: " + hud.theme().name, x, y + 4, Palette.TEXT_DIM);
        if (ui.button(x + w - 116, y, 116, 14, "Reset global style", Ui.ButtonKind.GHOST)) hud.resetGlobalStyle();
        y += 18;
        y = styles.draw(ui, GLOBAL, x, y, w, hud.globalStyle(), null);
        return y - y0 + 4;
    }

    private int drawModuleBlock(Ui ui, MenuController menu, int x, int y, int w, HudModule m) {
        int y0 = y;
        if (m.hasPosition()) {
            y = StyleEditor.header(ui, "POSITION", x, y, w);
            y = positionRow(ui, m, "X", x, y, w, true, menu.screenW());
            y = positionRow(ui, m, "Y", x, y, w, false, menu.screenH());
        }

        if (!m.options().isEmpty()) {
            y = StyleEditor.header(ui, "OPTIONS", x, y, w);
            for (HudOption o : m.options()) y = optionRow(ui, m, o, x, y, w);
        }

        if (m.usesStyle()) y = styles.draw(ui, m.id, x, y, w, m.overrides(), hud.globalStyle());

        y += 4;
        if (m.hasPosition()) {
            int bw = (w - 6) / 2;
            if (ui.button(x, y, bw, 16, "Reset position", Ui.ButtonKind.NORMAL)) m.resetPosition();
            if (ui.button(x + bw + 6, y, bw, 16, "Reset settings", Ui.ButtonKind.NORMAL)) m.resetAll();
        } else if (ui.button(x, y, w, 16, "Reset settings", Ui.ButtonKind.NORMAL)) m.resetAll();
        y += 20;
        return y - y0;
    }

    private int positionRow(Ui ui, HudModule m, String label, int x, int y, int w, boolean isX, int max) {
        ui.text(label, x, y + 4, Palette.TEXT);
        int raw = isX ? m.getX() : m.getY();
        // Edge-anchored defaults are stored as negatives; show (and edit from) the real on-screen position.
        int cur = raw < 0 && m.isEnabled() ? m.bounds[isX ? 0 : 1] : Math.max(0, raw);
        int right = x + w;
        ui.textRight(Integer.toString(cur), right, y + 4, Palette.TEXT_DIM);
        double v = ui.slider(m.id + "#pos" + label, right - 36 - 120, y + 2, 120, cur, 0, Math.max(1, max), 1);
        int next = (int) Math.round(v);
        if (next != cur) { if (isX) m.setPosition(next, m.getY()); else m.setPosition(m.getX(), next); }
        return y + StyleEditor.ROW;
    }

    private int optionRow(Ui ui, HudModule m, HudOption o, int x, int y, int w) {
        int right = x + w;
        if (o.kind == HudOption.Kind.COLOR) {
            return styles.pickerRow(ui, m.id + "#opt" + o.id, x, y, w, right, o.label, o.getColor(), v -> o.set(v));
        }
        ui.text(ui.fit(o.label, w - 110), x, y + 4, Palette.TEXT);
        switch (o.kind) {
            case BOOL -> {
                boolean cur = o.getBool();
                boolean next = ui.toggle(right - 22, y + 2, cur);
                if (next != cur) o.set(next);
            }
            case INT -> {
                int cur = o.getInt();
                ui.textRight(Integer.toString(cur), right, y + 4, Palette.TEXT_DIM);
                double v = ui.slider(m.id + "#opt" + o.id, right - 36 - 84, y + 2, 84, cur, o.min, o.max, 1);
                if ((int) Math.round(v) != cur) o.set((int) Math.round(v));
            }
            case COLOR -> { /* handled above */ }
            case CHOICE -> {
                // Click to cycle through the choices.
                if (ui.button(right - 100, y, 100, 14, o.getChoice(), Ui.ButtonKind.NORMAL)) {
                    int i = o.choices.indexOf(o.getChoice());
                    o.set(o.choices.get((i + 1) % o.choices.size()));
                }
            }
        }
        return y + StyleEditor.ROW;
    }
}
