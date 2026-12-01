package dev.imb11.flow.mixin;

import net.minecraft.client.gui.render.pip.GuiBookModelRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GuiBookModelRenderer.class)
public class GuiBookModelRendererMixin {
    @Inject(method = "getTranslateY", at = @At("HEAD"), cancellable = true)
    private void $scale_book_translate_y(int height, int guiScale, CallbackInfoReturnable<Float> cir) {
        if (height != 31 * guiScale) {
            cir.setReturnValue(height * (17.0f / 31.0f));
        }
    }
}
