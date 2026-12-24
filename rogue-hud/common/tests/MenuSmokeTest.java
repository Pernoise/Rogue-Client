import com.rogueclient.hud.core.*;
import com.rogueclient.hud.modules.*;
import com.rogueclient.hud.style.StyleKey;
import com.rogueclient.hud.ui.*;
import java.util.*;

/** Offline simulation of the menu: finds widgets by their drawn text and clicks/drags them. */
public class MenuSmokeTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }

    static class Rec implements UiCanvas {
        List<Object[]> texts = new ArrayList<>(); int clipDepth = 0, maxDepth = 0; int fills = 0;
        List<String> images = new ArrayList<>(); int players = 0;
        public void drawImage(String n, int x, int y, int w, int h) { images.add(n); }
        public void drawPlayer(int a, int b, int c, int d, int sz, float mx, float my) { players++; }
        public void fillRect(int a, int b, int c, int d, int e) { fills++; }
        public int textWidth(String s, boolean b, boolean i) { return s.length() * 6; }
        public int lineHeight() { return 9; }
        public void drawText(String s, int x, int y, int c, boolean sh, boolean b, boolean i) { texts.add(new Object[]{s, x, y}); }
        public void push() {} public void translate(float x, float y) {} public void scale(float s) {} public void pop() {}
        public void clip(int a, int b, int c, int d) { clipDepth++; maxDepth = Math.max(maxDepth, clipDepth); }
        public void unclip() { clipDepth--; }
        int[] find(String s, int nth) { int n = 0; for (Object[] t : texts) if (t[0].equals(s) && n++ == nth) return new int[]{(Integer) t[1], (Integer) t[2]}; return null; }
        boolean has(String s) { return find(s, 0) != null; }
    }

    static final int SW = 480, SH = 270;
    static HudManager hud; static MenuController menu; static List<String> opened = new ArrayList<>(); static Rec last;

    static Rec frame(int mx, int my, boolean down) { Rec r = new Rec(); menu.frame(r, SW, SH, mx, my, down); last = r; return r; }
    static void click(int x, int y) { frame(x, y, false); frame(x, y, true); frame(x, y, false); }
    static void clickText(String s, int nth) { Rec r = frame(0, 0, false); int[] p = r.find(s, nth); if (p == null) { check(false, "text not found: " + s); return; } click(p[0] + 2, p[1] + 2); }
    /** Scrolls the page (mouse over content, like a user) until the text is comfortably in view. */
    static int[] scrollTo(String text, int nth) {
        for (int i = 0; i < 80; i++) {
            Rec r = frame(300, 150, false); int[] p = r.find(text, nth);
            if (p != null && p[1] >= 75 && p[1] <= 240) return p;
            menu.addWheel(p == null || p[1] > 240 ? -1 : 1);
        }
        return null;
    }
    static void renderHud() { hud.render(new Rec(), new HudContext() { public int fps() { return 144; } public long millis() { return 5000; } public boolean inWorld() { return true; } }, SW, SH); }

    public static void main(String[] a) {
        hud = new HudManager();
        hud.register(new FpsModule()); hud.register(new CpsModule()); hud.register(new ClockModule());
        menu = new MenuController(hud, opened::add, new MenuInfo("0.2.0+mc1.21.11", "1.21.11"));
        renderHud();

        // ---- layout / navigation ----
        Rec r = frame(0, 0, false);
        check(menu.pageIndex() == 0 && menu.mode() == MenuController.Mode.WINDOW, "opens on the Client page in window mode");
        check(r.has("ROGUE") && r.has("Client") && r.has("Settings") && r.has("About") && r.has("Links"), "sidebar shows Client / Settings / About / Links");
        check(r.has("Global style") && r.has("FPS") && r.has("CPS") && r.has("Clock"), "client page lists global style + modules");
        check(r.has("PERFORMANCE") && r.has("COMBAT") && r.has("INFORMATION") && !r.has("PLAYER"), "modules grouped by category, empty categories hidden");
        check(r.clipDepth == 0 && r.maxDepth >= 1, "clip push/pop balanced");

        clickText("Settings", 0); // sidebar entry is drawn after the page's own "Settings" texts? find by page index instead
        int sidebarSettings = menu.pageIndex();
        if (sidebarSettings != 1) { menu.selectPage(1); }
        r = frame(0, 0, false);
        check(r.has("Menu key") && r.has("Right Shift") && r.has("More settings are coming soon."), "Settings page: placeholder + menu key");
        menu.selectPage(2); r = frame(0, 0, false);
        check(r.has("ROGUE CLIENT") && r.has("Syndicate Software") && r.has("0.2.0+mc1.21.11") && r.has("1.21.11"), "About page: name, versions, developer");

        // ---- links ----
        clickText("Links", 0); // sidebar
        menu.selectPage(3); r = frame(0, 0, false);
        check(r.has("Rogue Client Website") && r.has("Rogue Client Discord"), "Links page shows both links");
        clickText("Rogue Client Website", 0); clickText("Rogue Client Discord", 0);
        check(opened.equals(List.of("https://rogue.pernoise.workers.dev/", "https://discord.com/invite/urHfdFdsbh")), "links open the launcher's existing URLs: " + opened);

        // ---- sidebar click really navigates ----
        menu.selectPage(0); r = frame(0, 0, false);
        int[] about = null; for (Object[] t : r.texts) if (t[0].equals("About")) about = new int[]{(Integer) t[1], (Integer) t[2]};
        click(about[0] + 2, about[1] + 2);
        check(menu.pageIndex() == 2, "clicking a sidebar item switches page");
        menu.selectPage(0);

        // ---- module toggle ----
        HudModule fps = hud.module("fps");
        r = frame(0, 0, false); int[] name = r.find("FPS", 0);
        click(name[0] - 31 + 11, name[1] + 4 + 5);
        check(!fps.isEnabled(), "toggle click disables FPS");
        click(name[0] - 31 + 11, name[1] + 4 + 5);
        check(fps.isEnabled(), "toggle click re-enables FPS");

        // ---- expand module settings ----
        r = frame(0, 0, false); name = r.find("FPS", 0);
        int best = -1, bestD = 9999, idx = 0;
        for (int n = 0; ; n++) { int[] p = r.find("Settings", n); if (p == null) break; int d = Math.abs(p[1] - name[1]); if (p[0] > 200 && d < bestD) { bestD = d; best = n; } }
        int[] sb = r.find("Settings", best); click(sb[0] + 2, sb[1] + 2);
        r = frame(0, 0, false);
        check(r.has("POSITION") && r.has("OPTIONS") && r.has("BACKGROUND") && r.has("BORDER") && r.has("SHADOW") && r.has("Corner radius"), "settings block shows position, options and all style groups");
        check(r.has("Reset position") && r.has("Reset settings") && r.has("Format"), "reset buttons + module option shown");

        // ---- drag a slider: corner radius -> max, creating an override ----
        int[] lbl = r.find("Corner radius", 0);
        for (int i = 0; i < 40 && (lbl[1] > 200 || lbl[1] < 70); i++) { menu.addWheel(-1); r = frame(300, 150, false); lbl = r.find("Corner radius", 0); } // scroll it into view like a user would
        check(lbl[1] <= 200 && lbl[1] >= 70, "scrolling brings the row into view (y=" + lbl[1] + ")");
        int sliderX = lbl[0] + 143, sliderW = 84;   // block width 303: slider spans [lx+143, lx+227]
        frame(sliderX + 10, lbl[1] + 7, false); frame(sliderX + 10, lbl[1] + 7, true); frame(sliderX + sliderW + 30, lbl[1] + 7, true); frame(sliderX + sliderW + 30, lbl[1] + 7, false);
        check(fps.overrides().has(StyleKey.CORNER_RADIUS) && (Integer) fps.overrides().get(StyleKey.CORNER_RADIUS) == 12, "dragging slider sets a module override (radius=" + fps.overrides().get(StyleKey.CORNER_RADIUS) + ")");
        check(!hud.globalStyle().get(StyleKey.CORNER_RADIUS).equals(12), "override did not touch the global style");
        r = frame(0, 0, false); int[] rst = r.find("reset", 0);
        check(rst != null, "overridden row shows a reset button");
        click(rst[0] + 2, rst[1] + 2);
        check(!fps.overrides().has(StyleKey.CORNER_RADIUS), "reset button re-inherits the global value");

        // ---- choice option cycles ----
        int[] fmt = scrollTo("{fps} FPS", 0);
        if (fmt != null) { click(fmt[0] + 2, fmt[1] + 2); check(fps.option("format").getChoice().equals("FPS: {fps}"), "choice option cycles on click"); }

        // ---- reset settings ----
        fps.overrides().set(StyleKey.BG_COLOR, 0xFF0000);
        int[] rs = scrollTo("Reset settings", 0); click(rs[0] + 2, rs[1] + 2);
        check(fps.overrides().keys().isEmpty() && fps.option("format").getChoice().equals("{fps} FPS"), "Reset settings restores defaults");

        // ---- scrolling ----
        for (int i = 0; i < 6; i++) { menu.addWheel(-1); frame(300, 150, false); }
        check(last.clipDepth == 0, "scrolling keeps clip stack balanced");

        // ---- global style editing ----
        scrollTo("Global style", 0);
        int[] cl = scrollTo("Close", 0); click(cl[0] + 2, cl[1] + 2);              // collapse the FPS card
        r = frame(300, 150, false); int[] gs = r.find("Global style", 0);
        int[] gset = null; for (int n = 0; ; n++) { int[] p = r.find("Settings", n); if (p == null) break; if (Math.abs(p[1] - gs[1]) < 12 && p[0] > 200) gset = p; }
        click(gset[0] + 2, gset[1] + 2);
        r = frame(300, 150, false);
        check(r.has("Theme: Rogue Dark") && r.has("Reset global style"), "global section shows theme + reset");
        check(r.find("reset", 0) == null && r.find("global", 0) == null, "global rows have no inherit controls");
        // editing a global value changes every module that inherits it
        hud.globalStyle().set(StyleKey.BG_COLOR, 0x112233);
        check(hud.module("cps").style(hud.globalStyle()).bgColor == 0x112233 && hud.module("fps").style(hud.globalStyle()).bgColor == 0x112233, "global change reaches all inheriting modules");
        hud.resetGlobalStyle();
        check(hud.module("cps").style(hud.globalStyle()).bgColor == 0x080404, "reset global style restores the theme");

        // ---- editor (Lunar-style layout mode) ----
        menu.selectPage(0); r = frame(0, 0, false);
        int[] edit = r.find("Layout", 0); click(edit[0] + 2, edit[1] + 2);
        check(menu.mode() == MenuController.Mode.EDITOR, "Layout button enters the editor");
        renderHud();
        r = frame(0, 0, false);
        check(r.has("Client") && r.has("Settings") && r.has("About") && r.has("Links"), "layout mode: slim top toolbar with the menu pages");
        check(!r.has("Done") && !r.has("Clock") && !r.has("CPS"), "layout mode: no big bottom bar / module chips");
        check(r.has("Drag to move   Scroll to resize   Esc to close"), "layout mode shows a one-line hint");
        int[] b = hud.module("fps").bounds.clone();
        int cx = b[0] + b[2] / 2, cy = b[1] + b[3] / 2;
        frame(cx, cy, false); frame(cx, cy, true); frame(cx + 100, cy + 60, true); frame(cx + 100, cy + 60, false);
        check(Math.abs(fps.getX() - (b[0] + 100)) <= 6 && Math.abs(fps.getY() - (b[1] + 60)) <= 6, "dragging moves the module: (" + fps.getX() + "," + fps.getY() + ")");
        renderHud(); b = hud.module("fps").bounds.clone(); cx = b[0] + b[2] / 2; cy = b[1] + b[3] / 2;
        frame(cx, cy, false); frame(cx, cy, true); frame(cx - 101, cy - 60, true); frame(cx - 101, cy - 60, false);
        check(fps.getX() == 0 && fps.getY() == 0, "drag near the screen edge snaps to it: (" + fps.getX() + "," + fps.getY() + ")");
        renderHud(); b = hud.module("fps").bounds.clone();
        menu.addWheel(2); frame(b[0] + 2, b[1] + 2, false);
        check(fps.overrides().has(StyleKey.SCALE) && (Float) fps.overrides().get(StyleKey.SCALE) > 1.0f, "mouse wheel over a panel scales it: " + fps.overrides().get(StyleKey.SCALE));

        // selecting shows the small floating bar
        fps.setPosition(100, 120); fps.overrides().clear(StyleKey.SCALE); renderHud(); b = hud.module("fps").bounds.clone();
        frame(b[0] + 3, b[1] + 3, false); frame(b[0] + 3, b[1] + 3, true); frame(b[0] + 3, b[1] + 3, false);
        r = frame(0, 0, false);
        check(r.has("Reset") && r.has("Disable") && r.has("Settings"), "selected module shows a floating Settings/Reset/Disable bar");
        fps.setPosition(100, 120); renderHud();
        int[] rp = r.find("Reset", 0); click(rp[0] + 2, rp[1] + 2);
        check(fps.getX() == 4 && fps.getY() == 4, "floating 'Reset' restores the default position");
        // clicking on the toolbar never starts a drag on a panel underneath it
        fps.setPosition(200, 6); renderHud(); int[] fb = fps.bounds.clone();
        frame(fb[0] + 2, fb[1] + 2, false); frame(fb[0] + 2, fb[1] + 2, true); frame(fb[0] + 2, fb[1] + 2, false);
        check(fps.getX() == 200, "toolbar area does not start a drag (the click goes to the toolbar button instead)");
        menu.openEditor(null); fps.resetPosition(); renderHud();
        // disable from the floating bar
        b = hud.module("fps").bounds.clone(); frame(b[0] + 3, b[1] + 3, false); frame(b[0] + 3, b[1] + 3, true); frame(b[0] + 3, b[1] + 3, false);
        r = frame(0, 0, false); int[] dis = r.find("Disable", 0); click(dis[0] + 2, dis[1] + 2);
        check(!fps.isEnabled(), "floating 'Disable' turns the module off");
        fps.setEnabled(true); renderHud();
        // floating 'Settings' jumps to that module's settings
        b = hud.module("fps").bounds.clone(); frame(b[0] + 3, b[1] + 3, false); frame(b[0] + 3, b[1] + 3, true); frame(b[0] + 3, b[1] + 3, false);
        r = frame(0, 0, false); int[] fs = r.find("Settings", 1); click(fs[0] + 2, fs[1] + 2);
        check(menu.mode() == MenuController.Mode.WINDOW && menu.pageIndex() == 0, "floating 'Settings' opens the Client page");
        r = frame(0, 0, false); check(r.has("POSITION"), "...with that module's settings expanded");

        // toolbar navigation and the way back
        menu.openEditor(null); r = frame(0, 0, false);
        int[] about2 = r.find("About", 0); click(about2[0] + 2, about2[1] + 2);
        check(menu.mode() == MenuController.Mode.WINDOW && menu.pageIndex() == 2, "toolbar 'About' opens the About page");
        r = frame(0, 0, false); int[] back = r.find("< Layout", 0); click(back[0] + 2, back[1] + 2);
        check(menu.mode() == MenuController.Mode.EDITOR, "sidebar '< Layout' returns to layout mode");
        menu.openClientPage(null);

        // ---- regression: the crash from the first real run (click empty space while a module is selected) ----
        menu.openEditor(null); fps.setEnabled(true); fps.resetPosition(); renderHud(); b = hud.module("fps").bounds.clone();
        frame(b[0] + 3, b[1] + 3, false); frame(b[0] + 3, b[1] + 3, true); frame(b[0] + 3, b[1] + 3, false);
        check(frame(0, 0, false).has("Disable"), "selecting shows the floating bar");
        boolean crashed = false; try { frame(400, 220, false); frame(400, 220, true); r = frame(400, 220, false); } catch (Throwable e) { crashed = true; e.printStackTrace(); }
        check(!crashed && !r.has("Disable") && menu.mode() == MenuController.Mode.EDITOR, "clicking empty space deselects without crashing (floating bar disappears)");
        crashed = false; try { // selecting then disabling then clicking around, in every order
            frame(b[0] + 3, b[1] + 3, false); frame(b[0] + 3, b[1] + 3, true); frame(b[0] + 3, b[1] + 3, false);
            r = frame(0, 0, false); int[] d2 = r.find("Disable", 0); click(d2[0] + 2, d2[1] + 2); click(300, 100); click(5, 5);
            fps.setEnabled(true); renderHud();
        } catch (Throwable e) { crashed = true; e.printStackTrace(); }
        check(!crashed, "select / disable / click-around sequence is safe");

        // ---- logo + character ----
        menu.openClientPage(null); r = frame(0, 0, false);
        check(r.images.contains("logo"), "logo drawn in the menu sidebar header");
        menu.openEditor(null); r = frame(0, 0, false);
        check(r.images.contains("logo") && r.players == 1, "layout mode shows the toolbar logo and the player character");
        hud.setShowCharacter(false); r = frame(0, 0, false);
        check(r.players == 0, "character can be turned off");
        hud.setShowCharacter(true);
        menu.selectPage(1); menu.openPage(1); r = frame(0, 0, false);
        check(r.has("Show character in layout mode") && r.players == 0, "Settings page has the character toggle (no character in window mode)");
        int[] tg = r.find("Show character in layout mode", 0); click(tg[0] + 301 + 10, tg[1] + 5); // the toggle sits at the right end of the row (content width 323)
        check(!hud.showCharacter(), "clicking the toggle hides the character");
        hud.setShowCharacter(true);
        menu.openClientPage(null);

        // ---- font: the menu uses the launcher font, and restores the default afterwards ----
        final List<String> fontLog = new ArrayList<>();
        Rec fr = new Rec() { public void font(String n) { fontLog.add(n); } };
        menu.frame(fr, SW, SH, 0, 0, false);
        check(fontLog.size() == 2 && fontLog.get(0).equals("launcher") && fontLog.get(1).equals("default"), "menu frame selects the launcher font then restores default: " + fontLog);
        fontLog.clear(); menu.openEditor(null); menu.frame(fr, SW, SH, 0, 0, false);
        check(fontLog.get(0).equals("launcher"), "layout toolbar also uses the launcher font");
        menu.openClientPage(null);

        // ---- robustness ----
        MenuController tiny = new MenuController(hud, s -> {}, new MenuInfo("dev", "?"));
        boolean ok = true; try { for (int[] sz : new int[][]{{200, 120}, {1, 1}, {900, 500}}) { Rec t = new Rec(); tiny.frame(t, sz[0], sz[1], 5, 5, false); tiny.openEditor(null); tiny.frame(t, sz[0], sz[1], 5, 5, true); tiny.closeEditor(); } } catch (Throwable e) { ok = false; e.printStackTrace(); }
        check(ok, "tiny/huge screens do not crash");
        check(MenuController.keyName(344).equals("Right Shift") && MenuController.keyName(70).equals("F"), "key names");

        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
