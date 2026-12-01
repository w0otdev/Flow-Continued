package dev.imb11.flow.render;

import dev.imb11.flow.Flow;
import dev.imb11.flow.config.FlowConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

import java.awt.*;

public class FlowBackgroundHelper {
    public static boolean shouldSkipRender() {
        return Flow.areBackgroundModsPresent() || FlowConfig.get().disableAllBackgroundModifications;
    }
    public static void renderStaticBg(Screen screen, GuiGraphicsExtractor context) {
        if(shouldSkipRender()) return;

        Color color = FlowConfig.get().bgColorTint;
        int AARRGGBB = (color.getAlpha() << 24) | (color.getRGB() & 0x00FFFFFF);
        renderBgEffects(screen.width, screen.height, context, FlowConfig.get().bgBlurIntensity * 16, AARRGGBB);
    }

    public static void renderBgEffects(float width, float height, GuiGraphicsExtractor context, float blurIntensity, int color) {
        if(shouldSkipRender()) return;

        if(!FlowConfig.get().disableBgBlur) {
            int radius = Math.round(blurIntensity);
            if (radius >= 1) {
                // 26.3: vanilla blur post-effect reads MenuBlurRadius from optionsRenderState
                Minecraft.getInstance().gameRenderer.gameRenderState().optionsRenderState.menuBackgroundBlurriness = radius;
                context.blurBeforeThisStratum();
            }
        }

        if(!FlowConfig.get().disableBgTint) {
            context.fill(0, 0, (int) width, (int) height, color);
        }
    }
}
