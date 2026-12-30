package com.rogueclient.hud.mc.mixin;

import com.rogueclient.hud.mc.TitleBackground;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the rotating panorama cube with the Rogue background. Deliberately fail-safe: the mixin config is
 * "required": false and the injection uses require = 0, so if a Minecraft version changes this method the game
 * still starts normally and simply keeps the vanilla panorama.
 */
@Mixin(targets = "net.minecraft.client.gui.RotatingCubeMapRenderer")
public abstract class TitleBackgroundMixin {
    @Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void rogueclient$render(DrawContext context, int width, int height, boolean rotate, CallbackInfo ci) {
        TitleBackground.draw(context, width, height);
        ci.cancel();
    }
}
