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
    private final CombatTracker combat = new CombatTracker();
    private final InputState input = new InputState();
    private HudTheme theme = HudTheme.ROGUE_DARK;

    /** GLFW key code that opens the HUD menu. Default: Right Shift (344). */
    private int menuKey = 344;

    private PlatformFeatures features = PlatformFeatures.modern();
    private java.util.function.IntFunction<String> keyNamer = com.rogueclient.hud.ui.MenuController::keyName;
    private boolean preview;
    private boolean showCharacter = true;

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

    /** Show the player character in layout mode (like Lunar's menu). */
    public boolean showCharacter() { return showCharacter; }
    public void setShowCharacter(boolean v) { if (v != showCharacter) { showCharacter = v; markDirty(); } }

    public PlatformFeatures features() { return features; }
    public void setFeatures(PlatformFeatures f) { this.features = f; }

    /**
     * Platform key setup: key codes differ between platforms (GLFW on modern Minecraft, LWJGL 2 on 1.8.9).
     * Call before loading the config so the default applies when no key has been saved.
     */
    public void configureKeys(int defaultMenuKey, java.util.function.IntFunction<String> namer) {
        this.menuKey = defaultMenuKey; this.keyNamer = namer;
    }
    public String keyName(int code) { return keyNamer.apply(code); }

    public ClickTracker clicks() { return clicks; }
    public CombatTracker combat() { return combat; }
    public InputState input() { return input; }

    /** While true (menu/editor open) modules show sample content so they can always be seen and positioned. */
    public boolean isPreview() { return preview; }
    public void setPreview(boolean p) { this.preview = p; }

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
            if (!m.isEnabled() || !m.hasPosition()) continue;
            HudStyle s = m.style(global);
            canvas.font(s.font);
            int[] content = m.measure(canvas, s, ctx);
            if (content[0] <= 0 || content[1] <= 0) { m.bounds[0] = m.bounds[1] = m.bounds[2] = m.bounds[3] = 0; continue; } // nothing to show
            int pad = m.usesPanel() ? s.padding : 0;
            int pw = content[0] + pad * 2;
            int ph = content[1] + pad * 2;

            int sw = Math.round(pw * s.scale), sh = Math.round(ph * s.scale);
            // Negative coordinates anchor to the right/bottom edge (default layouts); positive are absolute.
            int rx = m.getX() < 0 ? screenW - sw + m.getX() : m.getX();
            int ry = m.getY() < 0 ? screenH - sh + m.getY() : m.getY();
            // Keep the panel fully on screen (also protects against saved positions from a larger window).
            int px = Math.max(0, Math.min(rx, Math.max(0, screenW - sw)));
            int py = Math.max(0, Math.min(ry, Math.max(0, screenH - sh)));
            m.bounds[0] = px; m.bounds[1] = py; m.bounds[2] = sw; m.bounds[3] = sh;

            canvas.push();
            canvas.translate(px, py);
            canvas.scale(s.scale);
            if (m.usesPanel()) HudPanel.draw(canvas, pw, ph, s);
            m.draw(canvas, s, ctx, pad, pad);
            canvas.pop();
        }
        canvas.font(com.rogueclient.hud.style.HudFonts.DEFAULT);
    }
}
