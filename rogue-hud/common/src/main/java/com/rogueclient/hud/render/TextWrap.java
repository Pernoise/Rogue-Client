package com.rogueclient.hud.render;

import com.rogueclient.hud.core.HudCanvas;

import java.util.ArrayList;
import java.util.List;

/** Greedy word wrap using the canvas's own measurements (so it matches whatever font is selected). */
public final class TextWrap {
    private TextWrap() {}

    /** Wraps to maxW pixels and at most maxLines lines (the last line is ellipsised if text remains). */
    public static List<String> wrap(HudCanvas c, String text, int maxW, boolean bold, boolean italic, int maxLines) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        String[] words = text.trim().split("\\s+");
        for (int i = 0; i < words.length; i++) {
            String w = words[i];
            String trial = line.length() == 0 ? w : line + " " + w;
            if (c.textWidth(trial, bold, italic) <= maxW || line.length() == 0) { line.setLength(0); line.append(trial); continue; }
            lines.add(line.toString());
            line.setLength(0); line.append(w);
            if (lines.size() == maxLines - 1) { // last allowed line: take everything that is left and ellipsise to fit
                StringBuilder rest = new StringBuilder(w);
                for (int j = i + 1; j < words.length; j++) rest.append(' ').append(words[j]);
                String r = rest.toString();
                if (c.textWidth(r, bold, italic) <= maxW) { lines.add(r); return lines; }
                while (r.length() > 1 && c.textWidth(r + "...", bold, italic) > maxW) r = r.substring(0, r.length() - 1);
                lines.add(r.replaceAll("\\s+$", "") + "...");
                return lines;
            }
        }
        if (line.length() > 0) lines.add(line.toString());
        return lines;
    }
}
