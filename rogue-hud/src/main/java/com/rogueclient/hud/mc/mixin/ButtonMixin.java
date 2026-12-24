package com.rogueclient.hud.mc.mixin;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.client.gui.widget.PressableWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Replaces the vanilla button sprite with the launcher's button style. The label is still drawn by vanilla. */
@Mixin(PressableWidget.class)
public abstract class ButtonMixin {
    @Inject(method = "drawButton", at = @At("HEAD"), cancellable = true, require = 0)
    private void rogueclient$launcherButton(DrawContext context, CallbackInfo ci) {
        ClickableWidget w = (ClickableWidget) (Object) this;
        boolean hot = w.active && w.isSelected(); // hovered or keyboard-focused
        int fill = !w.active ? 0x1A1A1A : hot ? 0x161616 : 0x0F0F0F;
        int border = hot ? 0x3A3A3A : 0x1A1A1A; // lighter than the launcher so hover is visible in game
        int alpha = Math.round(0.88f * w.getAlpha() * 255) << 24;
        int x = w.getX(), y = w.getY(), width = w.getWidth(), height = w.getHeight();

        rogueclient$rounded(context, x, y, width, height, alpha | border);
        rogueclient$rounded(context, x + 1, y + 1, width - 2, height - 2, alpha | fill);
        ci.cancel();
    }

    /** A rectangle with stepped corners, drawn without overlapping fills. */
    private static void rogueclient$rounded(DrawContext c, int x, int y, int w, int h, int argb) {
        c.fill(x + 3, y, x + w - 3, y + 1, argb);
        c.fill(x + 1, y + 1, x + w - 1, y + 3, argb);
        c.fill(x, y + 3, x + w, y + h - 3, argb);
        c.fill(x + 1, y + h - 3, x + w - 1, y + h - 1, argb);
        c.fill(x + 3, y + h - 1, x + w - 3, y + h, argb);
    }
}
