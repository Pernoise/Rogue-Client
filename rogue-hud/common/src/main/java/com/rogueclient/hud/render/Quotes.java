package com.rogueclient.hud.render;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** The launcher's quotes: the entries of quotes.json plus the same extra quotes the launcher adds in code. */
public final class Quotes {
    private Quotes() {}

    /** Identical to CenterPanel.EXTRA_QUOTES in the launcher. */
    public static final List<String> EXTRA = Arrays.asList(
            "For sight so dear can blind the soul... what use are eyes that don't make you whole?",
            "Damned by the light that shows the break, For my own imperfection's sake.",
            "Tell the storms, then, to come as they please, and tell the winds I am the man, for we've chosen to dream, to explore, to discover the breeze. A reflection of the sea brings cheer, thus shall it be, thus will it be.");

    /** Reads a JSON array of strings; a missing/broken file just yields the extra quotes. Never throws. */
    public static List<String> load(InputStream in) {
        List<String> out = new ArrayList<>();
        if (in != null) {
            try (InputStreamReader r = new InputStreamReader(in, StandardCharsets.UTF_8)) {
                List<String> fromFile = new Gson().fromJson(r, new TypeToken<List<String>>() {}.getType());
                if (fromFile != null) for (String q : fromFile) if (q != null && !q.trim().isEmpty()) out.add(q.trim());
            } catch (Exception ignored) { /* fall through to the extras */ }
        }
        out.addAll(EXTRA);
        return out;
    }
}
