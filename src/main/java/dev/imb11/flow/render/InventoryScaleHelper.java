package dev.imb11.flow.render;

import com.mojang.blaze3d.platform.Window;
import dev.imb11.flow.config.FlowConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Helper for calculating and tracking separate GUI scaling on inventory screens.
 */
public final class InventoryScaleHelper {
    private static int scaledExtractionDepth = 0;
    private static float activeGuiScale = 0.0f;
    private static int activeScaledWidth = 0;
    private static int activeScaledHeight = 0;

    private InventoryScaleHelper() {
    }

    /**
     * Returns whether separate inventory scaling applies to the given screen.
     */
    public static boolean shouldScale(@Nullable Screen screen) {
        if (screen == null || !FlowConfig.get().enableInventoryScale) {
            return false;
        }
        if (FlowConfig.get().scaleContainers) {
            return screen instanceof AbstractContainerScreen<?>;
        }
        return screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen;
    }

    /**
     * Computes the clamped target GUI scale for inventory screens based on framebuffer size.
     */
    public static float getTargetGuiScale() {
        Window window = Minecraft.getInstance().getWindow();
        float maxSafe = Math.max(1.0f, Math.min(window.getWidth() / 160.0f, window.getHeight() / 120.0f));
        return Mth.clamp(FlowConfig.get().inventoryScale, 0.5f, maxSafe);
    }

    /**
     * Returns the underlying vanilla GUI scale stored on {@code Window}.
     */
    public static int getRawGuiScale(Window window) {
        return Math.max(1, ((RawWindowScale) (Object) window).flow$getRawGuiScale());
    }

    /**
     * Returns whether the given screen should use a different GUI scale than the vanilla window scale.
     */
    public static boolean isScaled(@Nullable Screen screen) {
        if (!shouldScale(screen)) {
            return false;
        }
        int rawScale = getRawGuiScale(Minecraft.getInstance().getWindow());
        return Math.abs(getTargetGuiScale() - rawScale) > 1.0e-4f;
    }

    /**
     * Returns the scaled logical width for the given screen, or {@code vanillaWidth} if unscaled.
     */
    public static int getScaledWidth(@Nullable Screen screen, int vanillaWidth) {
        if (!isScaled(screen)) {
            return vanillaWidth;
        }
        Window window = Minecraft.getInstance().getWindow();
        return Math.max(1, Mth.ceil(window.getWidth() / (double) getTargetGuiScale()));
    }

    /**
     * Returns the scaled logical height for the given screen, or {@code vanillaHeight} if unscaled.
     */
    public static int getScaledHeight(@Nullable Screen screen, int vanillaHeight) {
        if (!isScaled(screen)) {
            return vanillaHeight;
        }
        Window window = Minecraft.getInstance().getWindow();
        return Math.max(1, Mth.ceil(window.getHeight() / (double) getTargetGuiScale()));
    }

    /**
     * Converts a raw window X coordinate (or delta) into scaled inventory GUI coordinates.
     */
    public static double getScaledMouseX(Window window, double rawX) {
        return rawX * (window.getWidth() / (double) getTargetGuiScale()) / (double) Math.max(1, window.getScreenWidth());
    }

    /**
     * Converts a raw window Y coordinate (or delta) into scaled inventory GUI coordinates.
     */
    public static double getScaledMouseY(Window window, double rawY) {
        return rawY * (window.getHeight() / (double) getTargetGuiScale()) / (double) Math.max(1, window.getScreenHeight());
    }

    /**
     * Enters a temporary window-scale override scope for inventory init/resize/render extraction.
     */
    public static void beginScaledExtraction(float guiScale, int scaledWidth, int scaledHeight) {
        scaledExtractionDepth++;
        activeGuiScale = guiScale;
        activeScaledWidth = scaledWidth;
        activeScaledHeight = scaledHeight;
    }

    /**
     * Exits the current temporary window-scale override scope.
     */
    public static void endScaledExtraction() {
        if (scaledExtractionDepth > 0) {
            scaledExtractionDepth--;
        }
        if (scaledExtractionDepth == 0) {
            activeGuiScale = 0.0f;
            activeScaledWidth = 0;
            activeScaledHeight = 0;
        }
    }

    public static boolean isScaledExtractionActive() {
        return scaledExtractionDepth > 0;
    }

    public static float getActiveGuiScale() {
        return activeGuiScale;
    }

    public static int getActiveScaledWidth() {
        return activeScaledWidth;
    }

    public static int getActiveScaledHeight() {
        return activeScaledHeight;
    }
}
