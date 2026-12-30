package com.rogueclient.hud.core;

import java.util.List;

/** A module-specific setting (as opposed to the shared style). Typed, validated, persisted by id. */
public final class HudOption {
    public enum Kind { BOOL, INT, CHOICE, COLOR }

    public final String id, label;
    public final Kind kind;
    public final int min, max;
    public final List<String> choices;
    public final Object def;
    private Object value;
    private Runnable listener;

    private HudOption(String id, String label, Kind kind, Object def, int min, int max, List<String> choices) {
        this.id = id; this.label = label; this.kind = kind; this.def = def; this.value = def;
        this.min = min; this.max = max; this.choices = choices;
    }

    public static HudOption bool(String id, String label, boolean def) {
        return new HudOption(id, label, Kind.BOOL, def, 0, 0, List.of());
    }
    public static HudOption intRange(String id, String label, int def, int min, int max) {
        return new HudOption(id, label, Kind.INT, def, min, max, List.of());
    }
    public static HudOption color(String id, String label, int rgb) {
        return new HudOption(id, label, Kind.COLOR, rgb & 0xFFFFFF, 0, 0, List.of());
    }
    public static HudOption choice(String id, String label, String def, String... choices) {
        return new HudOption(id, label, Kind.CHOICE, def, 0, 0, List.of(choices));
    }

    void setListener(Runnable r) { this.listener = r; }

    public Object get() { return value; }
    public boolean getBool() { return (Boolean) value; }
    public int getInt() { return (Integer) value; }
    public String getChoice() { return (String) value; }
    public int getColor() { return (Integer) value; }

    /** Returns false (and keeps the old value) if the value is invalid for this option. */
    public boolean set(Object v) {
        Object s = sanitize(v);
        if (s == null) return false;
        if (!s.equals(value)) {
            value = s;
            if (listener != null) listener.run();
        }
        return true;
    }

    public void reset() { set(def); }

    private Object sanitize(Object v) {
        switch (kind) {
            case BOOL:   return v instanceof Boolean ? v : null;
            case INT:    return v instanceof Number n ? (Object) Math.max(min, Math.min(max, (int) Math.round(n.doubleValue()))) : null;
            case CHOICE: return v instanceof String s && choices.contains(s) ? s : null;
            case COLOR: {
                if (v instanceof Number n) return n.intValue() & 0xFFFFFF;
                if (v instanceof String s) return com.rogueclient.hud.style.HudColors.parse(s);
                return null;
            }
        }
        return null;
    }
}
