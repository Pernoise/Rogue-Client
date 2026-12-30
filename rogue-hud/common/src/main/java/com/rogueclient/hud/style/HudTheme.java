package com.rogueclient.hud.style;

import java.util.List;

/**
 * A theme is a named set of global style values. Only the default theme exists today; the registry
 * and the id stored in the config are in place so more can be added without touching anything else.
 */
public final class HudTheme {
    /** Launcher palette: ebony-black #080404 panels, #1a1a1a borders, white text. */
    public static final HudTheme ROGUE_DARK = new HudTheme("rogue-dark", "Rogue Dark", new StyleValues());

    private static final List<HudTheme> ALL = java.util.Collections.singletonList(ROGUE_DARK);

    public final String id, name;
    private final StyleValues overrides; // applied on top of StyleKey defaults

    public HudTheme(String id, String name, StyleValues overrides) {
        this.id = id; this.name = name; this.overrides = overrides;
    }

    public static List<HudTheme> all() { return ALL; }

    public static HudTheme byId(String id) {
        for (HudTheme t : ALL) if (t.id.equals(id)) return t;
        return ROGUE_DARK;
    }

    /** Writes this theme's complete global style into {@code target}. */
    public void applyTo(StyleValues target) {
        target.fillDefaults();
        for (StyleKey k : overrides.keys()) target.set(k, overrides.get(k));
    }
}
