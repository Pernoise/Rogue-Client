package com.rogueclient.hud.core;

import com.rogueclient.hud.render.HudPanel;
import com.rogueclient.hud.style.HudStyle;
import com.rogueclient.hud.style.HudTheme;
import com.rogueclient.hud.style.StyleValues;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Registry, lifecycle and renderer for all HUD modules. Owns the global style and theme.
 * Persistence is delegated to {@code HudConfig}; this class only tracks "something changed".
 */
public final class HudManager {
    private static final HudManager INSTANCE = new HudManager();
    public static HudManager get() { return INSTANCE; }

    private final Map<String, HudModule> modules = new LinkedHashMap<>();
    private final StyleValues global = new StyleValues();
    private final ClickTracker clicks = new ClickTracker();
    private HudTheme theme = HudTheme.ROGUE_DARK;

    /** GLFW key code that opens the HUD menu. Default: Right Shift (344). */
    private int menuKey = 344;

    private boolean dirty;
    private long dirtySinceMs;

    public HudManager() {
        theme.applyTo(global);
        global.setListener(this::markDirty);
        dirty = false;
    }

    // ---- registration / lifecycle ----

    public void register(HudModule m) {
        if (modules.containsKey(m.id)) throw new IllegalArgumentException("Duplicate HUD module id: " + m.id);
        m.setChangeListener(this::markDirty);
        modules.put(m.id, m);
    }

    public HudModule module(String id) { return modules.get(id); }
    public List<HudModule> modules() { return Collections.unmodifiableList(new ArrayList<>(modules.values())); }

    public List<HudModule> modules(HudCategory cat) {
        List<HudModule> out = new ArrayList<>();
        for (HudModule m : modules.values()) if (m.category == cat) out.add(m);
        return out;
    }

    // ---- style / theme ----

    public StyleValues globalStyle() { return global; }
    public HudTheme theme() { return theme; }

    public void setTheme(HudTheme t) {
        this.theme = t;
        t.applyTo(global);
    }

    /** Restores the global style to the current theme's defaults. */
    public void resetGlobalStyle() { theme.applyTo(global); }

    /** Used by config loading: selects the theme without overwriting values that are about to be loaded. */
    public void selectThemeWithoutApplying(HudTheme t) { this.theme = t; }

    public int menuKey() { return menuKey; }
    public void setMenuKey(int code) { if (code > 0 && code != menuKey) { menuKey = code; markDirty(); } }

    public ClickTracker clicks() { return clicks; }

    // ---- dirty tracking (drives debounced autosave) ----

    public void markDirty() {
        if (!dirty) dirtySinceMs = System.currentTimeMillis();
        dirty = true;
    }
    public boolean isDirty() { return dirty; }
    public void clearDirty() { dirty = false; }
    /** True when there are unsaved changes that have been stable for at least {@code quietMs}. */
    public boolean saveDue(long nowMs, long quietMs) { return dirty && nowMs - dirtySinceMs >= quietMs; }

    // ---- per-tick / per-frame ----

    public void tick(HudContext ctx) {
        for (HudModule m : modules.values()) if (m.isEnabled()) m.tick(ctx);
    }

    public void render(HudCanvas canvas, HudContext ctx, int screenW, int screenH) {
        for (HudModule m : modules.values()) {
            if (!m.isEnabled()) continue;
            HudStyle s = m.style(global);
            int[] content = m.measure(canvas, s, ctx);
            int pw = content[0] + s.padding * 2;
            int ph = content[1] + s.padding * 2;

            // Keep the panel fully on screen (also protects against saved positions from a larger window).
            int sw = Math.round(pw * s.scale), sh = Math.round(ph * s.scale);
            int px = Math.max(0, Math.min(m.getX(), Math.max(0, screenW - sw)));
            int py = Math.max(0, Math.min(m.getY(), Math.max(0, screenH - sh)));
            m.bounds[0] = px; m.bounds[1] = py; m.bounds[2] = sw; m.bounds[3] = sh;

            canvas.push();
            canvas.translate(px, py);
            canvas.scale(s.scale);
            HudPanel.draw(canvas, pw, ph, s);
            m.draw(canvas, s, ctx, s.padding, s.padding);
            canvas.pop();
        }
    }
}
