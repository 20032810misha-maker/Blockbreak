package dev.nightshade.client;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class FreecamModule extends Module {
    private static FreecamModule instance;
    private Vec3 cameraPosition;
    private static final double[] SPEED_PRESETS = {0.25, 0.55, 1.0, 1.5, 2.0};
    private static int speedIndex = 1;

    public FreecamModule() {
        super("Freecam", "Detach camera from player (WASD, Space, Shift)", Category.MOVEMENT);
        instance = this;
    }

    public static double speed() {
        return SPEED_PRESETS[speedIndex];
    }

    public static void cycleSpeed() {
        speedIndex = (speedIndex + 1) % SPEED_PRESETS.length;
    }

    @Override
    protected void onEnable() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) {
            setEnabled(false);
            return;
        }
        cameraPosition = client.player.getEyePosition();
    }

    @Override
    protected void onDisable() {
        cameraPosition = null;
    }

    public static Optional<Vec3> cameraPosition() {
        return instance != null && instance.enabled()
                ? Optional.ofNullable(instance.cameraPosition)
                : Optional.empty();
    }

    public static void tick(Minecraft client) {
        if (instance == null || !instance.enabled()) return;
        if (client.player == null || client.level == null) {
            instance.setEnabled(false);
            return;
        }

        double forward = (client.options.keyUp.isDown() ? 1.0 : 0.0)
                - (client.options.keyDown.isDown() ? 1.0 : 0.0);
        double strafe = (client.options.keyRight.isDown() ? 1.0 : 0.0)
                - (client.options.keyLeft.isDown() ? 1.0 : 0.0);
        double vertical = (client.options.keyJump.isDown() ? 1.0 : 0.0)
                - (client.options.keyShift.isDown() ? 1.0 : 0.0);

        double length = Math.sqrt(forward * forward + strafe * strafe + vertical * vertical);
        if (length == 0.0) return;

        forward /= length;
        strafe /= length;
        vertical /= length;

        double yaw = Math.toRadians(client.player.getYRot());
        double dx = (-Math.sin(yaw) * forward + Math.cos(yaw) * strafe) * speed();
        double dz = ( Math.cos(yaw) * forward + Math.sin(yaw) * strafe) * speed();
        instance.cameraPosition = instance.cameraPosition.add(dx, vertical * speed(), dz);
    }
}
