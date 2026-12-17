package com.rogueclient.hud.style;

/**
 * A fully-resolved, immutable style for one module: every key is either the module's override or
 * the inherited global value. Built once per style change and cached by the module, not per frame.
 */
public final class HudStyle {
    public final float scale, textScale, bgOpacity, borderOpacity, shadowOpacity;
    public final int textColor, bgColor, borderColor, cornerRadius, padding;
    public final boolean textShadow, bold, italic, bgEnabled, borderEnabled, shadowEnabled;
    public final String font;

    private HudStyle(StyleValues g, StyleValues o) {
        scale         = (Float)   pick(StyleKey.SCALE, g, o);
        textScale     = (Float)   pick(StyleKey.TEXT_SCALE, g, o);
        bgOpacity     = (Float)   pick(StyleKey.BG_OPACITY, g, o);
        borderOpacity = (Float)   pick(StyleKey.BORDER_OPACITY, g, o);
        shadowOpacity = (Float)   pick(StyleKey.SHADOW_OPACITY, g, o);
        textColor     = (Integer) pick(StyleKey.TEXT_COLOR, g, o);
        bgColor       = (Integer) pick(StyleKey.BG_COLOR, g, o);
        borderColor   = (Integer) pick(StyleKey.BORDER_COLOR, g, o);
        cornerRadius  = (Integer) pick(StyleKey.CORNER_RADIUS, g, o);
        padding       = (Integer) pick(StyleKey.PADDING, g, o);
        textShadow    = (Boolean) pick(StyleKey.TEXT_SHADOW, g, o);
        bold          = (Boolean) pick(StyleKey.BOLD, g, o);
        italic        = (Boolean) pick(StyleKey.ITALIC, g, o);
        bgEnabled     = (Boolean) pick(StyleKey.BG_ENABLED, g, o);
        borderEnabled = (Boolean) pick(StyleKey.BORDER_ENABLED, g, o);
        shadowEnabled = (Boolean) pick(StyleKey.SHADOW_ENABLED, g, o);
        font          = (String)  pick(StyleKey.FONT, g, o);
    }

    /** Override wins, then global, then the built-in default. This is the whole inheritance system. */
    private static Object pick(StyleKey k, StyleValues global, StyleValues override) {
        if (override != null && override.has(k)) return override.get(k);
        if (global != null && global.has(k)) return global.get(k);
        return k.def;
    }

    public static HudStyle resolve(StyleValues global, StyleValues override) {
        return new HudStyle(global, override);
    }

    public int bgArgb()     { return HudColors.argb(bgColor, bgOpacity); }
    public int borderArgb() { return HudColors.argb(borderColor, borderOpacity); }
    public int shadowArgb() { return HudColors.argb(0x000000, shadowOpacity); }
    public int textArgb()   { return 0xFF000000 | textColor; }
}
