package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.HudCategory;
import com.rogueclient.hud.core.HudContext;
import com.rogueclient.hud.core.HudOption;
import com.rogueclient.hud.core.TextHudModule;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public final class ClockModule extends TextHudModule {
    private static final DateTimeFormatter H24 = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter H24S = DateTimeFormatter.ofPattern("HH:mm:ss");
    private static final DateTimeFormatter H12 = DateTimeFormatter.ofPattern("h:mm a");
    private static final DateTimeFormatter H12S = DateTimeFormatter.ofPattern("h:mm:ss a");

    private final HudOption use24h = addOption(HudOption.bool("use24h", "24-hour clock", true));
    private final HudOption seconds = addOption(HudOption.bool("seconds", "Show seconds", false));
    private long lastSecond = -1;
    private boolean last24, lastSec;
    private String cached = "";

    public ClockModule() {
        super("clock", "Clock", "Shows your local system time.", HudCategory.INFORMATION, false, 4, 48);
    }

    @Override
    protected String text(HudContext ctx) {
        long sec = ctx.millis() / 1000;
        boolean h24 = use24h.getBool(), s = seconds.getBool();
        // Reformat once per second at most (and only when an option changed).
        if (sec != lastSecond || h24 != last24 || s != lastSec) {
            lastSecond = sec; last24 = h24; lastSec = s;
            DateTimeFormatter f = h24 ? (s ? H24S : H24) : (s ? H12S : H12);
            cached = LocalTime.now().format(f);
        }
        return cached;
    }
}
