package dev.imb11.flow.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.imb11.flow.api.events.WindowResizeEvent;
import dev.imb11.flow.render.InventoryScaleHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
    @Shadow public abstract Window getWindow();

    @Redirect(method = "resizeGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;resize(II)V"))
    private void $scale_screen_resize(Screen target, int width, int height) {
        if (InventoryScaleHelper.isScaled(target)) {
            int invW = InventoryScaleHelper.getScaledWidth(target, width);
            int invH = InventoryScaleHelper.getScaledHeight(target, height);
            InventoryScaleHelper.beginScaledExtraction(InventoryScaleHelper.getTargetGuiScale(), invW, invH);
            try {
                target.resize(invW, invH);
            } finally {
                InventoryScaleHelper.endScaledExtraction();
            }
            return;
        }
        target.resize(width, height);
    }

    @Inject(method = "resizeGui", at = @At("TAIL"), cancellable = false)
    private void $window_resize_invoker(CallbackInfo ci) {
        WindowResizeEvent.EVENT.invoker().invoke(this.getWindow().getWidth(), this.getWindow().getHeight());
    }
}
