package dev.nightshade.client.mixin;

import dev.nightshade.client.FreecamModule;
import net.minecraft.client.player.KeyboardInput;
import net.minecraft.world.entity.player.Input;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyboardInput.class)
public abstract class KeyboardInputMixin {
    @Shadow
    public Input keyPresses;

    @Inject(method = "tick", at = @At("TAIL"))
    private void nightshade$clearPlayerInput(CallbackInfo ci) {
        if (FreecamModule.isActive()) {
            keyPresses = new Input(false, false, false, false, false, false, false);
        }
    }
}
