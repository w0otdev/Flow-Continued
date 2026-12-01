package dev.imb11.flow.mixin;

import dev.imb11.flow.api.FlowAPI;
import dev.imb11.flow.render.RenderHelper;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.object.banner.BannerFlagModel;
import net.minecraft.client.model.object.book.BookModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBannerResultRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiBookModelRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiEntityRenderState;
import net.minecraft.client.renderer.state.gui.pip.GuiSkinRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.joml.Matrix3x2fStack;
import org.joml.Quaternionfc;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GuiGraphicsExtractor.class)
public class DrawContextMixin {
    @Shadow @Final private Matrix3x2fStack pose;

    @Unique
    private boolean shouldTransformPose() {
        return FlowAPI.isInTransition() || RenderHelper.isRendering;
    }

    @Unique
    private int transformX(int x) {
        return Math.round(this.pose.m00() * x + this.pose.m20());
    }

    @Unique
    private int transformY(int y) {
        return Math.round(this.pose.m11() * y + this.pose.m21());
    }

    @Unique
    private float transformedScale(float scale) {
        return scale * Math.min(Math.abs(this.pose.m00()), Math.abs(this.pose.m11()));
    }

    @Unique
    private boolean isInvalidPipRect(int x0, int y0, int x1, int y1) {
        if (!shouldTransformPose()) {
            return false;
        }
        if (Math.abs(this.pose.m00()) < 0.01f || Math.abs(this.pose.m11()) < 0.01f) {
            return true;
        }
        return transformX(x1) <= transformX(x0) || transformY(y1) <= transformY(y0);
    }

    @Inject(method = {
            "setTooltipForNextFrameInternal(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;ZZ)V",
            "tooltip(Lnet/minecraft/client/gui/Font;Ljava/util/List;IILnet/minecraft/client/gui/screens/inventory/tooltip/ClientTooltipPositioner;Lnet/minecraft/resources/Identifier;Z)V"
    }, at = @At("HEAD"), cancellable = true)
    public void cancelTooltips(CallbackInfo ci) {
        if(FlowAPI.isInTransition() || RenderHelper.isRendering) {
            ci.cancel();
        }
    }

    // 26.3: GuiGraphicsExtractor PiP methods ignore pose, so skip degenerate frames and transform PiP bounds manually
    @Inject(method = "entity", at = @At("HEAD"), cancellable = true)
    private void skipInvalidEntity(EntityRenderState renderState, float scale, Vector3fc translation, Quaternionfc rotation, Quaternionfc overrideCameraAngle, int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (isInvalidPipRect(x0, y0, x1, y1)) {
            ci.cancel();
        }
    }

    @Redirect(method = "entity", at = @At(value = "NEW", target = "(Lnet/minecraft/client/renderer/entity/state/EntityRenderState;Lorg/joml/Vector3fc;Lorg/joml/Quaternionfc;Lorg/joml/Quaternionfc;IIIIFLnet/minecraft/client/gui/navigation/ScreenRectangle;)Lnet/minecraft/client/renderer/state/gui/pip/GuiEntityRenderState;"))
    private GuiEntityRenderState transformEntityBounds(EntityRenderState renderState, Vector3fc translation, Quaternionfc rotation, Quaternionfc overrideCameraAngle, int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        if (shouldTransformPose()) {
            return new GuiEntityRenderState(renderState, translation, rotation, overrideCameraAngle, transformX(x0), transformY(y0), transformX(x1), transformY(y1), transformedScale(scale), scissorArea);
        }
        return new GuiEntityRenderState(renderState, translation, rotation, overrideCameraAngle, x0, y0, x1, y1, scale, scissorArea);
    }

    @Inject(method = "skin", at = @At("HEAD"), cancellable = true)
    private void skipInvalidSkin(Model.Simple playerModel, Identifier texture, float scale, float rotationX, float rotationY, float pivotY, int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (isInvalidPipRect(x0, y0, x1, y1)) {
            ci.cancel();
        }
    }

    @Redirect(method = "skin", at = @At(value = "NEW", target = "(Lnet/minecraft/client/model/Model$Simple;Lnet/minecraft/resources/Identifier;FFFIIIIFLnet/minecraft/client/gui/navigation/ScreenRectangle;)Lnet/minecraft/client/renderer/state/gui/pip/GuiSkinRenderState;"))
    private GuiSkinRenderState transformSkinBounds(Model.Simple playerModel, Identifier texture, float rotationX, float rotationY, float pivotY, int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        if (shouldTransformPose()) {
            return new GuiSkinRenderState(playerModel, texture, rotationX, rotationY, pivotY, transformX(x0), transformY(y0), transformX(x1), transformY(y1), transformedScale(scale), scissorArea);
        }
        return new GuiSkinRenderState(playerModel, texture, rotationX, rotationY, pivotY, x0, y0, x1, y1, scale, scissorArea);
    }

    @Inject(method = "book", at = @At("HEAD"), cancellable = true)
    private void skipInvalidBook(BookModel bookModel, Identifier texture, float scale, float open, float flip, int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (isInvalidPipRect(x0, y0, x1, y1)) {
            ci.cancel();
        }
    }

    @Redirect(method = "book", at = @At(value = "NEW", target = "(Lnet/minecraft/client/model/object/book/BookModel;Lnet/minecraft/resources/Identifier;FFIIIIFLnet/minecraft/client/gui/navigation/ScreenRectangle;)Lnet/minecraft/client/renderer/state/gui/pip/GuiBookModelRenderState;"))
    private GuiBookModelRenderState transformBookBounds(BookModel bookModel, Identifier texture, float open, float flip, int x0, int y0, int x1, int y1, float scale, ScreenRectangle scissorArea) {
        if (shouldTransformPose()) {
            return new GuiBookModelRenderState(bookModel, texture, open, flip, transformX(x0), transformY(y0), transformX(x1), transformY(y1), transformedScale(scale), scissorArea);
        }
        return new GuiBookModelRenderState(bookModel, texture, open, flip, x0, y0, x1, y1, scale, scissorArea);
    }

    @Inject(method = "bannerPattern", at = @At("HEAD"), cancellable = true)
    private void skipInvalidBanner(BannerFlagModel flag, DyeColor baseColor, BannerPatternLayers resultBannerPatterns, int x0, int y0, int x1, int y1, CallbackInfo ci) {
        if (isInvalidPipRect(x0, y0, x1, y1)) {
            ci.cancel();
        }
    }

    @Redirect(method = "bannerPattern", at = @At(value = "NEW", target = "(Lnet/minecraft/client/model/object/banner/BannerFlagModel;Lnet/minecraft/world/item/DyeColor;Lnet/minecraft/world/level/block/entity/BannerPatternLayers;IIIILnet/minecraft/client/gui/navigation/ScreenRectangle;)Lnet/minecraft/client/renderer/state/gui/pip/GuiBannerResultRenderState;"))
    private GuiBannerResultRenderState transformBannerBounds(BannerFlagModel flag, DyeColor baseColor, BannerPatternLayers resultBannerPatterns, int x0, int y0, int x1, int y1, ScreenRectangle scissorArea) {
        if (shouldTransformPose()) {
            return new GuiBannerResultRenderState(flag, baseColor, resultBannerPatterns, transformX(x0), transformY(y0), transformX(x1), transformY(y1), scissorArea);
        }
        return new GuiBannerResultRenderState(flag, baseColor, resultBannerPatterns, x0, y0, x1, y1, scissorArea);
    }
}
