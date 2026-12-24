package com.rogueclient.hud.style;

/**
 * Every customizable visual property of a HUD element. Global settings, per-module overrides and
 * themes all speak this one vocabulary, so a new property added here is instantly available to every
 * module, to config persistence, and to the settings UI.
 *
 * Defaults here ARE the default "Rogue Dark" theme (launcher palette: #080404 / #1a1a1a / white).
 */
public enum StyleKey {
    SCALE         ("scale",         Kind.FLOAT, 1.0f,     0.5f, 3.0f),
    TEXT_COLOR    ("textColor",     Kind.COLOR, 0xFFFFFF),
    TEXT_SCALE    ("textScale",     Kind.FLOAT, 1.0f,     0.5f, 2.0f),
    TEXT_SHADOW   ("textShadow",    Kind.BOOL,  true),
    BOLD          ("bold",          Kind.BOOL,  false),
    ITALIC        ("italic",        Kind.BOOL,  false),
    FONT          ("font",          Kind.TEXT,  "default"),
    BG_ENABLED    ("bgEnabled",     Kind.BOOL,  true),
    BG_COLOR      ("bgColor",       Kind.COLOR, 0x080404),
    BG_OPACITY    ("bgOpacity",     Kind.FLOAT, 0.78f,    0f, 1f),
    BORDER_ENABLED("borderEnabled", Kind.BOOL,  true),
    BORDER_COLOR  ("borderColor",   Kind.COLOR, 0x1A1A1A),
    BORDER_OPACITY("borderOpacity", Kind.FLOAT, 1.0f,     0f, 1f),
    CORNER_RADIUS ("cornerRadius",  Kind.INT,   3,        0, 12),
    PADDING       ("padding",       Kind.INT,   4,        0, 16),
    SHADOW_ENABLED("shadowEnabled", Kind.BOOL,  true),
    SHADOW_OPACITY("shadowOpacity", Kind.FLOAT, 0.35f,    0f, 1f);

    public enum Kind { BOOL, INT, FLOAT, COLOR, TEXT }

    public final String json;
    public final Kind kind;
    public final Object def;
    public final float min, max;

    StyleKey(String json, Kind kind, Object def) { this(json, kind, def, 0, 0); }

    StyleKey(String json, Kind kind, Object def, float min, float max) {
        this.json = json; this.kind = kind; this.def = def; this.min = min; this.max = max;
    }

    /** Normalizes an arbitrary value (from JSON or a UI) to this key's type/range, or null if unusable. */
    public Object sanitize(Object v) {
        if (v == null) return null;
        switch (kind) {
            case BOOL:
                return v instanceof Boolean ? v : null;
            case INT: {
                if (!(v instanceof Number)) return null;
                double d = ((Number) v).doubleValue();
                if (Double.isNaN(d) || Double.isInfinite(d)) return null;
                return (int) Math.max(min, Math.min(max, Math.round(d)));
            }
            case FLOAT: {
                if (!(v instanceof Number)) return null;
                float f = ((Number) v).floatValue();
                if (Float.isNaN(f) || Float.isInfinite(f)) return null;
                return Math.max(min, Math.min(max, f));
            }
            case COLOR: {
                if (v instanceof Number) return ((Number) v).intValue() & 0xFFFFFF;
                if (v instanceof String) return HudColors.parse((String) v);
                return null;
            }
            case TEXT:
                return v instanceof String && !((String) v).trim().isEmpty() && ((String) v).length() <= 64 ? v : null;
        }
        return null;
    }

    public static StyleKey fromJson(String name) {
        for (StyleKey k : values()) if (k.json.equals(name)) return k;
        return null;
    }
}
