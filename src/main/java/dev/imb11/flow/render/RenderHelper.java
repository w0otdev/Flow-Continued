package dev.imb11.flow.render;

import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.api.animation.AnimationType;
import dev.imb11.flow.api.animation.Easings;
import dev.imb11.flow.api.animation.OffsetProvider;
import dev.imb11.flow.config.FlowConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.util.Mth;

public class RenderHelper {
    // 26.3: GuiGraphicsExtractor is deferred, so replay the closing screen instead of a framebuffer
    private static AbstractContainerScreen<?> cachedScreen;
    public static float elapsed = 0f;
    public static boolean isRendering = false;
    public static boolean pushedScreenMatrix = false;

    public static void clearCachedScreen() {
        cachedScreen = null;
    }

    public static void renderOutput(GuiGraphicsExtractor context, float frameDuration) {
        if(cachedScreen == null) return;
        Minecraft client = Minecraft.getInstance();

        if (client.player == null || client.level == null || client.gui.screen() != null) {
            cachedScreen = null;
            FlowAPI.setInTransition(false);
            FlowAPI.setClosing(false);
            return;
        }

        var w = client.getWindow().getGuiScaledWidth();
        var h = client.getWindow().getGuiScaledHeight();

        if(w <= 0 || h <= 0) {
            cachedScreen = null;
            return;
        }

        elapsed += frameDuration;
        float progress = 1.0f - (elapsed / (FlowConfig.get().easeOutDuration));
        FlowAPI.setTransitionProgress(progress);

        if(progress <= 0.01f || elapsed > FlowConfig.get().easeOutDuration) {
            progress = 0f;
            FlowAPI.setInTransition(false);
            FlowAPI.setClosing(false);
            cachedScreen = null;
            return;
        }

        if (InventoryScaleHelper.isScaled(cachedScreen)) {
            float targetScale = InventoryScaleHelper.getTargetGuiScale();
            ScaledGuiRenderState scaledState = (ScaledGuiRenderState) context.guiRenderState;
            int startStratum = scaledState.flow$getStratumCount();
            InventoryScaleHelper.beginScaledExtraction(targetScale, cachedScreen.width, cachedScreen.height);
            try {
                GuiGraphicsExtractor scaledContext = new GuiGraphicsExtractor(client, context.guiRenderState, -1000, -1000);
                renderClosingFrame(scaledContext, cachedScreen.width, cachedScreen.height, progress);
            } finally {
                InventoryScaleHelper.endScaledExtraction();
                int endStratum = scaledState.flow$getStratumCount();
                scaledState.flow$setScaledRange(startStratum, endStratum, targetScale);
                context.nextStratum();
            }
            return;
        }

        renderClosingFrame(context, w, h, progress);
    }

    private static void renderClosingFrame(GuiGraphicsExtractor context, float width, float height, float progress) {
        context.nextStratum();
        float eased = Easings.easeInOutCubic.eval(progress);
        int alpha = Mth.lerpInt(eased, 0x00, 0x40);
        int RRGGBB = FlowConfig.get().bgColorTint.getRGB();
        int AARRGGBB = (alpha << 24) | (RRGGBB & 0x00FFFFFF);
        float blurIntensity = Mth.lerp(eased, 0, FlowConfig.get().bgBlurIntensity * 16);

        FlowBackgroundHelper.renderBgEffects(width, height, context, blurIntensity, AARRGGBB);

        context.nextStratum();
        context.pose().pushMatrix();
        try {
            AnimationType animationType = AnimationType.getAnimationType(true);
            OffsetProvider provider = animationType.calculateOffset(width, height, progress, true);
            provider.apply(context.pose());

            isRendering = true;
            FabricLoader.getInstance().getObjectShare().put("flow:is_caching_screen", true);
            cachedScreen.extractBackground(context, -1000, -1000, 0f);
            context.nextStratum();
            cachedScreen.extractRenderState(context, -1000, -1000, 0f);
        } finally {
            isRendering = false;
            FabricLoader.getInstance().getObjectShare().put("flow:is_caching_screen", false);
            context.pose().popMatrix();
        }
    }

    public static void cacheScreen(AbstractContainerScreen<?> screenToCache) {
        cachedScreen = screenToCache;
    }
}
