package dev.imb11.flow.mixin;

import dev.imb11.flow.render.ScaledGuiRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(GuiRenderState.class)
public class GuiRenderStateMixin implements ScaledGuiRenderState {
    @Shadow @Final private List<?> strata;

    @Unique private int flow$scaledStart = -1;
    @Unique private int flow$scaledEnd = -1;
    @Unique private float flow$scaledGuiScale = 0.0f;
    @Unique private boolean flow$traversingScaledStratum = false;

    @Override
    public int flow$getStratumCount() {
        return this.strata.size();
    }

    @Override
    public void flow$setScaledRange(int startStratum, int endStratum, float guiScale) {
        this.flow$scaledStart = startStratum;
        this.flow$scaledEnd = endStratum;
        this.flow$scaledGuiScale = guiScale;
    }

    @Override
    public boolean flow$hasScaledRange() {
        return this.flow$scaledStart >= 0 && this.flow$scaledEnd > this.flow$scaledStart && this.flow$scaledGuiScale > 0.0f;
    }

    @Override
    public float flow$getScaledGuiScale() {
        return this.flow$scaledGuiScale;
    }

    @Override
    public boolean flow$isTraversingScaledStratum() {
        return this.flow$traversingScaledStratum;
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void $reset_scaled_range(CallbackInfo ci) {
        this.flow$scaledStart = -1;
        this.flow$scaledEnd = -1;
        this.flow$scaledGuiScale = 0.0f;
        this.flow$traversingScaledStratum = false;
    }

    @Redirect(method = "traverse(Ljava/util/function/Consumer;Lnet/minecraft/client/renderer/state/gui/GuiRenderState$TraverseRange;)V", at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
    private Object $track_scaled_stratum(List<?> list, int index) {
        this.flow$traversingScaledStratum = this.flow$hasScaledRange()
                && index >= this.flow$scaledStart
                && index < this.flow$scaledEnd;
        return list.get(index);
    }

    @Inject(method = "traverse(Ljava/util/function/Consumer;Lnet/minecraft/client/renderer/state/gui/GuiRenderState$TraverseRange;)V", at = @At("RETURN"))
    private void $clear_traversing_scaled_stratum(CallbackInfo ci) {
        this.flow$traversingScaledStratum = false;
    }
}
