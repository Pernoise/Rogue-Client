package com.rogueclient.hud.mc.mixin;

import com.rogueclient.hud.mc.TitleScreenArt;
import net.minecraft.client.gui.DrawContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces Minecraft's logo (and the "Java Edition" badge) with the Rogue Client title. The title screen may call
 * either overload, so both are handled; like every mixin here this is fail-safe (require = 0, config not required).
 */
@Mixin(targets = "net.minecraft.client.gui.LogoDrawer")
public abstract class LogoDrawerMixin {
    @Inject(method = "draw(Lnet/minecraft/client/gui/DrawContext;IF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void rogueclient$draw3(DrawContext context, int screenWidth, float alpha, CallbackInfo ci) {
        TitleScreenArt.draw(context, screenWidth, alpha);
        ci.cancel();
    }

    @Inject(method = "draw(Lnet/minecraft/client/gui/DrawContext;IFI)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void rogueclient$draw4(DrawContext context, int screenWidth, float alpha, int y, CallbackInfo ci) {
        TitleScreenArt.draw(context, screenWidth, alpha);
        ci.cancel();
    }
}
