package com.rogueclient.hud.modules;

import com.rogueclient.hud.core.*;
import com.rogueclient.hud.render.HudPanel;
import com.rogueclient.hud.render.HudText;
import com.rogueclient.hud.style.HudColors;
import com.rogueclient.hud.style.HudStyle;

/**
 * PvP-style keystrokes: W / A S D, optional LMB RMB (with CPS) and Space. Keys fade smoothly between idle and
 * pressed. Colours come from the shared style (background, border, text, corner radius, scale, shadow);
 * pressed colour, key size and spacing are module options.
 */
public final class KeystrokesModule extends HudModule {
    private static final String[] LABELS = {"W", "A", "S", "D"};

    private final HudOption keySize = addOption(HudOption.intRange("keySize", "Key size", 22, 14, 40));
    private final HudOption spacing = addOption(HudOption.intRange("spacing", "Spacing", 2, 0, 8));
    private final HudOption pressedColor = addOption(HudOption.color("pressedColor", "Pressed key color", 0xFFFFFF));
    private final HudOption showMouse = addOption(HudOption.bool("mouse", "Show mouse buttons", true));
    private final HudOption showCps = addOption(HudOption.bool("cps", "Show CPS on mouse buttons", true));
    private final HudOption showSpace = addOption(HudOption.bool("space", "Show space bar", true));

    private final float[] anim = new float[InputKeys.COUNT]; // 0 = idle, 1 = pressed
    private long lastMs = -1;
    private final int[] size = new int[2];

    public KeystrokesModule() {
        super("keystrokes", "Keystrokes", "Shows WASD, space and mouse buttons as you press them.", HudCategory.HUD, true, 4, 50);
    }

    @Override public boolean usesPanel() { return false; } // each key is its own panel

    @Override
    protected int[] measureContent(HudCanvas c, HudStyle s, HudContext ctx) {
        int k = keySize.getInt(), sp = spacing.getInt();
        int rows = 2 + (showMouse.getBool() ? 1 : 0);
        int h = rows * k + (rows - 1) * sp;
        if (showSpace.getBool()) h += sp + spaceH(k);
        size[0] = 3 * k + 2 * sp;
        size[1] = h;
        return size;
    }

    private static int spaceH(int k) { return Math.max(10, Math.round(k * 0.55f)); }

    @Override
    protected void drawContent(HudCanvas c, HudStyle s, HudContext ctx, int x, int y) {
        updateAnimation(ctx);
        int k = keySize.getInt(), sp = spacing.getInt();
        int total = 3 * k + 2 * sp;

        key(c, s, x + k + sp, y, k, k, InputKeys.FORWARD, "W", null);
        int ry = y + k + sp;
        key(c, s, x, ry, k, k, InputKeys.LEFT, "A", null);
        key(c, s, x + k + sp, ry, k, k, InputKeys.BACK, "S", null);
        key(c, s, x + 2 * (k + sp), ry, k, k, InputKeys.RIGHT, "D", null);
        ry += k + sp;

        if (showMouse.getBool()) {
            int w = (total - sp) / 2;
            ClickTracker t = HudManager.get().clicks();
            long now = ctx.millis();
            String l = showCps.getBool() ? t.cps(ClickTracker.LEFT, now) + " CPS" : null;
            String r = showCps.getBool() ? t.cps(ClickTracker.RIGHT, now) + " CPS" : null;
            key(c, s, x, ry, w, k, InputKeys.LMB, "LMB", l);
            key(c, s, x + w + sp, ry, total - w - sp, k, InputKeys.RMB, "RMB", r);
            ry += k + sp;
        }
        if (showSpace.getBool()) key(c, s, x, ry, total, spaceH(k), InputKeys.JUMP, null, null);
    }

    /** Moves every key's animation value toward its pressed state (about 90 ms to fully switch). */
    private void updateAnimation(HudContext ctx) {
        long now = ctx.millis();
        float dt = lastMs < 0 ? 100f : Math.min(100f, now - lastMs);
        lastMs = now;
        float step = dt / 90f;
        for (int i = 0; i < anim.length; i++) {
            boolean down = ctx.keyDown(i) || (ctx.preview() && i == InputKeys.FORWARD);
            float target = down ? 1f : 0f;
            anim[i] = anim[i] < target ? Math.min(target, anim[i] + step) : Math.max(target, anim[i] - step);
        }
    }

    private void key(HudCanvas c, HudStyle s, int x, int y, int w, int h, int idx, String label, String sub) {
        float t = anim[idx];
        int r = s.cornerRadius;
        int pressed = HudColors.argb(pressedColor.getColor(), Math.max(s.bgOpacity, 0.9f));
        int bg = s.bgEnabled ? HudFormat.lerpArgb(s.bgArgb(), pressed, t) : HudFormat.lerpArgb(0, pressed, t);

        if (s.shadowEnabled && s.shadowOpacity > 0f) HudPanel.roundRect(c, x + 1, y + 1, w, h, r, s.shadowArgb());
        if ((bg >>> 24) != 0) HudPanel.roundRect(c, x, y, w, h, r, bg);
        if (s.borderEnabled && s.borderOpacity > 0f) HudPanel.roundOutline(c, x, y, w, h, r, s.borderArgb());

        // Text switches to a dark colour on light pressed keys so it stays readable.
        int pc = pressedColor.getColor();
        float lum = (0.299f * ((pc >> 16) & 0xFF) + 0.587f * ((pc >> 8) & 0xFF) + 0.114f * (pc & 0xFF));
        int pressedText = lum > 140f ? 0xFF080404 : 0xFFFFFFFF;
        int textColor = HudFormat.lerpArgb(s.textArgb(), pressedText, t);

        if (label == null) { // space bar: a short line glyph
            int gw = Math.round(w * 0.4f);
            c.fillRect(x + (w - gw) / 2, y + h / 2, x + (w - gw) / 2 + gw, y + h / 2 + 1, textColor);
            return;
        }
        int cx = x + w / 2, cy = y + h / 2;
        if (sub == null) {
            HudText.drawCentered(c, s, label, cx, cy, s.textScale, textColor);
        } else {
            float ls = s.textScale * 0.85f, ss = s.textScale * 0.65f;
            int lh = HudText.height(c, ls), sh = HudText.height(c, ss);
            int top = cy - (lh + sh + 1) / 2;
            HudText.drawCentered(c, s, label, cx, top + lh / 2, ls, textColor);
            HudText.drawCentered(c, s, sub, cx, top + lh + 1 + sh / 2, ss, HudFormat.lerpArgb(0xFF888888, pressedText, t));
        }
    }
}
