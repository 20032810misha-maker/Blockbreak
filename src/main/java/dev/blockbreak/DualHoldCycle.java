package dev.blockbreak;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.BoolSetting;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

/** Independent two-button cycle with optional discrete press pulses. */
public class DualHoldCycle extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Boolean> attackEnabled = sg.add(new BoolSetting.Builder()
        .name("left-button-enabled").description("Include the left mouse button.")
        .defaultValue(true).build());

    private final Setting<Boolean> useEnabled = sg.add(new BoolSetting.Builder()
        .name("right-button-enabled").description("Include the right mouse button.")
        .defaultValue(true).build());

    private final Setting<Boolean> separatePresses = sg.add(new BoolSetting.Builder()
        .name("separate-presses").description("Generate separate short press/release pulses. Disable to hold selected buttons continuously.")
        .defaultValue(true).build());

    private final Setting<Integer> activeWindowMs = sg.add(new IntSetting.Builder()
        .name("active-window").description("Total duration of the active phase.")
        .defaultValue(500).min(1).max(10000).sliderMin(100).sliderMax(3000).build());

    private final Setting<Integer> pressIntervalMs = sg.add(new IntSetting.Builder()
        .name("press-interval").description("Time between separate press pulses.")
        .defaultValue(150).min(50).max(2000).sliderMin(50).sliderMax(500)
        .visible(separatePresses::get).build());

    private final Setting<Boolean> cycleDelayEnabled = sg.add(new BoolSetting.Builder()
        .name("cycle-delay-enabled").description("Enable the pause between active phases.")
        .defaultValue(true).build());

    private final Setting<Integer> cycleDelayMs = sg.add(new IntSetting.Builder()
        .name("cycle-delay").description("Pause after releasing the buttons.")
        .defaultValue(500).min(0).max(10000).sliderMin(0).sliderMax(3000)
        .visible(cycleDelayEnabled::get).build());

    private enum Stage { ACTIVE, WAITING }
    private Stage stage;
    private long deadlineNs;
    private long nextPulseNs;
    private boolean attackDown;
    private boolean useDown;
    private boolean pulseDown;

    public DualHoldCycle() {
        super(BlockBreakAddon.CATEGORY, "dual-hold-cycle",
            "Cycles selected mouse buttons using separate press pulses or continuous hold.");
    }

    @Override
    public void onActivate() {
        releaseButtons();
        if (!attackEnabled.get() && !useEnabled.get()) {
            stage = null;
            return;
        }
        startActivePhase();
    }

    @Override
    public void onDeactivate() {
        releaseButtons();
        stage = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.screen != null || mc.options == null) {
            releaseButtons();
            return;
        }
        if (stage == null) return;

        long now = System.nanoTime();
        if (stage == Stage.WAITING) {
            if (now >= deadlineNs) startActivePhase();
            return;
        }

        if (!separatePresses.get()) {
            setButtons(true);
            if (now >= deadlineNs) finishActivePhase(now);
            return;
        }

        // Release each pulse on the following tick before scheduling another one.
        if (pulseDown) {
            setButtons(false);
            pulseDown = false;
            nextPulseNs = now + pressIntervalMs.get() * 1_000_000L;
        }

        if (now >= deadlineNs) {
            finishActivePhase(now);
        } else if (now >= nextPulseNs) {
            pulseButtons();
        }
    }

    private void startActivePhase() {
        if (!attackEnabled.get() && !useEnabled.get()) {
            releaseButtons();
            stage = null;
            return;
        }
        stage = Stage.ACTIVE;
        long now = System.nanoTime();
        deadlineNs = now + activeWindowMs.get() * 1_000_000L;
        nextPulseNs = now;
        if (separatePresses.get()) pulseButtons();
        else setButtons(true);
    }

    private void pulseButtons() {
        if (mc.options == null) return;
        if (attackEnabled.get()) {
            KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(0));
            mc.options.keyAttack.setDown(true);
            attackDown = true;
        }
        if (useEnabled.get()) {
            KeyMapping.click(InputConstants.Type.MOUSE.getOrCreate(1));
            mc.options.keyUse.setDown(true);
            useDown = true;
        }
        pulseDown = true;
    }

    private void setButtons(boolean pressed) {
        if (mc.options == null) return;
        mc.options.keyAttack.setDown(pressed && attackEnabled.get());
        mc.options.keyUse.setDown(pressed && useEnabled.get());
        attackDown = pressed && attackEnabled.get();
        useDown = pressed && useEnabled.get();
    }

    private void finishActivePhase(long now) {
        releaseButtons();
        if (cycleDelayEnabled.get()) {
            stage = Stage.WAITING;
            deadlineNs = now + cycleDelayMs.get() * 1_000_000L;
        } else {
            startActivePhase();
        }
    }

    private void releaseButtons() {
        if (mc.options != null) {
            if (attackDown || pulseDown) mc.options.keyAttack.setDown(false);
            if (useDown || pulseDown) mc.options.keyUse.setDown(false);
        }
        attackDown = false;
        useDown = false;
        pulseDown = false;
    }
}
