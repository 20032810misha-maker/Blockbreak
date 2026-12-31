package dev.blockbreak;

import net.minecraft.core.particles.ParticleTypes;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.DoubleSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

/**
 * First playable companion prototype: a violet particle companion that orbits
 * the local player, pauses in place when sitting is enabled, and can be toggled
 * independently from the rest of the BlockBreak addon.
 *
 * This is deliberately client-side and does not spawn or modify server entities.
 */
public class VioletCompanion extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Boolean> follow = sg.add(new BoolSetting.Builder()
        .name("follow").description("Keep the companion beside the local player.")
        .defaultValue(true).build());

    private final Setting<Boolean> sitting = sg.add(new BoolSetting.Builder()
        .name("sit").description("Keep the companion's visual position fixed when enabled.")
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

    public VioletCompanion() {
        super(BlockBreakAddon.CATEGORY, "violet-companion",
            "A client-side violet particle companion that follows or sits beside you.");
    }

    @Override
    public void onActivate() {
        if (mc.player == null) return;
        companionX = mc.player.getX() + radius.get();
        companionY = mc.player.getY() + height.get();
        companionZ = mc.player.getZ();
        angle = 0;
    }

    @Override
    public void onDeactivate() {
        // All effects are transient particles; no entity or world state is retained.
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || mc.level == null || mc.options == null) return;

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
            companionY += (targetY - companionY) * 0.28;
                    companionY += dy * 0.28;
                companionZ += dz * 0.28;
            }
        }

        for (int i = 0; i < particles.get(); i++) {
            double phase = angle + i * Math.PI * 2.0 / Math.max(1, particles.get());
            double x = companionX + Math.cos(phase) * 0.12;
            double z = companionZ + Math.sin(phase) * 0.12;
            mc.level.addParticle(ParticleTypes.PORTAL, x, companionY, z,
                Math.cos(phase) * 0.012, 0.018, Math.sin(phase) * 0.012);
        }
        mc.level.addParticle(ParticleTypes.END_ROD, companionX, companionY + 0.08, companionZ,
            0.0, 0.012, 0.0);
    }
}
