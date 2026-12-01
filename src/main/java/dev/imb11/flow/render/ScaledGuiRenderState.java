package dev.imb11.flow.render;

/**
 * Duck interface implemented on {@code GuiRenderState} to track inventory-scaled strata ranges.
 */
public interface ScaledGuiRenderState {
    int flow$getStratumCount();

    void flow$setScaledRange(int startStratum, int endStratum, float guiScale);

    boolean flow$hasScaledRange();

    float flow$getScaledGuiScale();

    boolean flow$isTraversingScaledStratum();
}
