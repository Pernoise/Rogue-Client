package com.rogueclient.hud.ui;

import com.rogueclient.hud.core.HudManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Prepared-but-empty settings page. Future Rogue Client settings register a {@link Section} here and
 * appear automatically; until then the page shows an empty state plus the current menu key.
 */
public final class SettingsPage implements MenuPage {
    /** Implement and add via {@link #addSection} to put new settings on this page. */
    public interface Section {
        String title();
        /** Draws the section starting at y and returns the y below it. */
        int draw(Ui ui, int x, int y, int w);
    }

    private final HudManager hud;
    private final List<Section> sections = new ArrayList<>();
    private final ScrollState scroll = new ScrollState();

    public SettingsPage(HudManager hud) { this.hud = hud; }

    public void addSection(Section s) { sections.add(s); }
    @Override public String title() { return "Settings"; }

    @Override
    public void draw(Ui ui, MenuController menu, int x, int y, int w, int h) {
        final int pad = 10;
        ui.bold("Settings", x + pad, y + pad, Palette.TEXT);
        ui.text("General Rogue Client settings.", x + pad, y + pad + 11, Palette.TEXT_DIM);

        int top = y + 38, viewH = h - 38;
        int cy = ui.scrollBegin(scroll, x, top, w, viewH) + 2;
        int cx = x + pad, cw = w - pad * 2 - 4;

        ui.card(cx, cy, cw, 30, 4, Palette.PANEL, Palette.BORDER);
        ui.bold("Menu key", cx + 10, cy + 6, Palette.TEXT);
        ui.text("Press this key in-game to open this menu.", cx + 10, cy + 17, Palette.TEXT_DIM);
        ui.textRight(MenuController.keyName(hud.menuKey()), cx + cw - 10, cy + 11, Palette.TEXT_DIM);
        cy += 36;

        for (Section s : sections) {
            cy = StyleEditor.header(ui, s.title().toUpperCase(), cx, cy, cw);
            cy = s.draw(ui, cx, cy, cw) + 6;
        }
        {   // always shown: this page is the home for future settings
            ui.card(cx, cy, cw, 44, 4, Palette.PANEL_INNER, Palette.BORDER);
            ui.text("More settings are coming soon.", cx + 10, cy + 12, Palette.TEXT_DIM);
            ui.text("Themes, keybinds and general options will live here.", cx + 10, cy + 24, Palette.TEXT_DISABLED);
            cy += 50;
        }
        ui.scrollEnd(scroll, x, top, w, viewH, cy + 8);
    }
}
