package com.rogueclient.hud.ui;

/** One page of the menu, drawn into the content area to the right of the sidebar. */
public interface MenuPage {
    String title();
    void draw(Ui ui, MenuController menu, int x, int y, int w, int h);
}
