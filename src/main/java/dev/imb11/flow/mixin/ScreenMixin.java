package dev.imb11.flow.mixin;

import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.api.animation.AnimationType;
import dev.imb11.flow.api.animation.Easings;
import dev.imb11.flow.api.animation.OffsetProvider;
import dev.imb11.flow.config.FlowConfig;
import dev.imb11.flow.render.FlowBackgroundHelper;
import dev.imb11.flow.render.RenderHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.awt.*;

@Mixin(AbstractContainerScreen.class)
public abstract class ScreenMixin extends Screen {
    @Unique
    private float elapsed = 0f;

    protected ScreenMixin(Component title) {
        super(title);
    }

    @Unique
    public boolean temp_disableEaseIn = false;

    @Inject(method = "init", at = @At("HEAD"), cancellable = false)
    private void $mark_open_animation(CallbackInfo ci) {
        FlowAPI.setInTransition(true);
        if(FlowAPI.DISABLE_TEMPORARILY) {
            temp_disableEaseIn = true;
            boolean inCreative = ((Object) this) instanceof InventoryScreen;
            if (!(inCreative && this.minecraft.player != null && this.minecraft.player.hasInfiniteMaterials())) {
                FlowAPI.toggleTemporaryDisable();
            }
        }
    }

    @Inject(method = "onClose", at = @At("HEAD"))
    private void $mark_exit_animation(CallbackInfo ci) {
        if(isDisabledScreen() || FlowConfig.get().disableEaseOut) return;

        FlowAPI.setInTransition(true);
        FlowAPI.setClosing(true);
        RenderHelper.elapsed = 0f;
        RenderHelper.cacheScreen((AbstractContainerScreen<?>) (Object) this);
    }

    @Unique
    public boolean isDisabledScreen() {
        String className = this.getClass().getName();
        return FlowConfig.get().disabledScreens.contains(className);
    }

    @Override
    public void extractTransparentBackground(GuiGraphicsExtractor context) {
        if(RenderHelper.isRendering || FlowBackgroundHelper.shouldSkipRender()) {
            if(!RenderHelper.isRendering) {
                super.extractTransparentBackground(context);
            }
            return;
        }
        assert this.minecraft != null;

        if (isDisabledScreen() || (FlowConfig.get().disableEaseIn)) {
            FlowBackgroundHelper.renderStaticBg(this, context);
            return;
        }

        float progress = (elapsed / FlowConfig.get().easeInDuration);
        float eased = Easings.easeInOutCubic.eval(progress);

        if (temp_disableEaseIn) {
            eased = 1.0f;
        }

        Color bgColorTint = FlowConfig.get().bgColorTint;
        int alpha = Mth.lerpInt(eased, 0x00, bgColorTint.getAlpha());
        int RRGGBB = FlowConfig.get().bgColorTint.getRGB();
        int AARRGGBB = (alpha << 24) | (RRGGBB & 0x00FFFFFF);
        float blurIntensity = Mth.lerp(eased, 0, FlowConfig.get().bgBlurIntensity * 16);

        FlowBackgroundHelper.renderBgEffects(this.width, this.height, context, blurIntensity, AARRGGBB);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor context, int mouseX, int mouseY, float delta) {
        if (RenderHelper.isRendering || RenderHelper.pushedScreenMatrix) {
            return;
        }

        elapsed += Minecraft.getInstance().getDeltaTracker().getRealtimeDeltaTicks() / 25;

        var totalTime = FlowConfig.get().easeInDuration;

        if (elapsed > totalTime) elapsed = totalTime;

        float progress = (elapsed / totalTime);

        FlowAPI.setTransitionProgress(progress);
        FlowAPI.setClosing(false);

        if(progress == 1.0f) {
            FlowAPI.setInTransition(false);
        }

        super.extractBackground(context, mouseX, mouseY, delta);

        // 26.3: push offset matrix after screen background so container panel and contents animate together
        context.pose().pushMatrix();
        RenderHelper.pushedScreenMatrix = true;

        if (!((FlowConfig.get().disableEaseIn || isDisabledScreen() || temp_disableEaseIn) && !FlowAPI.isClosing())) {
            AnimationType animationType = AnimationType.getAnimationType(false);
            OffsetProvider provider = animationType.calculateOffset(this.width, this.height, progress, false);
            provider.apply(context.pose());
        }
    }
}
