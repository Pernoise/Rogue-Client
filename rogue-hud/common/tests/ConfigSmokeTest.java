import com.rogueclient.hud.config.HudConfig;
import com.rogueclient.hud.core.*;
import com.rogueclient.hud.modules.*;
import com.rogueclient.hud.style.*;
import java.nio.file.*;

/** Offline check of config persistence (needs Gson on the classpath). */
public class ConfigSmokeTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }
    static HudManager fresh() { HudManager m = new HudManager(); m.register(new FpsModule()); m.register(new CpsModule()); m.register(new ClockModule()); return m; }

    public static void main(String[] a) throws Exception {
        Path dir = Files.createTempDirectory("hudcfg"); Path f = dir.resolve("rogueclient/hud.json");

        // round trip
        HudManager m1 = fresh();
        m1.module("fps").setPosition(120, 80); m1.module("fps").overrides().set(StyleKey.BG_COLOR, "#0000FF");
        m1.module("clock").setEnabled(true); m1.module("cps").option("mode").set("Both");
        m1.globalStyle().set(StyleKey.CORNER_RADIUS, 8);
        new HudConfig(f, m1).save();
        HudManager m2 = fresh(); new HudConfig(f, m2).load();
        check(m2.module("fps").getX() == 120 && m2.module("fps").getY() == 80, "position persists");
        check(m2.module("fps").overrides().has(StyleKey.BG_COLOR) && (Integer) m2.module("fps").overrides().get(StyleKey.BG_COLOR) == 0x0000FF, "override persists as colour");
        check(!m2.module("cps").overrides().has(StyleKey.BG_COLOR), "non-overridden stays inherited");
        check(m2.module("clock").isEnabled(), "enabled flag persists");
        check(m2.module("cps").option("mode").getChoice().equals("Both"), "module option persists");
        check((Integer) m2.globalStyle().get(StyleKey.CORNER_RADIUS) == 8, "global style persists");
        check(!m2.isDirty(), "freshly loaded config is not dirty");

        m1.setShowCharacter(false); new HudConfig(f, m1).save();
        HudManager mc2 = fresh(); new HudConfig(f, mc2).load();
        check(!mc2.showCharacter(), "showCharacter persists");

        // missing + invalid + unknown
        Files.writeString(f, "{\"configVersion\":1,\"global\":{\"bgOpacity\":\"oops\",\"padding\":999,\"futureKey\":5},"
            + "\"modules\":{\"fps\":{\"x\":\"abc\",\"enabled\":\"yes\",\"style\":{\"textColor\":\"#GGGGGG\"}},"
            + "\"removedmod\":{\"enabled\":true,\"x\":7}}}");
        HudManager m3 = fresh(); HudConfig c3 = new HudConfig(f, m3); c3.load();
        check(m3.module("fps").getX() == 4, "invalid x ignored, default kept");
        check(m3.module("fps").isEnabled(), "invalid enabled ignored");
        check(!m3.module("fps").overrides().has(StyleKey.TEXT_COLOR), "invalid colour ignored");
        check((Integer) m3.globalStyle().get(StyleKey.PADDING) == 16, "oversized padding clamped");
        check(m3.module("clock") != null && !m3.module("clock").isEnabled(), "module missing from file gets defaults");
        c3.save();
        check(Files.readString(f).contains("removedmod"), "unknown module data preserved on save");

        // corrupt
        Files.writeString(f, "{ this is not json");
        HudManager m4 = fresh(); new HudConfig(f, m4).load();
        check(m4.module("fps").isEnabled() && m4.module("fps").getX() == 4, "corrupt file -> defaults, no crash");
        try (var s = Files.list(f.getParent())) { check(s.anyMatch(p -> p.toString().contains(".corrupt-")), "corrupt file backed up"); }

        // newer version
        Files.writeString(f, "{\"configVersion\":99,\"modules\":{\"fps\":{\"x\":33,\"y\":44}}}");
        HudManager m5 = fresh(); new HudConfig(f, m5).load();
        check(m5.module("fps").getX() == 33, "newer-version file still read");
        try (var s = Files.list(f.getParent())) { check(s.anyMatch(p -> p.toString().contains(".v99-")), "newer-version file backed up before rewrite"); }

        // root not an object
        Files.writeString(f, "[1,2,3]"); new HudConfig(f, fresh()).load(); check(true, "array root handled");

        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
