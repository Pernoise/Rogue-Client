package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class MemoryModule extends TextHudModule {
    private final HudOption format = addOption(HudOption.choice("format", "Format", "Used / Max", "Used / Max", "Percent", "Used"));
    private long nextUpdate;
    private String lastFormat = "";
    private String cached = "";

    public MemoryModule() {
        super("memory", "Memory", "Shows the game's RAM usage.", HudCategory.PERFORMANCE, false, 62, 48);
    }

    @Override
    protected String text(HudContext ctx) {
        long now = ctx.millis();
        String f = format.getChoice();
        // RAM usage changes slowly: refresh twice a second, not every frame.
        if (now >= nextUpdate || !f.equals(lastFormat)) {
            nextUpdate = now + 500; lastFormat = f;
            Runtime rt = Runtime.getRuntime();
            long max = rt.maxMemory(), used = rt.totalMemory() - rt.freeMemory();
            cached = switch (f) {
                case "Percent" -> "Mem: " + (max > 0 ? Math.round(used * 100f / max) : 0) + "%";
                case "Used" -> "Mem: " + mb(used);
                default -> "Mem: " + mb(used) + " / " + mb(max);
            };
        }
        return cached;
    }

    private static String mb(long bytes) {
        double m = bytes / (1024.0 * 1024.0);
        return m >= 1024 ? String.format("%.1f GB", m / 1024.0) : Math.round(m) + " MB";
    }
}
