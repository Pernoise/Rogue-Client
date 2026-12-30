package com.rogueclient.hud.ui;

import java.util.function.Consumer;

/** Website and Discord links, taken from the existing launcher constants (not invented). */
public final class LinksPage implements MenuPage {
    public static final String WEBSITE = "https://rogue.pernoise.workers.dev/";
    public static final String DISCORD = "https://discord.com/invite/urHfdFdsbh";

    private final Consumer<String> opener;
    public LinksPage(Consumer<String> opener) { this.opener = opener; }
    @Override public String title() { return "Links"; }

    @Override
    public void draw(Ui ui, MenuController menu, int x, int y, int w, int h) {
        final int pad = 10;
        ui.bold("Links", x + pad, y + pad, Palette.TEXT);
        ui.text("Opens in your browser.", x + pad, y + pad + 11, Palette.TEXT_DIM);
        int cy = y + 38;
        cy = link(ui, "Rogue Client Website", WEBSITE, x + pad, cy, w - pad * 2);
        link(ui, "Rogue Client Discord", DISCORD, x + pad, cy, w - pad * 2);
    }

    private int link(Ui ui, String label, String url, int x, int y, int w) {
        boolean hov = ui.hover(x, y, w, 34);
        ui.card(x, y, w, 34, 4, hov ? Palette.HOVER : Palette.PANEL, hov ? Palette.BORDER_HOVER : Palette.BORDER);
        ui.bold(label, x + 12, y + 7, Palette.TEXT);
        ui.text(ui.fit(url, w - 60), x + 12, y + 19, Palette.TEXT_DIM);
        ui.textRight("Open", x + w - 12, y + 13, hov ? Palette.TEXT : Palette.TEXT_DIM);
        if (hov && ui.pressed) opener.accept(url);
        return y + 40;
    }
}
