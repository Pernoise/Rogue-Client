package com.rogueclient.hud.core;

/** Small pure formatting / maths helpers shared by modules. */
public final class HudFormat {
    private HudFormat() {}

    private static final String[] ROMAN = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};

    public static String roman(int n) { return n >= 0 && n < ROMAN.length ? ROMAN[n] : Integer.toString(n); }

    /** mm:ss; "**:**" for infinite effects (same convention as vanilla). */
    public static String time(int ticks, boolean infinite) {
        if (infinite) return "**:**";
        int s = Math.max(0, ticks) / 20;
        return (s / 60) + ":" + (s % 60 < 10 ? "0" : "") + (s % 60);
    }

    /** Minecraft yaw: 0 = south (+Z), 90 = west (-X), 180 = north (-Z), 270 = east (+X). */
    public static String direction(float yaw, boolean eightWay, boolean full) {
        float y = ((yaw % 360f) + 360f) % 360f;
        if (eightWay) {
            int i = Math.round(y / 45f) % 8;
            String[] shortN = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};
            String[] fullN = {"South", "Southwest", "West", "Northwest", "North", "Northeast", "East", "Southeast"};
            return (full ? fullN : shortN)[i];
        }
        int i = Math.round(y / 90f) % 4;
        String[] shortN = {"S", "W", "N", "E"};
        String[] fullN = {"South", "West", "North", "East"};
        return (full ? fullN : shortN)[i];
    }

    /** The signed axis a direction points along, shown next to the name. */
    public static String axis(float yaw) {
        int i = Math.round((((yaw % 360f) + 360f) % 360f) / 90f) % 4;
        return new String[]{"+Z", "-X", "-Z", "+X"}[i];
    }

    /** Vanilla's durability colour ramp: hue 0 (red) at empty to 1/3 (green) at full. Returns 0xRRGGBB. */
    public static int durabilityColor(float fraction) {
        float h = Math.max(0f, Math.min(1f, fraction)) / 3f;
        float f = h * 6f - (float) Math.floor(h * 6f);
        int i = (int) Math.floor(h * 6f) % 6;
        float q = 1f - f, t = f;
        float r, g, b;
        switch (i) { case 0 -> { r = 1; g = t; b = 0; } case 1 -> { r = q; g = 1; b = 0; } default -> { r = 0; g = 1; b = t; } }
        return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
    }

    public static int lerpArgb(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int out = 0;
        for (int sh = 24; sh >= 0; sh -= 8) {
            int ca = (a >>> sh) & 0xFF, cb = (b >>> sh) & 0xFF;
            out |= (Math.round(ca + (cb - ca) * t) & 0xFF) << sh;
        }
        return out;
    }
}
