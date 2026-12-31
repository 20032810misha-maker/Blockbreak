package dev.nightshade.client.mixin;

import dev.nightshade.client.FreecamModule;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MouseHandler.class)
public abstract class MouseMixin {
    @Inject(method = "onMove", at = @At("HEAD"), cancellable = true)
    private void nightshade$rotateFreecam(long window, double x, double y, CallbackInfo ci) {
        if (FreecamModule.captureMouse()) {
            FreecamModule.handleMouseMove(x, y);
            ci.cancel();
        }
    }
}
