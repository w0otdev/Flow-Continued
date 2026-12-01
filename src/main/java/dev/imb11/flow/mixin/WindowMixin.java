package dev.imb11.flow.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.imb11.flow.render.InventoryScaleHelper;
import dev.imb11.flow.render.RawWindowScale;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Window.class)
public class WindowMixin implements RawWindowScale {
    @Shadow private int guiScale;

    @Override
    public int flow$getRawGuiScale() {
        return this.guiScale;
    }

    @Inject(method = "getGuiScaledWidth", at = @At("HEAD"), cancellable = true)
    private void $override_gui_scaled_width(CallbackInfoReturnable<Integer> cir) {
        if (InventoryScaleHelper.isScaledExtractionActive()) {
            cir.setReturnValue(InventoryScaleHelper.getActiveScaledWidth());
        }
    }

    @Inject(method = "getGuiScaledHeight", at = @At("HEAD"), cancellable = true)
    private void $override_gui_scaled_height(CallbackInfoReturnable<Integer> cir) {
        if (InventoryScaleHelper.isScaledExtractionActive()) {
            cir.setReturnValue(InventoryScaleHelper.getActiveScaledHeight());
        }
    }

    @Inject(method = "getGuiScale", at = @At("HEAD"), cancellable = true)
    private void $override_gui_scale(CallbackInfoReturnable<Integer> cir) {
        if (InventoryScaleHelper.isScaledExtractionActive()) {
            cir.setReturnValue(Math.max(1, Math.round(InventoryScaleHelper.getActiveGuiScale())));
        }
    }
}
