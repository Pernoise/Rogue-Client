package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.style.HudStyle;

public final class CoordinatesModule extends TextHudModule {
    private final HudOption layout = addOption(HudOption.choice("layout", "Layout", "Stacked", "Stacked", "Single line"));
    private final HudOption decimals = addOption(HudOption.intRange("decimals", "Decimals", 0, 0, 2));
    private long lastKey = Long.MIN_VALUE;
    private String lastLayout = "";
    private String cached = "";

    public CoordinatesModule() {
        super("coordinates", "Coordinates", "Shows your X, Y and Z position.", HudCategory.INFORMATION, false, 62, 114);
    }

    @Override
    protected String text(HudContext ctx) {
        int d = decimals.getInt();
        double scale = Math.pow(10, d);
        long qx = Math.round(ctx.x() * scale), qy = Math.round(ctx.y() * scale), qz = Math.round(ctx.z() * scale);
        String lay = layout.getChoice();
        long key = qx * 31 * 31 + qy * 31 + qz + d * 7919L;
        // Only re-format when the displayed numbers (or the options) change.
        if (key != lastKey || !lay.equals(lastLayout)) {
            lastKey = key; lastLayout = lay;
            String x = fmt(qx / scale, d), y = fmt(qy / scale, d), z = fmt(qz / scale, d);
            cached = lay.equals("Stacked") ? "X: " + x + "\nY: " + y + "\nZ: " + z : x + ", " + y + ", " + z;
        }
        return cached;
    }

    private static String fmt(double v, int d) { return d == 0 ? Long.toString(Math.round(v)) : String.format("%." + d + "f", v); }
}
