import com.rogueclient.hud.config.HudConfig;
import com.rogueclient.hud.core.*;
import com.rogueclient.hud.modules.*;
import com.rogueclient.hud.style.StyleKey;
import com.rogueclient.hud.ui.*;
import java.nio.file.*;
import java.util.*;

/** Offline checks for all Part 3 modules, the combat tracker, helpers, config and menu integration. */
public class ModulesSmokeTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }

    static class Rec implements UiCanvas {
        List<String> texts = new ArrayList<>(); List<Object> items = new ArrayList<>(); List<int[]> fills = new ArrayList<>(); List<Integer> textColors = new ArrayList<>();
        public void fillRect(int a, int b, int c, int d, int argb) { fills.add(new int[]{a, b, c, d, argb}); }
        public int textWidth(String s, boolean b, boolean i) { return s.length() * 6; }
        public int lineHeight() { return 9; }
        public void drawText(String s, int x, int y, int c, boolean sh, boolean b, boolean i) { texts.add(s); textColors.add(c); }
        public void drawItem(Object h, int x, int y) { items.add(h); }
        public void push() {} public void translate(float x, float y) {} public void scale(float s) {} public void pop() {}
        public void clip(int a, int b, int c, int d) {} public void unclip() {}
        boolean has(String s) { return texts.contains(s); }
    }

    static class Ctx implements HudContext {
        long now = 100_000; int fps = 144, ping = 45; double x = 12.4, y = 64, z = -7.6; float yaw = 180;
        PlayerState st = PlayerState.SPRINTING; ItemView[] armor = new ItemView[4]; List<EffectView> fx = List.of();
        Map<String, Integer> counts = new HashMap<>(); boolean[] keys = new boolean[InputKeys.COUNT]; boolean preview;
        public int fps() { return fps; } public long millis() { return now; } public boolean inWorld() { return true; }
        public boolean preview() { return preview; } public int ping() { return ping; }
        public double x() { return x; } public double y() { return y; } public double z() { return z; } public float yaw() { return yaw; }
        public PlayerState playerState() { return st; } public ItemView armor(int s) { return armor[s]; } public List<EffectView> effects() { return fx; }
        public int itemCount(String id) { return counts.getOrDefault(id, 0); } public Object itemIcon(String id) { return "icon:" + id; }
        public boolean keyDown(int k) { return keys[k]; }
    }

    static HudManager hud = HudManager.get();
    static Ctx ctx = new Ctx();
    static Rec render() { Rec r = new Rec(); hud.render(r, ctx, 480, 270); return r; }
    static void only(String... ids) { for (HudModule m : hud.modules()) m.setEnabled(Arrays.asList(ids).contains(m.id)); }
    static HudModule m(String id) { return hud.module(id); }

    static Set<String> pixels(Rec r) { Set<String> px = new HashSet<>(); for (int[] f : r.fills) for (int y = f[1]; y < f[3]; y++) for (int x = f[0]; x < f[2]; x++) px.add(x + "," + y); return px; }
    static boolean symmetric(Rec r, int cx, int cy) {
        Set<String> px = pixels(r);
        for (String p : px) { String[] s = p.split(","); int x = Integer.parseInt(s[0]), y = Integer.parseInt(s[1]);
            if (!px.contains((2 * cx - x) + "," + y) || !px.contains(x + "," + (2 * cy - y))) return false; }
        return !px.isEmpty();
    }

    public static void main(String[] a) throws Exception {
        for (HudModule x : List.of(new FpsModule(), new CpsModule(), new KeystrokesModule(), new ArmorStatusModule(), new PotionEffectsModule(), new ClockModule(),
                new PingModule(), new CoordinatesModule(), new DirectionModule(), new SprintModule(), new ReachModule(), new ComboModule(), new HitCounterModule(),
                new TotemCounterModule(), new ItemCounterModule(), new MemoryModule(), new CrosshairModule())) hud.register(x);
        check(hud.modules().size() == 17, "all 17 modules register (no duplicate ids)");

        // ---- helpers ----
        check(HudFormat.direction(0, false, false).equals("S") && HudFormat.direction(180, false, false).equals("N")
           && HudFormat.direction(90, false, false).equals("W") && HudFormat.direction(270, false, false).equals("E")
           && HudFormat.direction(-90, false, true).equals("East") && HudFormat.direction(45, true, false).equals("SW"), "direction from yaw (incl. negative / 8-way)");
        check(HudFormat.time(20 * 90, false).equals("1:30") && HudFormat.time(20 * 5, false).equals("0:05") && HudFormat.time(0, true).equals("**:**"), "effect time format");
        check(HudFormat.roman(2).equals("II") && HudFormat.roman(5).equals("V"), "roman numerals");
        check(HudFormat.durabilityColor(1f) == 0x00FF00 && HudFormat.durabilityColor(0f) == 0xFF0000, "durability colour ramp red..green");
        check(new ItemView("x", 250, 1000, true).fraction() == 0.75f && new ItemView("x", 0, 0, false).fraction() == 1f, "item durability fraction");

        // ---- combat tracker ----
        CombatTracker ct = new CombatTracker(); ct.setComboTimeoutMs(3000);
        ct.onHit(3.1, 1000); ct.onHit(2.9, 1500); ct.onHit(3.4, 2000);
        check(ct.hits() == 3 && ct.combo(2100) == 3 && Math.abs(ct.lastReach(2100, 0) - 3.4) < 1e-9, "hits / combo / reach tracked");
        check(ct.combo(6000) == 0 && ct.hits() == 3, "combo times out, total hits kept");
        ct.onHit(3, 7000); check(ct.combo(7100) == 1, "combo restarts after timeout");
        ct.onDamageTaken(); check(ct.combo(7100) == 0, "taking damage resets combo");
        check(ct.lastReach(9000, 1000) < 0 && ct.lastReach(7500, 1000) > 0, "reach hold window");
        ct.reset(); check(ct.hits() == 0 && ct.lastReach(0, 0) < 0, "reset clears everything");

        // ---- text modules ----
        only("ping", "coordinates", "direction", "sprint", "memory");
        Rec r = render();
        check(r.has("45 ms"), "ping: 45 ms");
        check(r.has("X: 12") && r.has("Y: 64") && r.has("Z: -8"), "coordinates stacked: " + r.texts);
        check(r.has("N"), "direction: N at yaw 180");
        check(r.has("Sprinting"), "sprint status");
        check(r.texts.stream().anyMatch(t -> t.startsWith("Mem: ")), "memory shows usage");
        m("coordinates").option("layout").set("Single line"); r = render();
        check(r.has("12, 64, -8"), "coordinates single line");
        ctx.st = PlayerState.STANDING; m("sprint").option("showWalking").set(false); r = render();
        check(m("sprint").bounds[2] == 0, "sprint hides itself when idle and option off");
        m("ping").option("colorByValue").set(true); ctx.ping = 250; r = render();
        check(r.textColors.contains(0xFFFF4D4D), "ping colour by quality (bad = red)");
        ctx.ping = -1; r = render(); check(r.has("- ms"), "unknown ping shows a dash");

        // ---- combat modules ----
        only("reach", "combo", "hits");
        hud.combat().reset(); hud.combat().setComboTimeoutMs(3000);
        hud.combat().onHit(3.25, ctx.now - 100); hud.combat().onHit(2.5, ctx.now - 50);
        r = render();
        check(r.has("2.50 blocks") && r.has("Combo: 2") && r.has("Hits: 2"), "reach / combo / hits: " + r.texts);
        m("reach").option("decimals").set(1); m("reach").option("label").set(false); r = render(); check(r.has("2.5"), "reach options");

        // ---- icon modules ----
        only("totems", "items");
        ctx.counts.put("minecraft:totem_of_undying", 3); ctx.counts.put("minecraft:end_crystal", 64);
        r = render();
        check(r.has("x3") && r.has("x64") && r.items.contains("icon:minecraft:totem_of_undying") && r.items.contains("icon:minecraft:end_crystal"), "totem + item counter with icons");
        m("items").option("item").set("Ender Pearl"); ctx.counts.put("minecraft:ender_pearl", 8); r = render();
        check(r.has("x8") && r.items.contains("icon:minecraft:ender_pearl"), "item counter follows the chosen item");
        check(!m("items").option("item").set("Not an item") && m("items").option("item").getChoice().equals("Ender Pearl"), "invalid item choice rejected");

        // ---- potions ----
        only("potions");
        r = render(); check(m("potions").bounds[2] == 0, "potions hidden with no effects");
        ctx.fx = List.of(new EffectView("Speed", 1, 20 * 90, false, 0x7CAFC6), new EffectView("Fire Resistance", 0, 20 * 5, false, 0xE49A3A));
        r = render();
        check(r.has("Speed II  1:30") && r.has("Fire Resistance  0:05"), "potion lines: " + r.texts);
        check(r.fills.stream().anyMatch(f -> f[4] == (0xFF000000 | 0x7CAFC6)), "potion colour dot drawn");
        ctx.fx = List.of(); ctx.preview = true; r = render(); check(m("potions").bounds[2] > 0, "potions show a sample in preview mode"); ctx.preview = false;

        // ---- armor (Uku-style) ----
        only("armor");
        r = render(); check(m("armor").bounds[2] == 0 && r.items.isEmpty(), "armor hidden when nothing is worn");
        ctx.armor[0] = new ItemView("helm", 100, 400, true);      // 75%
        ctx.armor[1] = new ItemView("chest", 0, 600, true);       // 100%
        ctx.armor[2] = new ItemView("legs", 540, 600, true);      // 10%  -> warning
        ctx.armor[3] = new ItemView("boots", 0, 0, false);        // no durability
        m("armor").option("durability").set("Percentage"); r = render();
        check(r.items.equals(List.of("helm", "chest", "legs", "boots")), "armor draws pieces head->feet: " + r.items);
        check(r.has("75%") && r.has("100%") && r.has("10%"), "armor percentage text");
        check(r.textColors.contains(0xFFFF4D4D), "low durability warning colours text red");
        int vw = m("armor").bounds[2], vh = m("armor").bounds[3];
        m("armor").option("orientation").set("Horizontal"); r = render();
        check(m("armor").bounds[2] > vw && m("armor").bounds[3] < vh, "horizontal layout is wider and shorter");
        m("armor").option("orientation").set("Vertical"); m("armor").option("reversed").set(true); r = render();
        check(r.items.equals(List.of("boots", "legs", "chest", "helm")), "reversed order boots->helmet");
        m("armor").option("reversed").set(false); m("armor").option("shown").set("Damaged only"); r = render();
        check(r.items.equals(List.of("helm", "legs")), "'Damaged only' hides full and non-damageable pieces: " + r.items);
        m("armor").option("shown").set("Worn pieces"); m("armor").option("durability").set("Bar"); r = render();
        check(r.fills.stream().anyMatch(f -> f[4] == (0xFF000000 | HudFormat.durabilityColor(0.75f))), "durability bar uses the vanilla colour ramp");
        m("armor").option("durability").set("None"); r = render(); check(r.texts.isEmpty() && r.items.size() == 4, "durability display None");
        for (int i = 0; i < 4; i++) ctx.armor[i] = null; ctx.preview = true; r = render();
        check(r.items.size() == 4, "armor shows sample pieces in preview mode"); ctx.preview = false;
        m("armor").resetPosition(); r = render();
        check(m("armor").bounds[0] + m("armor").bounds[2] == 480 - 4 || m("armor").getX() < 0, "armor default is anchored to the right edge");

        // ---- keystrokes ----
        only("keystrokes");
        render(); int[] kb = m("keystrokes").bounds.clone();
        int k = (Integer) m("keystrokes").option("keySize").get(), sp = (Integer) m("keystrokes").option("spacing").get();
        check(kb[2] == 3 * k + 2 * sp, "keystrokes width = 3 keys + 2 gaps (" + kb[2] + ")");
        r = render(); check(r.has("W") && r.has("A") && r.has("S") && r.has("D") && r.has("LMB") && r.has("RMB") && r.has("0 CPS"), "keystrokes: WASD + LMB/RMB + CPS");
        check(!r.fills.stream().anyMatch(f -> f[2] - f[0] >= 10 && f[3] - f[1] >= 10 && (f[4] & 0xFFFFFF) == 0xFFFFFF && (f[4] >>> 24) > 0xE0), "no key looks pressed at rest");
        ctx.keys[InputKeys.FORWARD] = true; for (int i = 0; i < 6; i++) { ctx.now += 20; r = render(); }
        check(r.fills.stream().anyMatch(f -> f[2] - f[0] >= 10 && f[3] - f[1] >= 10 && (f[4] & 0xFFFFFF) == 0xFFFFFF && (f[4] >>> 24) >= 0xE0), "pressed W turns the pressed colour");
        ctx.now += 16; ctx.keys[InputKeys.FORWARD] = false; Rec mid = render();
        check(mid.fills.stream().anyMatch(f -> (f[4] & 0xFFFFFF) != 0x080404 && (f[4] & 0xFFFFFF) != 0xFFFFFF && f[4] != 0 && (f[4] >>> 24) > 0x40 && (f[4] >>> 24) < 0xFF && (f[4] & 0xFFFFFF) > 0x100000), "released key fades (intermediate colour)");
        m("keystrokes").option("pressedColor").set("#4D7CFF"); check(m("keystrokes").option("pressedColor").getColor() == 0x4D7CFF, "pressed colour option accepts hex");
        m("keystrokes").option("mouse").set(false); m("keystrokes").option("space").set(false); render();
        check(m("keystrokes").bounds[3] == 2 * k + sp, "hiding mouse + space shrinks the layout");
        m("keystrokes").overrides().set(StyleKey.BG_COLOR, "#0000FF"); r = render();
        check(r.fills.stream().anyMatch(f -> (f[4] & 0xFFFFFF) == 0x0000FF), "keystrokes use the shared style system (bg override)");

        // ---- crosshair ----
        only("crosshair"); CrosshairModule ch = (CrosshairModule) m("crosshair");
        r = render(); check(r.fills.isEmpty() && ch.bounds[2] == 0, "crosshair is not drawn as a HUD panel");
        Rec cr = new Rec(); ch.drawCrosshair(cr, 240, 135);
        check(cr.fills.size() == 8, "cross = 4 arms + 4 outline rects (" + cr.fills.size() + ")");
        ch.option("shape").set("Cross"); ch.option("outline").set(false); ch.option("centerDot").set(true);
        cr = new Rec(); ch.drawCrosshair(cr, 240, 135);
        check(cr.fills.size() == 5, "cross + centre dot = 5 rects");
        check(symmetric(cr, 240, 135), "cross (+ centre dot) is pixel-symmetric about the centre");
        ch.option("thickness").set(3); cr = new Rec(); ch.drawCrosshair(cr, 240, 135); check(symmetric(cr, 240, 135), "thick cross stays symmetric");
        ch.option("thickness").set(1);
        for (String sh : new String[]{"Dot", "Circle", "Square"}) { ch.option("shape").set(sh); cr = new Rec(); ch.drawCrosshair(cr, 100, 100); check(!cr.fills.isEmpty(), "shape " + sh + " draws"); }
        ch.option("shape").set("Circle"); ch.option("size").set(8); ch.option("thickness").set(2); ch.option("centerDot").set(false);
        cr = new Rec(); ch.drawCrosshair(cr, 100, 100);
        check(symmetric(cr, 100, 100) && pixels(cr).size() > 20, "circle crosshair is symmetric (" + pixels(cr).size() + " px)");
        ch.option("shape").set("Square"); cr = new Rec(); ch.drawCrosshair(cr, 100, 100); check(symmetric(cr, 100, 100), "square crosshair is symmetric");
        check(!ch.hasPosition() && !ch.usesStyle() && !ch.usesPanel(), "crosshair declares: no position, no style, no panel");
        ch.option("opacity").set(1000); check((Integer) ch.option("opacity").get() == 100, "opacity clamped");

        // ---- default layout sanity: enabled-by-default modules do not overlap ----
        for (HudModule x : hud.modules()) x.resetAll();
        ctx.armor[0] = new ItemView("helm", 0, 400, true); ctx.armor[1] = new ItemView("chest", 0, 400, true); ctx.armor[2] = new ItemView("legs", 0, 400, true); ctx.armor[3] = new ItemView("boots", 0, 400, true);
        r = render();
        List<HudModule> on = new ArrayList<>(); for (HudModule x : hud.modules()) if (x.isEnabled() && x.hasPosition()) on.add(x);
        check(on.stream().map(x -> x.id).toList().equals(List.of("fps", "cps", "keystrokes", "armor")), "defaults enabled: FPS, CPS, Keystrokes, Armor -> " + on.stream().map(x -> x.id).toList());
        boolean overlap = false;
        for (int i = 0; i < on.size(); i++) for (int j = i + 1; j < on.size(); j++) { int[] p = on.get(i).bounds, q = on.get(j).bounds;
            if (p[0] < q[0] + q[2] && q[0] < p[0] + p[2] && p[1] < q[1] + q[3] && q[1] < p[1] + p[3]) overlap = true; }
        check(!overlap, "default layout has no overlaps");

        // ---- config: all modules, new option kinds, anchored (negative) positions ----
        Path dir = Files.createTempDirectory("hudcfg3"); Path f = dir.resolve("rogueclient/hud.json");
        m("keystrokes").option("pressedColor").set("#FF9F43"); m("keystrokes").option("keySize").set(30);
        m("crosshair").option("color").set("#22D3EE"); m("crosshair").setEnabled(true); m("armor").option("durability").set("Percentage");
        new HudConfig(f, hud).save();
        String json = Files.readString(f);
        check(json.contains("\"#FF9F43\"") && json.contains("\"x\": -4"), "colour options saved as hex, anchored position saved as -4");
        m("keystrokes").option("pressedColor").set("#000000"); m("keystrokes").option("keySize").set(14); m("crosshair").option("color").set("#000000"); m("crosshair").setEnabled(false);
        m("armor").option("durability").set("Bar"); m("armor").setPosition(10, 10);
        new HudConfig(f, hud).load();
        check(m("keystrokes").option("pressedColor").getColor() == 0xFF9F43 && (Integer) m("keystrokes").option("keySize").get() == 30, "keystrokes options reload");
        check(m("crosshair").option("color").getColor() == 0x22D3EE && m("crosshair").isEnabled(), "crosshair colour + enabled reload");
        check(m("armor").getX() == -4 && m("armor").option("durability").getChoice().equals("Percentage"), "anchored position + armor option reload");
        Files.writeString(f, "{\"configVersion\":1,\"modules\":{\"keystrokes\":{\"options\":{\"pressedColor\":\"banana\",\"keySize\":9999}}}}");
        new HudConfig(f, hud).load();
        check(m("keystrokes").option("pressedColor").getColor() == 0xFF9F43 && (Integer) m("keystrokes").option("keySize").get() == 40, "invalid colour ignored, oversized int clamped");

        // ---- menu integration for every module ----
        MenuController menu = new MenuController(hud, s -> {}, new MenuInfo("0.3.0", "1.21.11"));
        boolean ok = true; StringBuilder why = new StringBuilder();
        for (HudModule x : hud.modules()) {
            try { menu.openClientPage(x.id); for (int i = 0; i < 3; i++) { Rec t = new Rec(); menu.frame(t, 480, 270, 300, 150, false); } }
            catch (Throwable e) { ok = false; why.append(x.id).append(':').append(e).append(' '); }
        }
        check(ok, "menu settings open for all 17 modules " + why);
        menu.openClientPage("crosshair"); r = new Rec(); menu.frame(r, 480, 270, 0, 0, false);
        check(r.has("Shape") && r.has("Opacity (%)") && !r.has("POSITION") && !r.has("BACKGROUND"), "crosshair settings: own options only, no position/style sections");
        menu.openClientPage("keystrokes"); r = new Rec(); menu.frame(r, 480, 270, 0, 0, false);
        check(r.has("POSITION") && r.has("Key size") && r.has("Spacing") && r.has("Pressed key color") && r.has("BACKGROUND"), "keystrokes settings: position, key options and full style");
        menu.openClientPage("armor"); r = new Rec(); menu.frame(r, 480, 270, 0, 0, false);
        check(r.has("Orientation") && r.has("Durability") && r.has("Reversed (boots first)") && r.has("Low durability warning"), "armor settings list the Uku-style options");
        check(!menu.settings().equals(null), "settings page registry available");

        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
