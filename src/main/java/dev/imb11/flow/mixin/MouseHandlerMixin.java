package dev.imb11.flow.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.imb11.flow.render.InventoryScaleHelper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(MouseHandler.class)
public class MouseHandlerMixin {
    @Shadow @Final private Minecraft minecraft;
    @Shadow private double xpos;
    @Shadow private double ypos;

    @Redirect(method = {"onButton", "onScroll", "handleAccumulatedMovement"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;)D"))
    private double $scale_mouse_x(MouseHandler instance, Window window) {
        if (InventoryScaleHelper.isScaled(this.minecraft.gui.screen())) {
            return InventoryScaleHelper.getScaledMouseX(window, this.xpos);
        }
        return instance.getScaledXPos(window);
    }

    @Redirect(method = {"onButton", "onScroll", "handleAccumulatedMovement"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledYPos(Lcom/mojang/blaze3d/platform/Window;)D"))
    private double $scale_mouse_y(MouseHandler instance, Window window) {
        if (InventoryScaleHelper.isScaled(this.minecraft.gui.screen())) {
            return InventoryScaleHelper.getScaledMouseY(window, this.ypos);
        }
        return instance.getScaledYPos(window);
    }

    @Redirect(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledXPos(Lcom/mojang/blaze3d/platform/Window;D)D"))
    private double $scale_mouse_drag_dx(Window window, double deltaX) {
        if (InventoryScaleHelper.isScaled(this.minecraft.gui.screen())) {
            return InventoryScaleHelper.getScaledMouseX(window, deltaX);
        }
        return MouseHandler.getScaledXPos(window, deltaX);
    }

    @Redirect(method = "handleAccumulatedMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;getScaledYPos(Lcom/mojang/blaze3d/platform/Window;D)D"))
    private double $scale_mouse_drag_dy(Window window, double deltaY) {
        if (InventoryScaleHelper.isScaled(this.minecraft.gui.screen())) {
            return InventoryScaleHelper.getScaledMouseY(window, deltaY);
        }
        return MouseHandler.getScaledYPos(window, deltaY);
    }
}
