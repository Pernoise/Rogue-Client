package com.rogueclient.hud.mc.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Removes the yellow splash text so it does not sit on top of the quote. Fail-safe, like the other mixins. */
@Mixin(targets = "net.minecraft.client.resource.SplashTextResourceSupplier")
public abstract class SplashTextMixin {
    @Inject(method = "get", at = @At("HEAD"), cancellable = true, require = 0)
    private void rogueclient$noSplash(CallbackInfoReturnable<Object> cir) {
        cir.setReturnValue(null);
    }
}
