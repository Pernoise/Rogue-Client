package com.rogueclient.hud.mc;

import com.rogueclient.hud.style.HudFonts;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/**
 * The single place that attaches a custom font to text. Minecraft changed how a Style references fonts
 * (Identifier -> StyleSpriteSource in 1.21.9+), so if a future version breaks this, only this file changes.
 */
final class FontCompat {
    private static final StyleSpriteSource LAUNCHER = new StyleSpriteSource.Font(Identifier.of("rogueclient_hud", "launcher"));
    private static final StyleSpriteSource TITLE = new StyleSpriteSource.Font(Identifier.of("rogueclient_hud", "title"));
    private static final StyleSpriteSource LAUNCHER_BOLD = new StyleSpriteSource.Font(Identifier.of("rogueclient_hud", "launcher_bold"));

    private FontCompat() {}

    static Text style(Text text, String fontName, boolean bold, boolean italic) {
        if (HudFonts.TITLE.equals(fontName)) { // display font: no synthetic bold, optional italic
            Style t = Style.EMPTY.withFont(TITLE);
            if (italic) t = t.withItalic(true);
            return text.copy().setStyle(t);
        }
        boolean launcher = HudFonts.LAUNCHER.equals(fontName);
        if (!launcher && !bold && !italic) return text;
        Style st = Style.EMPTY;
        if (launcher) {
            // The launcher font ships a real bold face, so use it instead of Minecraft's smeared "fake bold".
            st = st.withFont(bold ? LAUNCHER_BOLD : LAUNCHER);
        } else {
            st = st.withBold(bold);
        }
        if (italic) st = st.withItalic(true);
        return text.copy().setStyle(st);
    }
}
