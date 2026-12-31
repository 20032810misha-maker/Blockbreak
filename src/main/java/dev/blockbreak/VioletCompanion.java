package dev.blockbreak;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.phys.AABB;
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

public class VioletCompanion extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Boolean> follow = sg.add(new BoolSetting.Builder()
        .name("follow").description("Keep Violet beside the local player.")
        .defaultValue(true).build());
    private final Setting<Boolean> sitting = sg.add(new BoolSetting.Builder()
        .name("sit").description("Pause Violet's visual position and use a seated pose.")
        .defaultValue(false).build());
    private final Setting<Boolean> particlesEnabled = sg.add(new BoolSetting.Builder()
        .name("particles").description("Draw the violet particle aura.")
        .defaultValue(true).build());
    private final Setting<Boolean> showModel = sg.add(new BoolSetting.Builder()
        .name("show-model").description("Render Violet's model.")
        .defaultValue(true).build());
    private final Setting<Boolean> avoidBlocks = sg.add(new BoolSetting.Builder()
        .name("avoid-blocks").description("Choose orbit positions with enough free space.")
        .defaultValue(true).build());
    private final Setting<Boolean> autoTeleport = sg.add(new BoolSetting.Builder()
        .name("auto-teleport").description("Snap Violet back when she gets too far away.")
        .defaultValue(true).build());
    private final Setting<Boolean> dance = sg.add(new BoolSetting.Builder()
        .name("dance").description("Use a playful idle dance instead of the regular idle pose.")
        .defaultValue(false).build());
    private final Setting<Double> radius = sg.add(new DoubleSetting.Builder()
        .name("orbit-radius").description("Distance from the player.")
        .defaultValue(0.85).min(0.25).max(2.5).sliderMin(0.25).sliderMax(2.5)
        .visible(follow::get).build());
    private final Setting<Double> height = sg.add(new DoubleSetting.Builder()
        .name("height").description("Vertical offset from the player's feet.")
        .defaultValue(0.65).min(0.1).max(2.5).sliderMin(0.1).sliderMax(2.5).build());
    private final Setting<Double> followSpeed = sg.add(new DoubleSetting.Builder()
        .name("follow-speed").description("How quickly Violet catches up with the player.")
        .defaultValue(0.28).min(0.05).max(1.0).sliderMin(0.05).sliderMax(1.0)
        .visible(follow::get).build());
    private final Setting<Double> modelScale = sg.add(new DoubleSetting.Builder()
        .name("model-scale").description("Scale of Violet's voxel model.")
        .defaultValue(1.0).min(0.5).max(2.0).sliderMin(0.5).sliderMax(2.0).build());
    private final Setting<Integer> particles = sg.add(new IntSetting.Builder()
        .name("particles-per-tick").description("Amount of violet particles emitted each tick.")
        .defaultValue(1).min(0).max(4).sliderMin(0).sliderMax(4)
        .visible(particlesEnabled::get).build());

    private double companionX, companionY, companionZ, angle, walkPhase, idlePhase, headTurnPhase;
    private double anchorX, anchorY, anchorZ;
    private double modelYaw;
    private double renderedYaw;

    private static final Color HAIR = new Color(24, 17, 35, 235);
    private static final Color HAIR_GLOW = new Color(177, 62, 255, 240);
    private static final Color CLOTH = new Color(35, 28, 45, 235);
    private static final Color CLOTH_GLOW = new Color(133, 54, 215, 240);
    private static final Color SKIN = new Color(225, 190, 190, 235);
    private static final Color SKIN_GLOW = new Color(255, 130, 220, 245);
    private static final Color EYE = new Color(205, 105, 255, 255);
    private static final Color METAL = new Color(190, 170, 215, 255);
    private static final Color STOCKING = new Color(54, 43, 72, 245);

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
        idlePhase = 0;
        headTurnPhase = 0;
        renderedYaw = Math.toRadians(mc.player.getYRot());
        modelYaw = renderedYaw;
    }

    @Override
    public void onDeactivate() {
        // Client-side renderer only. No entity or world state is retained.
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null) return;

        if (follow.get() && !sitting.get()) {
            angle += 0.075;
            double targetX = mc.player.getX() + Math.cos(angle) * radius.get();
            double targetZ = mc.player.getZ() + Math.sin(angle) * radius.get();
            double targetY = mc.player.getY() + height.get();

            // Probe nearby orbit points and reject positions intersecting solid world geometry.
            if (avoidBlocks.get() && !hasRoom(targetX, targetY - 0.55, targetZ)) {
                boolean found = false;
                for (int step = 1; step <= 8; step++) {
                    double probeAngle = angle + step * Math.PI / 4.0;
                    double probeX = mc.player.getX() + Math.cos(probeAngle) * radius.get();
                    double probeZ = mc.player.getZ() + Math.sin(probeAngle) * radius.get();
                    if (hasRoom(probeX, targetY - 0.55, probeZ)) {
                        targetX = probeX;
                        targetZ = probeZ;
                        found = true;
                        break;
                    }
                }
                if (!found) {
                    targetX = companionX;
                    targetZ = companionZ;
                }
            }

            double dx = targetX - companionX;
            double dy = targetY - companionY;
            double dz = targetZ - companionZ;

            if (autoTeleport.get() && dx * dx + dy * dy + dz * dz > 64.0) {
                companionX = targetX;
                companionY = targetY;
                companionZ = targetZ;
            } else {
                double speed = followSpeed.get();
                companionX += dx * speed;
                companionY += dy * speed;
                companionZ += dz * speed;
            }
            if (dx * dx + dz * dz > 0.0004) walkPhase += 0.22;
            else {
                idlePhase += 0.055;
                headTurnPhase += 0.025;
            }
        } else {
            idlePhase += 0.055;
            headTurnPhase += 0.025;
        }

        if (particlesEnabled.get()) {
            int count = particles.get();
            for (int i = 0; i < count; i++) {
                double phase = angle + i * Math.PI * 2.0 / Math.max(1, count);
                double px = companionX + Math.cos(phase) * 0.12;
                double pz = companionZ + Math.sin(phase) * 0.12;
                mc.level.addParticle(ParticleTypes.PORTAL, px, companionY, pz,
                    Math.cos(phase) * 0.012, 0.018, Math.sin(phase) * 0.012);
            }
            mc.level.addParticle(ParticleTypes.END_ROD, companionX, companionY + 0.08, companionZ,
                0.0, 0.012, 0.0);
        }
    }

    private boolean hasRoom(double x, double feetY, double z) {
        AABB bounds = new AABB(x - 0.17, feetY, z - 0.17, x + 0.17, feetY + 1.12, z + 0.17);
        return mc.level.noCollision(bounds);
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.player == null || mc.level == null || !showModel.get()) return;

        boolean isSitting = sitting.get();
        double idleBreath = Math.sin(idlePhase) * 0.012;
        double danceBob = dance.get() && !isSitting ? Math.abs(Math.sin(idlePhase * 1.8)) * 0.045 : 0.0;
        double playerJump = Math.max(0.0, Math.min(0.12, mc.player.getDeltaMovement().y * 0.12));
        double bob = (isSitting ? idleBreath : Math.sin(walkPhase * 2.0) * 0.025 + idleBreath) + danceBob + playerJump;
        double x = companionX;
        double y = companionY - 0.55 + bob;
        double z = companionZ;
        double swing = isSitting ? 0.0 : Math.sin(walkPhase + (dance.get() ? idlePhase * 0.8 : 0.0)) * (dance.get() ? 0.055 : 0.035);
        double armSwing = isSitting ? 0.0 : Math.sin(walkPhase + Math.PI + (dance.get() ? idlePhase : 0.0)) * (dance.get() ? 0.075 : 0.045);
        double hairSway = Math.sin(walkPhase * 0.7 + idlePhase * 0.35) * 0.014;
        double shoulderSway = isSitting ? Math.sin(idlePhase * 0.65) * 0.008 : Math.sin(idlePhase * 0.65) * 0.004;
        double headTilt = Math.sin(headTurnPhase) * 0.008;
        double blinkWave = Math.abs((idlePhase % 5.0) - 2.5);
        double blink = Math.max(0.0, 1.0 - blinkWave / 0.12);
        double eyeHeight = 0.03 - blink * 0.022;
        double forearmSwing = isSitting ? 0.0 : Math.sin(walkPhase + Math.PI * 0.65) * 0.055;
        anchorX = x;
        anchorY = y;
        anchorZ = z;
        double targetYaw = Math.toRadians(mc.player.getYRot());
        double yawDelta = Math.atan2(Math.sin(targetYaw - renderedYaw), Math.cos(targetYaw - renderedYaw));
        renderedYaw += yawDelta * 0.18;
        modelYaw = renderedYaw;

        // Long rear hair, side locks, face and violet fringe.
        part(event, x - 0.17 + headTilt, y + 0.73, z + 0.07, x + 0.17 + headTilt, y + 1.12, z + 0.17, HAIR, HAIR_GLOW);
        part(event, x - 0.16 + hairSway * 0.45, y + 0.48, z + 0.10, x - 0.09 + hairSway * 0.45, y + 0.88, z + 0.17, HAIR, HAIR_GLOW);
        part(event, x + 0.09 - hairSway * 0.45, y + 0.48, z + 0.10, x + 0.16 - hairSway * 0.45, y + 0.88, z + 0.17, HAIR, HAIR_GLOW);
        // Layered rear locks break up the single-block silhouette.
        part(event, x - 0.145 + hairSway, y + 0.52, z + 0.145, x - 0.075 + hairSway, y + 0.91, z + 0.205, HAIR, HAIR_GLOW);
        part(event, x + 0.075 - hairSway, y + 0.52, z + 0.145, x + 0.145 - hairSway, y + 0.91, z + 0.205, HAIR, HAIR_GLOW);
        part(event, x - 0.13 + hairSway * 0.7, y + 0.50, z + 0.195, x - 0.085 + hairSway * 0.7, y + 0.82, z + 0.235, HAIR_GLOW, HAIR_GLOW);
        part(event, x + 0.085 - hairSway * 0.7, y + 0.50, z + 0.195, x + 0.13 - hairSway * 0.7, y + 0.82, z + 0.235, HAIR_GLOW, HAIR_GLOW);
        part(event, x - 0.125 + headTilt, y + 0.80, z - 0.145, x + 0.125 + headTilt, y + 1.04, z + 0.145, SKIN, SKIN_GLOW);
        part(event, x - 0.16 + headTilt, y + 0.93, z - 0.16, x + 0.16 + headTilt, y + 1.13, z - 0.08, HAIR, HAIR_GLOW);
        part(event, x - 0.115 + hairSway, y + 0.86, z - 0.17, x - 0.065 + hairSway, y + 1.08, z - 0.12, HAIR_GLOW, HAIR_GLOW);
        part(event, x + 0.065 - hairSway, y + 0.84, z - 0.17, x + 0.115 - hairSway, y + 1.06, z - 0.12, HAIR_GLOW, HAIR_GLOW);
        part(event, x - 0.075 + headTilt, y + 0.925, z - 0.151, x - 0.035 + headTilt, y + 0.925 + eyeHeight, z - 0.145, EYE, EYE);
        part(event, x + 0.035 + headTilt, y + 0.925, z - 0.151, x + 0.075 + headTilt, y + 0.925 + eyeHeight, z - 0.145, EYE, EYE);
        part(event, x - 0.105 + headTilt, y + 0.89, z - 0.153, x - 0.085 + headTilt, y + 0.91, z - 0.145, METAL, METAL);
        part(event, x + 0.085 + headTilt, y + 0.89, z - 0.153, x + 0.105 + headTilt, y + 0.91, z - 0.145, METAL, METAL);
        part(event, x - 0.09 + headTilt, y + 0.785, z - 0.16, x + 0.09 + headTilt, y + 0.815, z - 0.145, HAIR, METAL);
        part(event, x - 0.025 + headTilt, y + 0.755, z - 0.17, x + 0.025 + headTilt, y + 0.785, z - 0.155, HAIR_GLOW, METAL);
        // Small nose and mouth pixels add a readable face at companion scale.
        part(event, x - 0.012 + headTilt, y + 0.895, z - 0.158, x + 0.012 + headTilt, y + 0.91, z - 0.148, SKIN_GLOW, SKIN_GLOW);
        part(event, x - 0.025 + headTilt, y + 0.865, z - 0.157, x + 0.025 + headTilt, y + 0.875, z - 0.15, HAIR_GLOW, HAIR_GLOW);

        // Sweater torso, sleeves, forearms and hands.
        part(event, x - 0.19 + shoulderSway, y + 0.43, z - 0.105, x + 0.19 + shoulderSway, y + 0.82, z + 0.105, CLOTH, CLOTH_GLOW);
        part(event, x - 0.29, y + 0.47 + armSwing, z - 0.09, x - 0.17, y + 0.78 + armSwing, z + 0.09, HAIR, CLOTH_GLOW);
        part(event, x + 0.17, y + 0.47 - armSwing, z - 0.09, x + 0.29, y + 0.78 - armSwing, z + 0.09, HAIR, CLOTH_GLOW);
        part(event, x - 0.285, y + 0.31 + armSwing, z - 0.075, x - 0.175, y + 0.49 + armSwing, z + 0.075, HAIR, CLOTH_GLOW);
        part(event, x + 0.175, y + 0.31 - armSwing, z - 0.075, x + 0.285, y + 0.49 - armSwing, z + 0.075, HAIR, CLOTH_GLOW);
        part(event, x - 0.285, y + 0.285 + armSwing, z - 0.07, x - 0.175, y + 0.34 + armSwing, z + 0.07, SKIN, SKIN_GLOW);
        part(event, x - 0.285, y + 0.30 + forearmSwing, z - 0.078, x - 0.175, y + 0.34 + forearmSwing, z + 0.078, SKIN_GLOW, SKIN_GLOW);
        part(event, x + 0.175, y + 0.285 - armSwing, z - 0.07, x + 0.285, y + 0.34 - armSwing, z + 0.07, SKIN, SKIN_GLOW);
        part(event, x + 0.175, y + 0.30 - forearmSwing, z - 0.078, x + 0.285, y + 0.34 - forearmSwing, z + 0.078, SKIN_GLOW, SKIN_GLOW);
        part(event, x - 0.155, y + 0.62, z - 0.132, x - 0.015, y + 0.755, z - 0.102, CLOTH_GLOW, CLOTH_GLOW);
        part(event, x + 0.015, y + 0.62, z - 0.132, x + 0.155, y + 0.755, z - 0.102, CLOTH_GLOW, CLOTH_GLOW);
        part(event, x - 0.035, y + 0.66, z - 0.145, x + 0.035, y + 0.72, z - 0.13, HAIR_GLOW, METAL);

        // Waist belt and hanging chain accents.
        part(event, x - 0.18, y + 0.405, z - 0.12, x + 0.18, y + 0.445, z + 0.12, HAIR, METAL);
        part(event, x - 0.035, y + 0.405, z - 0.132, x + 0.035, y + 0.455, z - 0.12, METAL, METAL);
        part(event, x + 0.105, y + 0.34, z - 0.14, x + 0.125, y + 0.405, z - 0.125, METAL, METAL);
        part(event, x + 0.125, y + 0.29, z - 0.14, x + 0.145, y + 0.35, z - 0.125, METAL, METAL);
        part(event, x + 0.11, y + 0.305, z - 0.148, x + 0.13, y + 0.325, z - 0.135, METAL, METAL);
        part(event, x - 0.19, y + 0.435, z - 0.115, x + 0.19, y + 0.455, z - 0.105, CLOTH_GLOW, METAL);

        // Shorts and covered hips. Sitting pose folds both legs forward.
        if (isSitting) {
            part(event, x - 0.19, y + 0.30, z - 0.10, x + 0.19, y + 0.48, z + 0.13, CLOTH, CLOTH_GLOW);
            part(event, x - 0.16, y + 0.08, z - 0.02, x - 0.015, y + 0.25, z + 0.27, STOCKING, CLOTH_GLOW);
            part(event, x + 0.015, y + 0.08, z - 0.02, x + 0.16, y + 0.25, z + 0.27, STOCKING, CLOTH_GLOW);
            part(event, x - 0.16, y + 0.07, z + 0.23, x - 0.015, y + 0.20, z + 0.36, STOCKING, CLOTH_GLOW);
            part(event, x + 0.015, y + 0.07, z + 0.23, x + 0.16, y + 0.20, z + 0.36, STOCKING, CLOTH_GLOW);
        } else {
            part(event, x - 0.185, y + 0.30, z - 0.105, x + 0.185, y + 0.47, z + 0.115, CLOTH, CLOTH_GLOW);
            part(event, x - 0.17, y + 0.315, z + 0.105, x - 0.015, y + 0.445, z + 0.155, CLOTH_GLOW, CLOTH_GLOW);
            part(event, x + 0.015, y + 0.315, z + 0.105, x + 0.17, y + 0.445, z + 0.155, CLOTH_GLOW, CLOTH_GLOW);

            // Thigh-high stockings with violet bands.
            double leftX = x - 0.135 - swing;
            double rightX = x + 0.025 + swing;
            part(event, leftX, y + 0.04, z - 0.075, leftX + 0.11, y + 0.34, z + 0.075, STOCKING, CLOTH_GLOW);
            part(event, rightX, y + 0.04, z - 0.075, rightX + 0.11, y + 0.34, z + 0.075, STOCKING, CLOTH_GLOW);
            part(event, leftX - 0.002, y + 0.285, z - 0.078, leftX + 0.112, y + 0.315, z + 0.078, HAIR_GLOW, HAIR_GLOW);
            part(event, rightX - 0.002, y + 0.285, z - 0.078, rightX + 0.112, y + 0.315, z + 0.078, HAIR_GLOW, HAIR_GLOW);
            part(event, leftX - 0.002, y + 0.105, z - 0.078, leftX + 0.112, y + 0.13, z + 0.078, CLOTH_GLOW, CLOTH_GLOW);
            part(event, rightX - 0.002, y + 0.105, z - 0.078, rightX + 0.112, y + 0.13, z + 0.078, CLOTH_GLOW, CLOTH_GLOW);
        }
    }

    private void part(Render3DEvent event, double x1, double y1, double z1,
                      double x2, double y2, double z2, Color fill, Color outline) {
        double scale = modelScale.get();
        double[] xs = {x1, x2};
        double[] ys = {y1, y2};
        double[] zs = {z1, z2};
        double minX = Double.POSITIVE_INFINITY, minY = Double.POSITIVE_INFINITY, minZ = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY, maxY = Double.NEGATIVE_INFINITY, maxZ = Double.NEGATIVE_INFINITY;
        double sin = Math.sin(modelYaw);
        double cos = Math.cos(modelYaw);

        // Rotate each cuboid around the companion anchor, then rebuild its world-space bounds.
        for (double px : xs) {
            for (double py : ys) {
                for (double pz : zs) {
                    double localX = (px - anchorX) * scale;
                    double localY = (py - anchorY) * scale;
                    double localZ = (pz - anchorZ) * scale;
                    double worldX = anchorX + localX * cos + localZ * sin;
                    double worldY = anchorY + localY;
                    double worldZ = anchorZ - localX * sin + localZ * cos;
                    minX = Math.min(minX, worldX);
                    minY = Math.min(minY, worldY);
                    minZ = Math.min(minZ, worldZ);
                    maxX = Math.max(maxX, worldX);
                    maxY = Math.max(maxY, worldY);
                    maxZ = Math.max(maxZ, worldZ);
                }
            }
        }
        event.renderer.box(minX, minY, minZ, maxX, maxY, maxZ, fill, outline, ShapeMode.Both, 0);
    }
}
