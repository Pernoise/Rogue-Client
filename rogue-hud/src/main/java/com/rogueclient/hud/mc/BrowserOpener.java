package com.rogueclient.hud.mc;

import java.io.IOException;
import java.net.URI;

/** Opens a URL in the system browser using only the JDK, so it does not depend on any Minecraft API. */
final class BrowserOpener {
    private BrowserOpener() {}

    static void open(String url) {
        try {
            URI uri = URI.create(url);
            String scheme = uri.getScheme();
            if (!"https".equals(scheme) && !"http".equals(scheme)) return; // only ever open web links
            String os = System.getProperty("os.name", "").toLowerCase();
            ProcessBuilder pb;
            if (os.contains("win")) pb = new ProcessBuilder("rundll32", "url.dll,FileProtocolHandler", uri.toString());
            else if (os.contains("mac")) pb = new ProcessBuilder("open", uri.toString());
            else pb = new ProcessBuilder("xdg-open", uri.toString());
            pb.start();
        } catch (IOException | RuntimeException ignored) {
            // No browser available: nothing sensible to do from inside the game.
        }
    }
}
