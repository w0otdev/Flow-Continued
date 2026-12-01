package dev.imb11.flow.mixin;

import com.mojang.blaze3d.platform.Window;
import dev.imb11.flow.api.events.WindowResizeEvent;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftClientMixin {
    @Shadow public abstract Window getWindow();

    @Inject(method = "resizeGui", at = @At("TAIL"), cancellable = false)
    private void $window_resize_invoker(CallbackInfo ci) {
        WindowResizeEvent.EVENT.invoker().invoke(this.getWindow().getWidth(), this.getWindow().getHeight());
    }
}
