import com.rogueclient.hud.core.*;
import com.rogueclient.hud.modules.*;
import com.rogueclient.hud.render.HudPanel;
import com.rogueclient.hud.style.*;
import java.util.*;

/** Offline check of the pure-Java core (no Minecraft/Gson needed). Run: see tools/README in the summary. */
public class CoreSmokeTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }

    /** Records pixels so the panel renderer can be inspected as ASCII and checked for overdraw. */
    static class GridCanvas implements HudCanvas {
        final int W, H; final int[][] g; int fills = 0; boolean overdraw = false;
        final Deque<float[]> st = new ArrayDeque<>(); float tx = 0, ty = 0, sc = 1;
        GridCanvas(int w, int h) { W = w; H = h; g = new int[h][w]; }
        public void fillRect(int x1, int y1, int x2, int y2, int argb) {
            fills++;
            for (int y = y1; y < y2; y++) for (int x = x1; x < x2; x++) {
                if (y < 0 || x < 0 || y >= H || x >= W) continue;
                if (g[y][x] != 0 && (argb >>> 24) != 0) { if (g[y][x] != SHADOW) overdraw = true; }
                g[y][x] = argb;
            }
        }
        static int SHADOW = 0x59000000;
        public int textWidth(String s, boolean b, boolean i) { return s.length() * 6; }
        public int lineHeight() { return 9; }
        public void drawText(String s, int x, int y, int c, boolean sh, boolean b, boolean i) {}
        public void push() { st.push(new float[]{tx, ty, sc}); }
        public void translate(float x, float y) { tx += x * sc; ty += y * sc; }
        public void scale(float s) { sc *= s; }
        public void pop() { float[] a = st.pop(); tx = a[0]; ty = a[1]; sc = a[2]; }
        void dump() { for (int[] row : g) { StringBuilder sb = new StringBuilder(); for (int v : row) sb.append(v == 0 ? '.' : (v == SHADOW ? 's' : ((v & 0xFFFFFF) == 0x1A1A1A ? '#' : 'o'))); System.out.println("    " + sb); } }
    }

    public static void main(String[] a) {
        // ---- style inheritance ----
        StyleValues global = new StyleValues(); HudTheme.ROGUE_DARK.applyTo(global);
        StyleValues ov = new StyleValues();
        HudStyle s0 = HudStyle.resolve(global, ov);
        check(s0.bgColor == 0x080404 && s0.borderColor == 0x1A1A1A && s0.textColor == 0xFFFFFF, "default theme = launcher palette");
        global.set(StyleKey.BG_COLOR, "#102030");
        check(HudStyle.resolve(global, ov).bgColor == 0x102030, "module inherits global change");
        ov.set(StyleKey.BG_COLOR, "#0000FF");
        check(HudStyle.resolve(global, ov).bgColor == 0x0000FF, "module override beats global");
        ov.clear(StyleKey.BG_COLOR);
        check(HudStyle.resolve(global, ov).bgColor == 0x102030, "clearing override re-inherits global");
        check(!global.set(StyleKey.BG_OPACITY, "banana") && !global.set(StyleKey.CORNER_RADIUS, null), "invalid values rejected");
        global.set(StyleKey.CORNER_RADIUS, 999); check((Integer) global.get(StyleKey.CORNER_RADIUS) == 12, "out-of-range values clamped");
        global.set(StyleKey.BG_OPACITY, Double.NaN); check(!Float.isNaN((Float) global.get(StyleKey.BG_OPACITY)), "NaN rejected");

        // ---- module style cache ----
        HudManager m = new HudManager(); m.register(new FpsModule());
        HudModule fps = m.module("fps");
        HudStyle c1 = fps.style(m.globalStyle()), c2 = fps.style(m.globalStyle());
        check(c1 == c2, "resolved style cached between frames");
        fps.overrides().set(StyleKey.TEXT_COLOR, 0xFF0000);
        check(fps.style(m.globalStyle()) != c1 && fps.style(m.globalStyle()).textColor == 0xFF0000, "cache invalidates on override change");
        m.clearDirty(); fps.setPosition(50, 60); check(m.isDirty(), "changes mark manager dirty (autosave)");
        boolean dup = false; try { m.register(new FpsModule()); } catch (IllegalArgumentException e) { dup = true; }
        check(dup, "duplicate module id rejected");

        // ---- reset ----
        fps.setEnabled(false); fps.resetAll();
        check(fps.isEnabled() && fps.getX() == 4 && fps.overrides().keys().isEmpty(), "resetAll restores defaults");

        // ---- CPS tracker ----
        ClickTracker t = new ClickTracker();
        for (int i = 0; i < 8; i++) t.onPress(0, 10_000 + i * 100);
        check(t.cps(0, 10_800) == 8, "8 clicks within a second = 8 CPS");
        check(t.cps(0, 11_450) == 3, "old clicks age out (" + t.cps(0, 11_450) + ")");
        check(t.cps(0, 20_000) == 0 && t.cps(1, 10_800) == 0, "idle = 0, buttons independent");
        for (int i = 0; i < 1000; i++) t.onPress(1, 50_000 + i);   // ring buffer overflow must not break
        check(t.cps(1, 50_999) <= 128 && t.cps(1, 50_999) > 0, "ring buffer survives overflow");

        // ---- options ----
        HudModule cps = new CpsModule();
        HudOption mode = cps.option("mode");
        check(!mode.set("garbage") && mode.getChoice().equals("LMB") && mode.set("Both"), "choice option validates");

        // ---- manager render + clamp ----
        HudManager hm = new HudManager(); hm.register(new FpsModule());
        hm.module("fps").setPosition(5000, 5000);
        GridCanvas gc = new GridCanvas(400, 300);
        hm.render(gc, new HudContext() { public int fps() { return 144; } public long millis() { return 0; } public boolean inWorld() { return true; } }, 400, 300);
        int[] b = hm.module("fps").bounds;
        check(b[0] + b[2] <= 400 && b[1] + b[3] <= 300 && b[2] > 0, "panel clamped on screen: " + Arrays.toString(b));

        // ---- panel renderer ----
        for (int r : new int[]{0, 3, 6}) {
            StyleValues g = new StyleValues(); g.fillDefaults(); g.set(StyleKey.CORNER_RADIUS, r);
            HudStyle st = HudStyle.resolve(g, null);
            GridCanvas p = new GridCanvas(24, 14);
            HudPanel.draw(p, 20, 10, st);
            System.out.println("  radius " + r + " (# border, o background, s shadow), fillRect calls: " + p.fills);
            p.dump();
            check(!p.overdraw, "radius " + r + ": no border/background overdraw");
            boolean sides = false; for (int x = 0; x < 3; x++) if (p.g[5][x] != 0) sides = true;
            check(sides && (p.g[5][19] != 0 || p.g[5][18] != 0), "radius " + r + ": side borders drawn");
            if (r > 0) check(p.g[0][0] == 0, "radius " + r + ": corner is cut");
        }
        // ---- per-platform module sets ----
        HudManager modern = new HudManager(); com.rogueclient.hud.modules.HudModules.registerAll(modern, PlatformFeatures.modern());
        HudManager legacy = new HudManager(); com.rogueclient.hud.modules.HudModules.registerAll(legacy, PlatformFeatures.legacy189());
        check(modern.modules().size() == 16 && modern.module("totems") != null && modern.module("sprint") != null, "modern platforms register all 16 modules");
        check(legacy.modules().size() == 14 && legacy.module("totems") == null && legacy.module("sprint") == null && legacy.module("armor") != null && legacy.module("crosshair") != null,
              "1.8.9 registers 14 modules (no totems, no toggle-sprint)");
        legacy.configureKeys(54, code -> code == 54 ? "Right Shift" : "Key " + code);
        check(legacy.menuKey() == 54 && legacy.keyName(54).equals("Right Shift") && modern.menuKey() == 344, "menu key default and naming are per platform");

        // ---- title-screen panorama layout ----
        int[][] screens = {{1920, 1080}, {2560, 1080}, {1024, 768}, {800, 800}, {3440, 1440}, {320, 900}, {1, 1}};
        boolean inBounds = true, aspectOk = true;
        for (int[] sc : screens) for (long ms = 0; ms < 400_000; ms += 937) {
            var f = com.rogueclient.hud.render.PanoramaLayout.at(ms, sc[0], sc[1]);
            if (f.u() < 0 || f.v() < 0 || f.u() + f.regionW() > 1920.5f || f.v() + f.regionH() > 1080.5f || f.regionW() < 1 || f.regionH() < 1) inBounds = false;
            if (sc[0] >= 100 && Math.abs(f.regionW() / (double) f.regionH() - sc[0] / (double) sc[1]) > 0.01) aspectOk = false;
        }
        check(inBounds, "panorama region always stays inside the texture (any screen shape)");
        check(aspectOk, "panorama region matches the screen's aspect ratio (cover fit, no stretching)");
        var p0 = com.rogueclient.hud.render.PanoramaLayout.at(0, 1920, 1080);
        var pMid = com.rogueclient.hud.render.PanoramaLayout.at(8_000, 1920, 1080);
        var pNext = com.rogueclient.hud.render.PanoramaLayout.at(20_000, 1920, 1080);
        check(p0.darkness() == 1f && pMid.darkness() == 0f && p0.image() == 0 && pNext.image() == 1, "panorama: fades in from dark, holds, then switches to image 2");
        float maxStep = 0; var prev = com.rogueclient.hud.render.PanoramaLayout.at(0, 1920, 1080);
        for (long ms = 16; ms < 120_000; ms += 16) { var f = com.rogueclient.hud.render.PanoramaLayout.at(ms, 1920, 1080);
            if (f.image() == prev.image()) maxStep = Math.max(maxStep, Math.abs(f.u() - prev.u()) + Math.abs(f.v() - prev.v())); prev = f; }
        check(maxStep < 1.0f, "panorama pan is smooth (max step per frame " + maxStep + " px)");

        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED");
        System.exit(fails == 0 ? 0 : 1);
    }
}
