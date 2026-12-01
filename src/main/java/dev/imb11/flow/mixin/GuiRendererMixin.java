package dev.imb11.flow.mixin;

import com.mojang.blaze3d.ProjectionType;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.commands.RenderPass;
import dev.imb11.flow.render.ScaledGuiRenderState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.Projection;
import net.minecraft.client.renderer.ProjectionMatrixBuffer;
import net.minecraft.client.renderer.state.WindowRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.BitSet;
import java.util.List;
import java.util.function.Supplier;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Shadow @Final private GuiRenderState renderState;
    @Shadow @Final private List<?> draws;
    @Shadow @Final private Projection guiProjection;
    @Shadow @Final private ProjectionMatrixBuffer guiProjectionMatrixBuffer;

    @Shadow
    private boolean scissorChanged(ScreenRectangle current, ScreenRectangle previous) {
        throw new AssertionError();
    }

    @Shadow
    private void executeDrawRange(Supplier<String> label, RenderTarget target, GpuBufferSlice dynamicTransforms, int start, int end) {
        throw new AssertionError();
    }

    @Unique private final Projection flow$inventoryProjection = new Projection();
    @Unique private ProjectionMatrixBuffer flow$inventoryProjectionMatrixBuffer;
    @Unique private final BitSet flow$scaledDraws = new BitSet();
    @Unique private boolean flow$previousDrawScaled = false;
    @Unique private float flow$activeScissorScale = -1.0f;

    @Inject(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/List;clear()V"))
    private void $clear_scaled_draws(CallbackInfo ci) {
        this.flow$scaledDraws.clear();
        this.flow$previousDrawScaled = false;
        this.flow$activeScissorScale = -1.0f;
    }

    @Inject(method = "close", at = @At("HEAD"))
    private void $close_inventory_projection_buffer(CallbackInfo ci) {
        if (this.flow$inventoryProjectionMatrixBuffer != null) {
            this.flow$inventoryProjectionMatrixBuffer.close();
            this.flow$inventoryProjectionMatrixBuffer = null;
        }
    }

    @ModifyVariable(method = "preparePictureInPictureState", at = @At("HEAD"), argsOnly = true)
    private int $scale_pip_resolution(int guiScale) {
        ScaledGuiRenderState scaledState = (ScaledGuiRenderState) this.renderState;
        if (scaledState.flow$isTraversingScaledStratum()) {
            return Math.max(1, Mth.ceil(scaledState.flow$getScaledGuiScale()));
        }
        return guiScale;
    }

    @Inject(method = "addElementsToMeshes", at = @At("HEAD"))
    private void $reset_previous_draw_scaled(CallbackInfo ci) {
        this.flow$previousDrawScaled = false;
    }

    @Redirect(method = "addElementToMesh", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;scissorChanged(Lnet/minecraft/client/gui/navigation/ScreenRectangle;Lnet/minecraft/client/gui/navigation/ScreenRectangle;)Z"))
    private boolean $split_scaled_draws(GuiRenderer instance, ScreenRectangle current, ScreenRectangle previous) {
        boolean scaled = ((ScaledGuiRenderState) this.renderState).flow$isTraversingScaledStratum();
        return scaled != this.flow$previousDrawScaled || this.scissorChanged(current, previous);
    }

    @Inject(method = "addElementToMesh", at = @At(value = "INVOKE", target = "Ljava/util/List;add(Ljava/lang/Object;)Z"))
    private void $record_scaled_draw(CallbackInfo ci) {
        boolean scaled = ((ScaledGuiRenderState) this.renderState).flow$isTraversingScaledStratum();
        this.flow$previousDrawScaled = scaled;
        this.flow$scaledDraws.set(this.draws.size(), scaled);
    }

    @Redirect(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;executeDrawRange(Ljava/util/function/Supplier;Lcom/mojang/blaze3d/pipeline/RenderTarget;Lcom/mojang/renderpearl/api/buffers/GpuBufferSlice;II)V"))
    private void $draw_with_per_stratum_projection(GuiRenderer instance, Supplier<String> label, RenderTarget target, GpuBufferSlice dynamicTransforms, int start, int end) {
        ScaledGuiRenderState scaledState = (ScaledGuiRenderState) this.renderState;
        int nextScaled = this.flow$scaledDraws.nextSetBit(start);
        boolean hasScaledInRange = nextScaled >= 0 && nextScaled < end;

        if (!scaledState.flow$hasScaledRange() || !hasScaledInRange) {
            this.executeDrawRange(label, target, dynamicTransforms, start, end);
            return;
        }

        WindowRenderState windowState = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState;
        float inventoryScale = scaledState.flow$getScaledGuiScale();
        if (this.flow$inventoryProjectionMatrixBuffer == null) {
            this.flow$inventoryProjectionMatrixBuffer = new ProjectionMatrixBuffer("flow_inventory_gui");
        }

        this.flow$inventoryProjection.setupOrtho(
                1000.0f,
                11000.0f,
                windowState.width / inventoryScale,
                windowState.height / inventoryScale,
                true
        );

        GpuBufferSlice vanillaProj = this.guiProjectionMatrixBuffer.getBuffer(this.guiProjection);
        GpuBufferSlice inventoryProj = this.flow$inventoryProjectionMatrixBuffer.getBuffer(this.flow$inventoryProjection);

        try {
            int cursor = start;
            while (cursor < end) {
                boolean runScaled = this.flow$scaledDraws.get(cursor);
                int runEnd = cursor + 1;
                while (runEnd < end && this.flow$scaledDraws.get(runEnd) == runScaled) {
                    runEnd++;
                }

                RenderSystem.setProjectionMatrix(runScaled ? inventoryProj : vanillaProj, ProjectionType.ORTHOGRAPHIC);
                this.flow$activeScissorScale = runScaled ? inventoryScale : -1.0f;
                this.executeDrawRange(label, target, dynamicTransforms, cursor, runEnd);
                cursor = runEnd;
            }
        } finally {
            this.flow$activeScissorScale = -1.0f;
            RenderSystem.setProjectionMatrix(vanillaProj, ProjectionType.ORTHOGRAPHIC);
        }
    }

    @Inject(method = "enableScissor", at = @At("HEAD"), cancellable = true)
    private void $enable_scaled_scissor(ScreenRectangle scissorArea, RenderPass pass, CallbackInfo ci) {
        if (this.flow$activeScissorScale <= 0.0f) {
            return;
        }

        WindowRenderState windowState = Minecraft.getInstance().gameRenderer.gameRenderState().windowRenderState;
        float scale = this.flow$activeScissorScale;
        double x0 = Math.max(0.0, scissorArea.left() * (double) scale);
        double y0 = Math.max(0.0, scissorArea.top() * (double) scale);
        double x1 = Math.min(scissorArea.right() * (double) scale, (double) windowState.width);
        double y1 = Math.min(scissorArea.bottom() * (double) scale, (double) windowState.height);

        pass.enableScissor(
                (int) x0,
                windowState.height - (int) y1,
                Math.max(0, (int) x1 - (int) x0),
                Math.max(0, (int) y1 - (int) y0)
        );
        ci.cancel();
    }
}
