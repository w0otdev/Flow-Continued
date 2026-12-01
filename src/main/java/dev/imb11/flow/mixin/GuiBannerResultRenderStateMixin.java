package dev.imb11.flow.mixin;

import net.minecraft.client.renderer.state.gui.pip.GuiBannerResultRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiBannerResultRenderState.class)
public class GuiBannerResultRenderStateMixin {
    @Shadow @Final private int x0;
    @Shadow @Final private int x1;

    @Inject(method = "scale", at = @At("HEAD"), cancellable = true)
    private void $scale_banner_preview(CallbackInfoReturnable<Float> cir) {
        int width = this.x1 - this.x0;
        if (width > 0 && width != 20) {
            cir.setReturnValue(16.0f * (width / 20.0f));
        }
    }
}
