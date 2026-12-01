package dev.imb11.flow.mixin;

import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.config.FlowConfig;
import dev.imb11.flow.render.RenderHelper;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
    @Shadow @Nullable private Screen screen;

    @Inject(method = "setScreen", at = @At("HEAD"), cancellable = false)
    private void $set_screen(Screen screen, CallbackInfo ci) {
        if (screen != null && FlowAPI.isClosing()) {
            RenderHelper.clearCachedScreen();
            FlowAPI.setClosing(false);
            FlowAPI.setInTransition(false);
        }

        if(screen instanceof AbstractContainerScreen &&
                this.screen instanceof AbstractContainerScreen &&
                !(screen instanceof CreativeModeInventoryScreen) &&
                !FlowAPI.DISABLE_TEMPORARILY &&
                FlowConfig.get().disableCrossInventoryAnimations) {
            FlowAPI.toggleTemporaryDisable();
        }
    }
}
