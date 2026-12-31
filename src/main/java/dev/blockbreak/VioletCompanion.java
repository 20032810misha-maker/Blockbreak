package dev.blockbreak;

import net.minecraft.core.particles.ParticleTypes;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.orbit.EventHandler;

/**
 * Client-side Violet companion prototype. The current renderer uses a small
 * articulated voxel mannequin made from Meteor's world-space box renderer.
 * It does not spawn or modify server entities.
 */
public class VioletCompanion extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Boolean> follow = sg.add(new BoolSetting.Builder()
        .name("follow").description("Keep the companion beside the local player.")
        .defaultValue(true).build());

    private final Setting<Boolean> sitting = sg.add(new BoolSetting.Builder()
        .name("sit").description("Pause the companion's visual position.")
        .defaultValue(false).build());

    private final Setting<Double> radius = sg.add(new DoubleSetting.Builder()
        .name("orbit-radius").description("Distance from the player.")
        .defaultValue(0.85).min(0.25).max(2.5).sliderMin(0.25).sliderMax(2.5)
        .visible(follow::get).build());

    private final Setting<Double> height = sg.add(new DoubleSetting.Builder()
        .name("height").description("Vertical offset from the player's feet.")
        .defaultValue(0.65).min(0.1).max(2.5).sliderMin(0.1).sliderMax(2.5).build());

    private final Setting<Integer> particles = sg.add(new IntSetting.Builder()
        .name("particles-per-tick").description("Amount of violet particles emitted each tick.")
        .defaultValue(1).min(0).max(4).sliderMin(0).sliderMax(4).build());

    private double companionX;
    private double companionY;
    private double companionZ;
    private double angle;
    private double walkPhase;

    private static final Color HAIR = new Color(24, 17, 35, 235);
    private static final Color HAIR_GLOW = new Color(177, 62, 255, 240);
    private static final Color CLOTH = new Color(35, 28, 45, 235);
    private static final Color CLOTH_GLOW = new Color(133, 54, 215, 240);
    private static final Color SKIN = new Color(225, 190, 190, 235);
    private static final Color SKIN_GLOW = new Color(255, 130, 220, 245);
    private static final Color EYE = new Color(205, 105, 255, 255);

    public VioletCompanion() {
        super(BlockBreakAddon.CATEGORY, "violet-companion",
            "A tiny gothic voxel companion that follows or sits beside you.");
    }

    @Override
    public void onActivate() {
        if (mc.player == null) return;
        companionX = mc.player.getX() + radius.get();
        companionY = mc.player.getY() + height.get();
        companionZ = mc.player.getZ();
        angle = 0;
        walkPhase = 0;
    }

    @Override
    public void onDeactivate() {
        // The companion is rendered client-side and leaves no world state behind.
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        if (follow.get() && !sitting.get()) {
            angle += 0.075;
            double targetX = mc.player.getX() + Math.cos(angle) * radius.get();
            double targetZ = mc.player.getZ() + Math.sin(angle) * radius.get();
            double targetY = mc.player.getY() + height.get();
            double dx = targetX - companionX;
            double dy = targetY - companionY;
            double dz = targetZ - companionZ;

            if (dx * dx + dy * dy + dz * dz > 64.0) {
                companionX = targetX;
                companionY = targetY;
                companionZ = targetZ;
            } else {
                companionX += dx * 0.28;
                companionY += dy * 0.28;
                companionZ += dz * 0.28;
            }

            if (dx * dx + dz * dz > 0.0004) walkPhase += 0.22;
        }

        int particleCount = particles.get();
        for (int i = 0; i < particleCount; i++) {
            double phase = angle + i * Math.PI * 2.0 / Math.max(1, particleCount);
            double x = companionX + Math.cos(phase) * 0.12;
            double z = companionZ + Math.sin(phase) * 0.12;
            mc.level.addParticle(ParticleTypes.PORTAL, x, companionY, z,
                Math.cos(phase) * 0.012, 0.018, Math.sin(phase) * 0.012);
        }
        mc.level.addParticle(ParticleTypes.END_ROD, companionX, companionY + 0.08, companionZ,
            0.0, 0.012, 0.0);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null) return;

        double bob = sitting.get() ? 0.0 : Math.sin(walkPhase * 2.0) * 0.025;
        double x = companionX;
        double y = companionY - 0.55 + bob;
        double z = companionZ;
        double legSwing = sitting.get() ? 0.0 : Math.sin(walkPhase) * 0.035;

        // Hair silhouette and head.
        part(event, x - 0.16, y + 0.78, z - 0.13, x + 0.16, y + 1.12, z + 0.13, HAIR, HAIR_GLOW);
        part(event, x - 0.125, y + 0.80, z - 0.145, x + 0.125, y + 1.04, z + 0.145, SKIN, SKIN_GLOW);
        part(event, x - 0.15, y + 0.93, z - 0.16, x + 0.15, y + 1.13, z - 0.08, HAIR, HAIR_GLOW);
        // Two purple fringe strands.
        part(event, x - 0.115, y + 0.88, z - 0.17, x - 0.065, y + 1.08, z - 0.12, HAIR_GLOW, HAIR_GLOW);
        part(event, x + 0.065, y + 0.86, z - 0.17, x + 0.115, y + 1.06, z - 0.12, HAIR_GLOW, HAIR_GLOW);
        // Eyes on the front face.
        part(event, x - 0.075, y + 0.925, z - 0.151, x - 0.035, y + 0.955, z - 0.145, EYE, EYE);
        part(event, x + 0.035, y + 0.925, z - 0.151, x + 0.075, y + 0.955, z - 0.145, EYE, EYE);

        // Oversized black sweater, sleeves and a small violet heart accent.
        part(event, x - 0.19, y + 0.43, z - 0.105, x + 0.19, y + 0.82, z + 0.105, CLOTH, CLOTH_GLOW);
        part(event, x - 0.29, y + 0.47, z - 0.09, x - 0.17, y + 0.78, z + 0.09, HAIR, CLOTH_GLOW);
        part(event, x + 0.17, y + 0.47, z - 0.09, x + 0.29, y + 0.78, z + 0.09, HAIR, CLOTH_GLOW);
        part(event, x - 0.035, y + 0.66, z - 0.112, x + 0.035, y + 0.72, z - 0.105, HAIR_GLOW, HAIR_GLOW);

        // Shorts and separated legs with a subtle alternating gait.
        part(event, x - 0.16, y + 0.32, z - 0.095, x + 0.16, y + 0.46, z + 0.095, CLOTH, CLOTH_GLOW);
        part(event, x - 0.135 - legSwing, y + 0.04, z - 0.075, x - 0.025 - legSwing, y + 0.34, z + 0.075, HAIR, CLOTH_GLOW);
        part(event, x + 0.025 + legSwing, y + 0.04, z - 0.075, x + 0.135 + legSwing, y + 0.34, z + 0.075, HAIR, CLOTH_GLOW);
    }

    private void part(Render3DEvent event, double x1, double y1, double z1,
                      double x2, double y2, double z2, Color fill, Color outline) {
        event.renderer.box(x1, y1, z1, x2, y2, z2, fill, outline, ShapeMode.Both, 0);
    }
}
