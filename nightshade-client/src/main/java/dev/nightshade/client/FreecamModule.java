package dev.nightshade.client;

import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class FreecamModule extends Module {
    private static FreecamModule instance;
    private Vec3 cameraPosition;
    private float cameraYaw;
    private float cameraPitch;
    private double lastMouseX;
    private double lastMouseY;
    private boolean hasMousePosition;
    private static final float MOUSE_SENSITIVITY = 0.15f;
    private static final double[] SPEED_PRESETS = {0.25, 0.55, 1.0, 1.5, 2.0};
    private static int speedIndex = 1;

    public FreecamModule() {
        super("Freecam", "Independent camera (WASD, mouse, Space, Shift)", Category.MOVEMENT);
        instance = this;
    }

    public static boolean isActive() {
        return instance != null && instance.enabled();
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
        cameraYaw = client.player.getYRot();
        cameraPitch = client.player.getXRot();
        hasMousePosition = false;
    }

    @Override
    protected void onDisable() {
        cameraPosition = null;
        hasMousePosition = false;
    }

    public static Optional<Vec3> cameraPosition() {
        return instance != null && instance.enabled()
                ? Optional.ofNullable(instance.cameraPosition)
                : Optional.empty();
    }

    public static float cameraYaw() {
        return instance == null ? 0.0f : instance.cameraYaw;
    }

    public static float cameraPitch() {
        return instance == null ? 0.0f : instance.cameraPitch;
    }

    /**
     * Returns true only when the Freecam consumed the mouse movement.
     * GUI movement is deliberately left to vanilla, while the stored
     * baseline is reset so closing a screen cannot snap the camera.
     */
    public static boolean handleMouseMove(double x, double y) {
        if (instance == null || !instance.enabled()) return false;

        Minecraft client = Minecraft.getInstance();
        if (client.player == null || client.level == null || client.screen != null) {
            instance.hasMousePosition = false;
            return false;
        }

        if (!instance.hasMousePosition) {
            instance.lastMouseX = x;
            instance.lastMouseY = y;
            instance.hasMousePosition = true;
            return true;
        }

        double dx = x - instance.lastMouseX;
        double dy = y - instance.lastMouseY;
        instance.lastMouseX = x;
        instance.lastMouseY = y;

        instance.cameraYaw += (float) (dx * MOUSE_SENSITIVITY);
        instance.cameraPitch = (float) Math.max(-89.0, Math.min(89.0,
                instance.cameraPitch + dy * MOUSE_SENSITIVITY));
        return true;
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

        double yaw = Math.toRadians(instance.cameraYaw);
        double dx = (-Math.sin(yaw) * forward + Math.cos(yaw) * strafe) * speed();
        double dz = ( Math.cos(yaw) * forward + Math.sin(yaw) * strafe) * speed();
        instance.cameraPosition = instance.cameraPosition.add(dx, vertical * speed(), dz);
    }
}
