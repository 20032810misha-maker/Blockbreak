package dev.nightshade.client.mixin;

import dev.nightshade.client.FreecamModule;
import net.minecraft.client.player.ClientInput;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import net.minecraft.world.phys.Vec2;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientInput.class)
public abstract class ClientInputMixin {
    @Shadow
    public Input keyPresses;

    @Inject(method = "getMoveVector", at = @At("HEAD"), cancellable = true)
    private void nightshade$stopPlayerMovement(CallbackInfoReturnable<Vec2> cir) {
        if (FreecamModule.isActive()) {
            cir.setReturnValue(Vec2.ZERO);
        }
    }

    @Inject(method = "hasForwardImpulse", at = @At("HEAD"), cancellable = true)
    private void nightshade$stopForwardImpulse(CallbackInfoReturnable<Boolean> cir) {
        if (FreecamModule.isActive()) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "makeJump", at = @At("HEAD"), cancellable = true)
    private void nightshade$stopPlayerJump(CallbackInfo ci) {
        if (FreecamModule.isActive()) {
            ci.cancel();
        }
    }

    @Mixin(KeyboardInput.class)
    public abstract static class KeyboardInputMixin {
        @Shadow
        public Input keyPresses;

        @Inject(method = "tick", at = @At("TAIL"))
        private void nightshade$clearPlayerInput(CallbackInfo ci) {
            if (FreecamModule.isActive()) {
                keyPresses = new Input(false, false, false, false, false, false, false);
            }
        }
    }
}
