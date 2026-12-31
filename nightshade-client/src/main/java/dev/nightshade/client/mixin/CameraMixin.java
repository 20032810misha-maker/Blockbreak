package dev.nightshade.client.mixin;

import dev.nightshade.client.FreecamModule;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow
    protected abstract void setPosition(double x, double y, double z);

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void nightshade$moveDetachedCamera(Level level, Entity entity,
                                                boolean thirdPerson, boolean inverseView,
                                                float tickProgress, CallbackInfo ci) {
        FreecamModule.cameraPosition().ifPresent(position -> {
            setPosition(position.x, position.y, position.z);
            setRotation(FreecamModule.cameraYaw(), FreecamModule.cameraPitch());
        });
    }
}
