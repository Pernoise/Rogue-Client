package com.rogueclient.hud.style;

import java.util.List;

/** Font names usable in the {@link StyleKey#FONT} style value. "launcher" is JetBrains Mono, as used by the Rogue launcher. */
public final class HudFonts {
    private HudFonts() {}
    public static final String DEFAULT = "default";   // Minecraft's own font
    public static final String LAUNCHER = "launcher"; // JetBrains Mono (assets/rogueclient_hud/font/launcher*.json)
    /** Display font for the big "Rogue Client" title (not selectable for modules). */
    public static final String TITLE = "title";
    public static final List<String> ALL = java.util.Collections.unmodifiableList(java.util.Arrays.asList(DEFAULT, LAUNCHER));
}
