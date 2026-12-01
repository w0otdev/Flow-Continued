package dev.imb11.flow.mixin;

import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.render.RenderHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public class DrawContextMixin {
    @Shadow @Final private Matrix3x2fStack pose;

    @Inject(method = {
            "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZZ)V",
            "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Z)V"
    }, at = @At("HEAD"), cancellable = true)
    public void cancelTooltips(CallbackInfo ci) {
        if(FlowAPI.isInTransition() || RenderHelper.isRendering) {
            ci.cancel();
        }
    }

    // 26.3: GuiGraphicsExtractor.entity ignores pose, so skip zero-scale frames and transform PiP bounds manually
    @Inject(method = "entity", at = @At("HEAD"), cancellable = true)
    private void skipZeroScaleEntity(CallbackInfo ci) {
        if ((FlowAPI.isInTransition() || RenderHelper.isRendering) && (Math.abs(pose.m00()) < 0.01f || Math.abs(pose.m11()) < 0.01f)) {
            ci.cancel();
        }
    }

    @Redirect(method = "entity", at = @At(value = "NEW", target = "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lorg/joml/Vector3fc;Lorg/joml/Quaternionfc;Lorg/joml/Quaternionfc;IIIIFLnet/minecraft/client/gui/navigation/ScreenRectangle;)Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;"))
    private GuiEntityRenderState transformEntityBounds(EntityRenderState renderState, Vector3fc translation, Quaternionfc rotation, Quaternionfc overrideCameraAngle, int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        if (FlowAPI.isInTransition() || RenderHelper.isRendering) {
            int nx0 = Math.round(pose.m00() * x0 + pose.m20());
            int ny0 = Math.round(pose.m11() * y0 + pose.m21());
            int nx1 = Math.round(pose.m00() * x1 + pose.m20());
            int ny1 = Math.round(pose.m11() * y1 + pose.m21());
            float nScale = scale * Math.min(Math.abs(pose.m00()), Math.abs(pose.m11()));
            return new GuiEntityRenderState(renderState, translation, rotation, overrideCameraAngle, nx0, ny0, nx1, ny1, nScale, scissorArea);
        }
        return new GuiEntityRenderState(renderState, translation, rotation, overrideCameraAngle, x0, y0, x1, y1, scale, scissorArea);
    }
}
