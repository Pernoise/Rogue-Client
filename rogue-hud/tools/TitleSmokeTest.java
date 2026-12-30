import com.rogueclient.hud.render.*;
import com.rogueclient.hud.ui.UiCanvas;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Offline checks for the main-menu title: quotes, rotation, wrapping and layout. */
public class TitleSmokeTest {
    static int fails = 0;
    static void check(boolean ok, String msg) { System.out.println((ok ? "PASS  " : "FAIL  ") + msg); if (!ok) fails++; }

    static class Rec implements UiCanvas {
        List<String> fonts = new ArrayList<>(); List<Object[]> texts = new ArrayList<>(); List<String> images = new ArrayList<>(); String font = "default";
        public void fillRect(int a, int b, int c, int d, int e) {}
        public int textWidth(String s, boolean b, boolean i) { return s.length() * 6; }
        public int lineHeight() { return 9; }
        public void drawText(String s, int x, int y, int c, boolean sh, boolean b, boolean i) { texts.add(new Object[]{s, x, y, c, font, b, i}); }
        public void font(String n) { font = n; fonts.add(n); }
        public void drawImage(String n, int x, int y, int w, int h) { images.add(n + "@" + x + "," + y + "," + w); }
        public void push() {} public void translate(float x, float y) {} public void scale(float s) {} public void pop() {}
        public void clip(int a, int b, int c, int d) {} public void unclip() {}
    }

    public static void main(String[] a) throws Exception {
        // ---- quotes ----
        List<String> q = Quotes.load(Files.newInputStream(Paths.get("src/main/resources/assets/rogueclient_hud/quotes.json")));
        check(q.size() == 4 + 3 && q.containsAll(Quotes.EXTRA), "quotes.json (4) + the launcher's 3 extra quotes = " + q.size());
        check(q.stream().noneMatch(String::isBlank), "no blank quotes");
        check(Quotes.load(null).equals(Quotes.EXTRA) && Quotes.load(new ByteArrayInputStream("{ not json".getBytes())).equals(Quotes.EXTRA), "missing/broken file falls back to the extra quotes");

        // ---- rotation ----
        TitleQuote tq = new TitleQuote(q, new Random(42));
        long t = 1_000_000; String first = tq.current(t);
        boolean stable = true; for (long x = t; x < t + 25_000; x += 16) if (!tq.current(x).equals(first)) stable = false;
        check(stable, "a quote stays put while the screen is open");
        String second = tq.current(t + 31_000);
        check(!second.equals(first), "a new quote after 30 s");
        String beforeReopen = tq.current(t + 32_000), afterReopen = tq.current(t + 40_000); // 8 s gap = screen was closed
        check(!afterReopen.equals(beforeReopen), "re-opening the title screen picks a new quote");
        Set<String> seen = new HashSet<>(); String prev = ""; boolean repeat = false; long now = 5_000_000;
        for (int i = 0; i < 300; i++) { now += 3_000; String c = tq.current(now); if (c.equals(prev)) repeat = true; prev = c; seen.add(c); }
        check(!repeat && seen.size() == q.size(), "never the same quote twice in a row, and every quote gets shown (" + seen.size() + "/" + q.size() + ")");
        TitleQuote tq2 = new TitleQuote(q, new Random(1)); tq2.current(0);
        check(tq2.alpha(0) == 0f && tq2.alpha(TitleQuote.FADE_MS) == 1f && tq2.alpha(TitleQuote.ROTATE_MS - 10) < 0.1f && tq2.alpha(15_000) == 1f, "quote fades in and out around each change");
        check(new TitleQuote(List.of(), new Random()).current(0).isEmpty(), "no quotes -> empty string, no crash");

        // ---- wrapping ----
        Rec c = new Rec();
        String longest = q.stream().max(Comparator.comparingInt(String::length)).get();
        List<String> w = TextWrap.wrap(c, longest, 420, true, true, 4);
        check(w.size() <= 4 && w.stream().allMatch(l -> c.textWidth(l, true, true) <= 420), "longest quote wraps within 420 px and 4 lines (" + w.size() + " lines)");
        List<String> small = TextWrap.wrap(c, longest, 150, true, true, 4);
        check(small.size() == 4 && small.get(3).endsWith("...") && small.stream().allMatch(l -> c.textWidth(l, true, true) <= 150), "too long for the space -> ellipsis on the last line");
        List<String> shortQ = TextWrap.wrap(c, "Days do to me what they will.", 420, true, true, 4);
        check(shortQ.equals(List.of("Days do to me what they will.")), "short quote stays on one line");
        check(String.join(" ", TextWrap.wrap(c, longest, 300, true, true, 20)).equals(longest), "wrapping loses no words");
        check(TextWrap.wrap(c, "Supercalifragilisticexpialidocious", 50, false, false, 3).size() >= 1, "a single over-long word does not loop forever");

        // ---- title layout ----
        for (int sw : new int[]{534, 427, 320, 240}) {
            Rec r = new Rec(); TitleQuote qq = new TitleQuote(List.of(longest), new Random());
            TitleArt.draw(r, sw, 1f, 100_000, qq); r.texts.clear(); r.images.clear();
            TitleArt.draw(r, sw, 1f, 102_000, qq);
            int lw = Math.min(TitleArt.LOGO_W, sw - 16);
            check(r.images.equals(List.of("title@" + (sw - lw) / 2 + "," + TitleArt.TOP + "," + lw)), "sw " + sw + ": wordmark centred and fits");
            check(!r.texts.isEmpty() && r.texts.stream().allMatch(x -> x[4].equals("default") && !(Boolean) x[5] && !(Boolean) x[6]), "sw " + sw + ": quote in the plain Minecraft font");
        }
        Rec r0 = new Rec(); TitleArt.draw(r0, 400, 0f, 1, new TitleQuote(q, new Random())); check(r0.texts.isEmpty() && r0.images.isEmpty(), "nothing is drawn at alpha 0");
        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
