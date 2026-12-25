package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.HudManager;
import com.rogueclient.hud.core.PlatformFeatures;

/**
 * The one list of modules every platform registers, in menu order. Platforms call this instead of keeping
 * their own list, so a new module is added in exactly one place; features a platform lacks are skipped here.
 */
public final class HudModules {
    private HudModules() {}

    public static void registerAll(HudManager hud, PlatformFeatures f) {
        hud.setFeatures(f);
        hud.register(new FpsModule());
        hud.register(new CpsModule());
        hud.register(new KeystrokesModule());
        hud.register(new ArmorStatusModule());
        hud.register(new PotionEffectsModule());
        hud.register(new ClockModule());
        hud.register(new PingModule());
        hud.register(new CoordinatesModule());
        hud.register(new DirectionModule());
        if (f.sprintToggle) hud.register(new SprintModule());
        hud.register(new ReachModule());
        hud.register(new ComboModule());
        hud.register(new HitCounterModule());
        if (f.totems) hud.register(new TotemCounterModule());
        hud.register(new MemoryModule());
        hud.register(new CrosshairModule());
    }
}
