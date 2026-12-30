package com.rogueclient.hud.style;

import java.util.EnumMap;
import java.util.Set;

/**
 * A (possibly partial) set of style values. Used both for the complete global style and for the
 * sparse per-module overrides; "has(key)" on an override set means "this module overrides the global".
 */
public final class StyleValues {
    private final EnumMap<StyleKey, Object> map = new EnumMap<>(StyleKey.class);
    private int revision;
    private Runnable listener;

    public void setListener(Runnable r) { this.listener = r; }
    /** Increments on every change; lets consumers cache derived data cheaply. */
    public int revision() { return revision; }

    public boolean has(StyleKey k) { return map.containsKey(k); }
    public Object get(StyleKey k) { return map.get(k); }
    public Set<StyleKey> keys() { return map.keySet(); }

    /** Sets a value (sanitized). Returns false and changes nothing if the value is invalid for the key. */
    public boolean set(StyleKey k, Object value) {
        Object v = k.sanitize(value);
        if (v == null) return false;
        if (v.equals(map.get(k))) return true;
        map.put(k, v);
        changed();
        return true;
    }

    public void clear(StyleKey k) {
        if (map.remove(k) != null) changed();
    }

    public void clearAll() {
        if (!map.isEmpty()) { map.clear(); changed(); }
    }

    public void copyFrom(StyleValues o) {
        map.clear();
        map.putAll(o.map);
        changed();
    }

    /** Fills every key with its default, used for the global style. */
    public void fillDefaults() {
        for (StyleKey k : StyleKey.values()) map.put(k, k.def);
        changed();
    }

    private void changed() {
        revision++;
        if (listener != null) listener.run();
    }
}
