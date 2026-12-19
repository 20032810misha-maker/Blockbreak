package dev.blockbreak;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.option.KeyBinding;

public class ClickCycle extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> rightPressMs = sg.add(new IntSetting.Builder()
        .name("right-click-duration")
        .description("How long the right mouse button stays pressed.")
        .defaultValue(50).min(1).max(1000).sliderMin(10).sliderMax(250).build()
    );

    private final Setting<Integer> afterRightMs = sg.add(new IntSetting.Builder()
        .name("delay-after-right")
        .description("Delay after right click and before holding left click.")
        .defaultValue(250).min(0).max(10000).sliderMin(0).sliderMax(2000).build()
    );

    private final Setting<Integer> leftHoldMs = sg.add(new IntSetting.Builder()
        .name("left-hold-duration")
        .description("How long the left mouse button stays pressed to break the block.")
        .defaultValue(500).min(1).max(10000).sliderMin(100).sliderMax(3000).build()
    );

    private final Setting<Integer> afterLeftMs = sg.add(new IntSetting.Builder()
        .name("delay-after-left")
        .description("Delay after releasing left click before the next cycle.")
        .defaultValue(250).min(0).max(10000).sliderMin(0).sliderMax(2000).build()
    );

    private final Setting<Integer> startDelayMs = sg.add(new IntSetting.Builder()
        .name("initial-delay")
        .description("Delay after enabling the module before the first right click.")
        .defaultValue(0).min(0).max(10000).sliderMin(0).sliderMax(2000).build()
    );

    private enum Stage { START_DELAY, RIGHT_DOWN, WAIT_AFTER_RIGHT, LEFT_DOWN, WAIT_AFTER_LEFT }
    private Stage stage;
    private long deadlineNs;
    private boolean rightHeld;
    private boolean leftHeld;

    public ClickCycle() {
        super(BlockBreakAddon.CATEGORY, "click-cycle",
            "Repeats right click, a delay, timed left click, and a delay.");
    }

    @Override
    public void onActivate() {
        releaseButtons();
        stage = startDelayMs.get() > 0 ? Stage.START_DELAY : Stage.RIGHT_DOWN;
        if (stage == Stage.RIGHT_DOWN) pressRight();
        else deadlineNs = System.nanoTime() + startDelayMs.get() * 1_000_000L;
    }

    @Override
    public void onDeactivate() {
        releaseButtons();
        stage = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null || mc.currentScreen != null) {
            releaseButtons();
            return;
        }
        if (stage == null) return;

        long now = System.nanoTime();
        switch (stage) {
            case START_DELAY -> {
                if (now >= deadlineNs) pressRight();
            }
            case RIGHT_DOWN -> {
                if (now >= deadlineNs) {
                    setRight(false);
                    stage = Stage.WAIT_AFTER_RIGHT;
                    deadlineNs = now + afterRightMs.get() * 1_000_000L;
                }
            }
            case WAIT_AFTER_RIGHT -> {
                if (now >= deadlineNs) pressLeft();
            }
            case LEFT_DOWN -> {
                if (now >= deadlineNs) {
                    setLeft(false);
                    stage = Stage.WAIT_AFTER_LEFT;
                    deadlineNs = now + afterLeftMs.get() * 1_000_000L;
                }
            }
            case WAIT_AFTER_LEFT -> {
                if (now >= deadlineNs) pressRight();
            }
        }
    }

    private void pressRight() {
        setRight(true);
        stage = Stage.RIGHT_DOWN;
        deadlineNs = System.nanoTime() + rightPressMs.get() * 1_000_000L;
    }

    private void pressLeft() {
        setLeft(true);
        stage = Stage.LEFT_DOWN;
        deadlineNs = System.nanoTime() + leftHoldMs.get() * 1_000_000L;
    }

    private void setRight(boolean pressed) {
        KeyBinding.setKeyPressed(mc.options.useKey.getDefaultKey(), pressed);
        rightHeld = pressed;
    }

    private void setLeft(boolean pressed) {
        KeyBinding.setKeyPressed(mc.options.attackKey.getDefaultKey(), pressed);
        leftHeld = pressed;
    }

    private void releaseButtons() {
        if (mc.options != null) {
            if (rightHeld) setRight(false);
            if (leftHeld) setLeft(false);
        }
        rightHeld = false;
        leftHeld = false;
    }
}
