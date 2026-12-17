package com.rogueclient.hud.style;

/** Colour helpers. Colours are stored as 0xRRGGBB ints; alpha is always a separate opacity setting. */
public final class HudColors {
    private HudColors() {}

    /** Parses "#RRGGBB" / "RRGGBB" / "#RGB". Returns null when invalid. */
    public static Integer parse(String s) {
        if (s == null) return null;
        String h = s.trim();
        if (h.startsWith("#")) h = h.substring(1);
        try {
            if (h.length() == 3) {
                h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2);
            }
            if (h.length() != 6) return null;
            return Integer.parseInt(h, 16);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    public static String toHex(int rgb) {
        return String.format("#%06X", rgb & 0xFFFFFF);
    }

    /** Combines an RGB colour with an opacity (0..1) into ARGB. */
    public static int argb(int rgb, float opacity) {
        int a = Math.round(Math.max(0f, Math.min(1f, opacity)) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }
}
