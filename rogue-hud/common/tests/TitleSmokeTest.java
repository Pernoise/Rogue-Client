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
        List<String> q = Quotes.load(Files.newInputStream(Paths.get("common/src/main/resources/assets/rogueclient_hud/quotes.json")));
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
            TitleArt.draw(r, sw, 300, 1f, 100_000, qq); TitleArt.draw(r, sw, 300, 1f, 101_000, qq); r.texts.clear(); r.images.clear(); r.fonts.clear();
            TitleArt.draw(r, sw, 300, 1f, 102_000, qq);
            Object[] title = r.texts.get(0);
            check(title[0].equals("Rogue Client") && title[4].equals("title") && (Boolean) title[5], "sw " + sw + ": title drawn in the title font, bold");
            int tw = "Rogue Client".length() * 6, total = TitleArt.ICON + TitleArt.GAP + tw;
            int expectX = (sw - total) / 2 + TitleArt.ICON + TitleArt.GAP;
            check((Integer) title[1] == expectX && r.images.get(0).startsWith("logo@" + (sw - total) / 2 + ","), "sw " + sw + ": icon + title centred as one block");
            boolean quotesOk = true; int lines = 0;
            for (Object[] tx : r.texts) if (tx[4].equals("launcher")) { lines++; int lw = ((String) tx[0]).length() * 6; if (lw > Math.min(420, sw - 40) || (Integer) tx[1] < 0 || (Integer) tx[1] + lw > sw || !(Boolean) tx[5] || !(Boolean) tx[6]) quotesOk = false; }
            check(quotesOk && lines >= 1 && lines <= 4, "sw " + sw + ": quote is italic bold, on screen, within width (" + lines + " lines)");
            check(r.fonts.get(0).equals("title") && r.fonts.get(r.fonts.size() - 1).equals("default"), "sw " + sw + ": fonts switched title -> launcher -> default");
        }
        // title placement: centred above the buttons, stable, and the whole block stays above them
        boolean ok = true;
        for (int sh : new int[]{169, 225, 270, 300, 360, 540, 1080}) {
            int top = TitleArt.top(sh), btn = TitleArt.buttonTop(sh);
            if (top < TitleArt.MIN_TOP) ok = false;
            if (sh >= 225 && top + TitleArt.CAP + 10 + 4 * 11 > btn) ok = false;   // even a 4-line quote clears the first button
        }
        check(ok, "title block is lowered into the space above the buttons and clears them on every screen height");
        check(TitleArt.top(300) > 14 && TitleArt.top(300) < TitleArt.buttonTop(300) / 2, "title sits lower than before but still in the upper half (top=" + TitleArt.top(300) + ")");
        Rec r0 = new Rec(); TitleArt.draw(r0, 400, 300, 0f, 1, new TitleQuote(q, new Random())); check(r0.texts.isEmpty() && r0.images.isEmpty(), "nothing is drawn at alpha 0 (screen fade-in)");
        Rec rh = new Rec(); TitleArt.draw(rh, 400, 300, 0.4f, 1, new TitleQuote(q, new Random())); check(rh.images.isEmpty() && !rh.texts.isEmpty(), "during the fade-in the text fades but the (untintable) icon waits");
        Rec rf = new Rec(); TitleArt.draw(rf, 400, 300, 1f, 1, new TitleQuote(q, new Random())); int titleBottom = TitleArt.top(300) + TitleArt.CAP;
        check(rf.texts.stream().filter(x -> x[4].equals("launcher")).allMatch(x -> (Integer) x[2] > titleBottom), "quote sits below the title");
        System.out.println(fails == 0 ? "\nALL PASSED" : "\n" + fails + " FAILED"); System.exit(fails == 0 ? 0 : 1);
    }
}
