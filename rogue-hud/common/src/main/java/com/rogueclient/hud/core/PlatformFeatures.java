package com.rogueclient.hud.core;

/**
 * What the current Minecraft platform can do. Each platform (Fabric 1.21.x, Forge 1.8.9, ...) builds one of these,
 * and the shared code adapts: unsupported modules are simply not registered, unsupported settings are hidden.
 */
public final class PlatformFeatures {
    /** Totem of Undying exists (Minecraft 1.11+). */
    public final boolean totems;
    /** The "Toggle Sprint" accessibility option exists (Minecraft 1.14+). */
    public final boolean sprintToggle;
    /** Custom fonts via resource-pack font providers (Minecraft 1.13+); without it only the vanilla font is available. */
    public final boolean customFonts;
    /** Human-readable platform name, shown in About. */
    public final String name;

    public PlatformFeatures(String name, boolean totems, boolean sprintToggle, boolean customFonts) {
        this.name = name; this.totems = totems; this.sprintToggle = sprintToggle; this.customFonts = customFonts;
    }

    /** Fabric on modern Minecraft (1.21.x / 26.x): everything is available. */
    public static PlatformFeatures modern() { return new PlatformFeatures("Fabric", true, true, true); }

    /** Forge on Minecraft 1.8.9: no totems, no toggle-sprint option, no font providers. */
    public static PlatformFeatures legacy189() { return new PlatformFeatures("Forge 1.8.9", false, false, false); }
}
