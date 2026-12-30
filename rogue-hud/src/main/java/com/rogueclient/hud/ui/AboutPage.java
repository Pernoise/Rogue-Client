package com.rogueclient.hud.ui;

/** Basic client information. Versions come from the platform layer so this stays free of Minecraft classes. */
public final class AboutPage implements MenuPage {
    private final MenuInfo info;
    public AboutPage(MenuInfo info) { this.info = info; }
    @Override public String title() { return "About"; }

    @Override
    public void draw(Ui ui, MenuController menu, int x, int y, int w, int h) {
        final int pad = 10;
        ui.bold("About", x + pad, y + pad, Palette.TEXT);
        ui.text("Rogue Client", x + pad, y + pad + 11, Palette.TEXT_DIM);

        int cx = x + pad, cw = w - pad * 2, cy = y + 38;
        ui.card(cx, cy, cw, 100, 4, Palette.PANEL, Palette.BORDER);
        ui.bold("ROGUE CLIENT", cx + 12, cy + 10, Palette.TEXT);
        ui.text("A modern, lightweight Minecraft client.", cx + 12, cy + 23, Palette.TEXT_DIM);
        int ly = cy + 44;
        ly = info(ui, "HUD version", info.hudVersion(), cx + 12, ly, cw - 24);
        ly = info(ui, "Minecraft", info.minecraftVersion(), cx + 12, ly, cw - 24);
        info(ui, "Developed by", "Syndicate Software", cx + 12, ly, cw - 24);
    }

    private static int info(Ui ui, String k, String v, int x, int y, int w) {
        ui.text(k, x, y, Palette.TEXT_DIM);
        ui.textRight(v, x + w, y, Palette.TEXT);
        return y + 14;
    }
}
