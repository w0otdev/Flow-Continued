package dev.imb11.flow.api.animation;

import dev.imb11.flow.config.FlowConfig;
import net.minecraft.util.Mth;
import org.joml.Matrix3x2fStack;

public enum AnimationType {
    slideUp(false, 0f, 1f),
    slideDown(false, 0f, -1f),
    slideLeft(false, -1f, 0f),
    slideRight(false, 1f, 0f),
    expandMiddleLeft(true, -1f, 0.5f),
    expandMiddleRight(true, 1f, 0.5f),
    expandMiddleCenter(true, 0.5f, 0.5f),
    expandTopLeft(true, -1f, -1f),
    expandTopRight(true, 1f, -1f),
    expandTopCenter(true, 0.5f, -1f),
    expandBottomLeft(true, -1f, 1f),
    expandBottomRight(true, 1f, 1f),
    expandBottomCenter(true, 0.5f, 1f);

    private final boolean scales;
    private final float xFactor;
    private final float yFactor;

    AnimationType(boolean scales, float xFactor, float yFactor) {
        this.scales = scales;
        this.xFactor = xFactor;
        this.yFactor = yFactor;
    }

    /**
     * Calculate the offset for the animation.
     * @param width The width of the screen.
     * @param height The height of the screen.
     * @param progress The progress of the animation.
     * @param isClosing Is the animation closing.
     * @return The offset provider.
     */
    public OffsetProvider calculateOffset(float width, float height, float progress, boolean isClosing) {
        FlowConfig config = FlowConfig.get();
        return this.calculateOffset(width, height, progress, isClosing ? config.easeOutType : config.easeInType);
    }

    /**
     * Calculate the offset for the animation.
     * @param width The width of the screen.
     * @param height The height of the screen.
     * @param progress The progress of the animation.
     * @param easing The easing of the animation.
     * @return The offset provider.
     */
    public OffsetProvider calculateOffset(float width, float height, float progress, Easings easing) {
        float eased = easing.eval(progress);
        float tx = xFactor == 0f ? 0f : Mth.lerp(eased, width * xFactor, 0f);
        float ty = yFactor == 0f ? 0f : Mth.lerp(eased, height * yFactor, 0f);

        if (!scales) {
            return new OffsetProvider(tx, ty, 0f, false, true);
        }

        float scale = Mth.lerp(eased, 0f, 1f);
        OffsetProvider provider = new OffsetProvider(scale, scale, 1f, true, true);
        provider.setOverridenTranslation(tx, ty, 0f);
        return provider;
    }

    /**
     * Apply the animation offset directly to a matrix stack without allocating an {@link OffsetProvider}.
     */
    public void applyOffset(Matrix3x2fStack matrices, float width, float height, float progress, boolean isClosing) {
        FlowConfig config = FlowConfig.get();
        this.applyOffset(matrices, width, height, progress, isClosing ? config.easeOutType : config.easeInType);
    }

    /**
     * Apply the animation offset directly to a matrix stack without allocating an {@link OffsetProvider}.
     */
    // Applies transform directly to avoid per-frame OffsetProvider allocation on the render path.
    public void applyOffset(Matrix3x2fStack matrices, float width, float height, float progress, Easings easing) {
        float eased = easing.eval(progress);
        float tx = xFactor == 0f ? 0f : Mth.lerp(eased, width * xFactor, 0f);
        float ty = yFactor == 0f ? 0f : Mth.lerp(eased, height * yFactor, 0f);
        matrices.translate(tx, ty);

        if (scales) {
            float scale = Mth.lerp(eased, 0f, 1f);
            matrices.scale(scale, scale);
        }
    }

    /**
     * Get the animation type for the screen from config depending on the situation.
     * @param isClosing Is the animation closing.
     * @return The animation type.
     */
    public static AnimationType getAnimationType(boolean isClosing) {
        FlowConfig config = FlowConfig.get();
        return isClosing ? config.easeOutAnimationType : config.easeInAnimationType;
    }
}
