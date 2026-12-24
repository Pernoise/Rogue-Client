package com.rogueclient.hud.mc;

import com.rogueclient.hud.render.Quotes;
import com.rogueclient.hud.render.TitleArt;
import com.rogueclient.hud.render.TitleQuote;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.io.InputStream;
import java.util.Random;

/** Draws the Rogue Client title (replacing Minecraft's logo) with the random quote underneath. */
public final class TitleScreenArt {
    private static final McCanvas CANVAS = new McCanvas();
    private static TitleQuote quote;

    private TitleScreenArt() {}

    private static TitleQuote quote() {
        if (quote == null) {
            InputStream in = TitleScreenArt.class.getResourceAsStream("/assets/rogueclient_hud/quotes.json");
            quote = new TitleQuote(Quotes.load(in), new Random());
        }
        return quote;
    }

    public static void draw(DrawContext ctx, int screenWidth, float alpha) {
        CANVAS.begin(ctx, MinecraftClient.getInstance().textRenderer);
        try {
            TitleArt.draw(CANVAS, screenWidth, alpha, System.currentTimeMillis(), quote());
        } finally {
            CANVAS.end();
        }
    }
}
