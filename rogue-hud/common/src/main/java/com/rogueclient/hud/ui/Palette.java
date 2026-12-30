package com.rogueclient.hud.ui;

/** Menu colours: the Rogue launcher palette (ebony black, near-black panels, subtle borders, white text). */
public final class Palette {
    private Palette() {}
    public static final int DIM          = 0x70000000;
    public static final int BACKGROUND   = 0xFF080404; // launcher main background
    public static final int PANEL        = 0xFF0F0F0F; // launcher left panel / buttons
    public static final int PANEL_INNER  = 0xFF0B0808;
    public static final int HOVER        = 0xFF161616;
    public static final int PRESSED      = 0xFF1F1F1F;
    public static final int BORDER       = 0xFF1A1A1A;
    public static final int BORDER_HOVER = 0xFF2E2E2E;
    public static final int TEXT         = 0xFFFFFFFF;
    public static final int TEXT_DIM     = 0xFF888888; // launcher secondary text
    public static final int TEXT_DISABLED= 0xFF666666;
    public static final int ON           = 0xFFE6E6E6;
    public static final int OFF          = 0xFF1F1F1F;
    public static final int KNOB_OFF     = 0xFF6E6E6E;
    public static final int SELECT       = 0xFFFFFFFF;
}
