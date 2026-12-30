package com.rogueclient.hud.ui;

/** Version strings supplied by the platform layer. */
public final class MenuInfo {
    private final String hudVersion, minecraftVersion;

    public MenuInfo(String hudVersion, String minecraftVersion) { this.hudVersion = hudVersion; this.minecraftVersion = minecraftVersion; }

    public String hudVersion() { return hudVersion; }
    public String minecraftVersion() { return minecraftVersion; }
}
