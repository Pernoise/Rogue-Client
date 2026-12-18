package com.rogueclient.hud.core;

import com.rogueclient.hud.style.HudStyle;
import com.rogueclient.hud.style.StyleKey;
import com.rogueclient.hud.style.StyleValues;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * One HUD element. A module only decides WHAT it shows (measure + draw its content); the shared
 * panel renderer draws the background/border/shadow from the style system, and the manager handles
 * position, scale, enable state and persistence. Adding a module = one small subclass + one register() call.
 */
public abstract class HudModule {
    public final String id, name, description;
    public final HudCategory category;

    private boolean enabled;
    private final boolean defaultEnabled;
    private int x, y;
    private final int defaultX, defaultY;

    /** Sparse per-module overrides; anything not set here is inherited from the global style. */
    private final StyleValues overrides = new StyleValues();
    private final List<HudOption> options = new ArrayList<>();

    private Runnable changeListener = () -> {};
    private HudStyle cachedStyle;
    private int cachedGlobalRev = -1, cachedOverrideRev = -1;

    /** Last on-screen bounds in screen pixels (x, y, w, h), kept for hit-testing by the future editor. */
    public final int[] bounds = new int[4];

    protected HudModule(String id, String name, String description, HudCategory category,
                        boolean defaultEnabled, int defaultX, int defaultY) {
        this.id = id; this.name = name; this.description = description; this.category = category;
        this.enabled = this.defaultEnabled = defaultEnabled;
        this.x = this.defaultX = defaultX;
        this.y = this.defaultY = defaultY;
        overrides.setListener(() -> changeListener.run());
    }

    // ---- content: the only things a concrete module has to implement ----

    /** Content size in unscaled pixels, excluding padding. {w, h}. */
    protected abstract int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx);
    /** Draws content with its top-left at (x, y) in the already-scaled panel space. */
    protected abstract void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y);

    /** False for modules that are not placed on screen (e.g. the crosshair): no position, no panel. */
    public boolean hasPosition() { return true; }
    /** True: the manager draws the shared background/border/shadow panel around the content. */
    public boolean usesPanel() { return true; }
    /** False: the style editor is hidden for this module (nothing in the shared style applies). */
    public boolean usesStyle() { return true; }

    /** Called when the module is turned on / off. */
    protected void onEnable() {}
    protected void onDisable() {}

    // ---- state ----

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean e) {
        if (e == enabled) return;
        enabled = e;
        if (e) onEnable(); else onDisable();
        changeListener.run();
    }

    public int getX() { return x; }
    public int getY() { return y; }
    public void setPosition(int x, int y) {
        if (x == this.x && y == this.y) return;
        this.x = x; this.y = y; changeListener.run();
    }
    public void resetPosition() { setPosition(defaultX, defaultY); }

    public StyleValues overrides() { return overrides; }
    public List<HudOption> options() { return Collections.unmodifiableList(options); }

    public HudOption option(String optionId) {
        for (HudOption o : options) if (o.id.equals(optionId)) return o;
        return null;
    }

    protected final HudOption addOption(HudOption o) {
        o.setListener(() -> changeListener.run());
        options.add(o);
        return o;
    }

    /** Module scale is simply the SCALE style key: inherited from global unless this module overrides it. */
    public void setScale(float s) { overrides.set(StyleKey.SCALE, s); }

    /** Restores enabled state, position, options and style overrides to their defaults. */
    public void resetAll() {
        setEnabled(defaultEnabled);
        resetPosition();
        overrides.clearAll();
        for (HudOption o : options) o.reset();
    }

    void setChangeListener(Runnable r) { this.changeListener = r; }

    /** Resolved style, rebuilt only when the global or override set actually changed. */
    public HudStyle style(StyleValues global) {
        if (cachedStyle == null || cachedGlobalRev != global.revision() || cachedOverrideRev != overrides.revision()) {
            cachedStyle = HudStyle.resolve(global, overrides);
            cachedGlobalRev = global.revision();
            cachedOverrideRev = overrides.revision();
        }
        return cachedStyle;
    }

    /** Per-frame hook for cheap state refresh; most modules do not need it. */
    public void tick(HudContext ctx) {}

    /** Measure helper used by the panel renderer. */
    final int[] measure(HudCanvas c, HudStyle s, HudContext ctx) { return measureContent(c, s, ctx); }
    final void draw(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) { drawContent(c, s, ctx, x, y); }
}
