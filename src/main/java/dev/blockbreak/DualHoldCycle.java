package dev.blockbreak;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

/** Independently holds attack and use at the same time, then waits before repeating. */
public class DualHoldCycle extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> holdDurationMs = sg.add(new IntSetting.Builder()
        .name("hold-duration")
        .description("How long left and right mouse actions are held simultaneously.")
        .defaultValue(500).min(1).max(10000).sliderMin(100).sliderMax(3000).build()
    );

    private final Setting<Integer> cycleDelayMs = sg.add(new IntSetting.Builder()
        .name("cycle-delay")
        .description("Delay after releasing both buttons and before the next simultaneous hold.")
        .defaultValue(500).min(0).max(10000).sliderMin(0).sliderMax(3000).build()
    );

    private enum Stage { HOLDING, WAITING }
    private Stage stage;
    private long deadlineNs;
    private boolean buttonsHeld;

    public DualHoldCycle() {
        super(BlockBreakAddon.CATEGORY, "dual-hold-cycle",
            "Independently holds left and right mouse buttons simultaneously, then repeats.");
    }

    @Override
    public void onActivate() {
        releaseButtons();
        pressBoth();
    }

    @Override
    public void onDeactivate() {
        releaseButtons();
        stage = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.screen != null) {
            releaseButtons();
            return;
        }
        if (stage == null) return;

        long now = System.nanoTime();
        if (stage == Stage.HOLDING && now >= deadlineNs) {
            releaseButtons();
            stage = Stage.WAITING;
            deadlineNs = now + cycleDelayMs.get() * 1_000_000L;
        } else if (stage == Stage.WAITING && now >= deadlineNs) {
            pressBoth();
        } else if (stage == Stage.HOLDING) {
            setButtons(true);
        }
    }

    private void pressBoth() {
        setButtons(true);
        stage = Stage.HOLDING;
        deadlineNs = System.nanoTime() + holdDurationMs.get() * 1_000_000L;
    }

    private void setButtons(boolean pressed) {
        if (mc.options == null) return;
        mc.options.keyAttack.setDown(pressed);
        mc.options.keyUse.setDown(pressed);
        buttonsHeld = pressed;
    }

    private void releaseButtons() {
        if (buttonsHeld && mc.options != null) setButtons(false);
        buttonsHeld = false;
    }
}
