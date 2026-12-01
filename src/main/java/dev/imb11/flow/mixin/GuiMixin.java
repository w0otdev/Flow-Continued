package dev.imb11.flow.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.platform.cursor.CursorType;
import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.config.FlowConfig;
import dev.imb11.flow.render.InventoryScaleHelper;
import dev.imb11.flow.render.RenderHelper;
import dev.imb11.flow.render.ScaledGuiRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public class GuiMixin {
    @Shadow @Final private Minecraft minecraft;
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

    @Redirect(method = "setScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;init(II)V"))
    private void $scale_screen_init(Screen target, int width, int height) {
        if (InventoryScaleHelper.isScaled(target)) {
            int invW = InventoryScaleHelper.getScaledWidth(target, width);
            int invH = InventoryScaleHelper.getScaledHeight(target, height);
            InventoryScaleHelper.beginScaledExtraction(InventoryScaleHelper.getTargetGuiScale(), invW, invH);
            try {
                target.init(invW, invH);
            } finally {
                InventoryScaleHelper.endScaledExtraction();
            }
            return;
        }
        target.init(width, height);
    }

    @Redirect(method = "extractRenderState", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderStateWithTooltipAndSubtitles(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
    private void $scale_screen_mouse_on_render(Screen target, GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        if (InventoryScaleHelper.isScaled(target)) {
            Window window = this.minecraft.getWindow();
            float targetScale = InventoryScaleHelper.getTargetGuiScale();
            int invW = InventoryScaleHelper.getScaledWidth(target, window.getGuiScaledWidth());
            int invH = InventoryScaleHelper.getScaledHeight(target, window.getGuiScaledHeight());
            int scaledMouseX = (int) InventoryScaleHelper.getScaledMouseX(window, this.minecraft.mouseHandler.xpos());
            int scaledMouseY = (int) InventoryScaleHelper.getScaledMouseY(window, this.minecraft.mouseHandler.ypos());

            ScaledGuiRenderState scaledState = (ScaledGuiRenderState) graphics.guiRenderState;
            int startStratum = scaledState.flow$getStratumCount();
            InventoryScaleHelper.beginScaledExtraction(targetScale, invW, invH);
            try {
                GuiGraphicsExtractor screenGraphics = new GuiGraphicsExtractor(this.minecraft, graphics.guiRenderState, scaledMouseX, scaledMouseY);
                target.extractRenderStateWithTooltipAndSubtitles(screenGraphics, scaledMouseX, scaledMouseY, partialTick);
                CursorType pendingCursor = ((GuiGraphicsExtractorAccessor) screenGraphics).flow$getPendingCursor();
                if (pendingCursor != CursorType.DEFAULT) {
                    graphics.requestCursor(pendingCursor);
                }
            } finally {
                InventoryScaleHelper.endScaledExtraction();
                int endStratum = scaledState.flow$getStratumCount();
                scaledState.flow$setScaledRange(startStratum, endStratum, targetScale);
                graphics.nextStratum();
            }
            return;
        }
        target.extractRenderStateWithTooltipAndSubtitles(graphics, mouseX, mouseY, partialTick);
    }
}
