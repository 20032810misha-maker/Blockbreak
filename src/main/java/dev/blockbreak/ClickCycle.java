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

/** Configurable cycle. Tap mode emits discrete press/release edges instead of a continuous hold. */
public class ClickCycle extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Boolean> rightClickEnabled = sg.add(new BoolSetting.Builder()
        .name("right-click-enabled").description("Enable the right-click action in each cycle.")
        .defaultValue(true).build());

    private final Setting<Integer> rightClickCount = sg.add(new IntSetting.Builder()
        .name("right-click-count").description("Number of separate right-click presses per cycle.")
        .defaultValue(1).min(1).max(5).sliderMin(1).sliderMax(5)
        .visible(rightClickEnabled::get).build());

    private final Setting<Boolean> delayAfterRightEnabled = sg.add(new BoolSetting.Builder()
        .name("delay-after-right-enabled").description("Enable the pause after the right-click action.")
        .defaultValue(true).build());

    private final Setting<Integer> afterRightMs = sg.add(new IntSetting.Builder()
        .name("delay-after-right").description("Pause after right click and before the left action.")
        .defaultValue(250).min(0).max(10000).sliderMin(0).sliderMax(2000)
        .visible(delayAfterRightEnabled::get).build());

    private final Setting<Boolean> leftActionEnabled = sg.add(new BoolSetting.Builder()
        .name("left-action-enabled").description("Enable the left mouse action in each cycle.")
        .defaultValue(true).build());

    private final Setting<Boolean> leftTapMode = sg.add(new BoolSetting.Builder()
        .name("left-separate-presses").description("Send separate short left-button presses during the action window. Disable to use one continuous hold.")
        .defaultValue(true).visible(leftActionEnabled::get).build());

    private final Setting<Integer> leftActionDurationMs = sg.add(new IntSetting.Builder()
        .name("left-action-duration").description("Total time allocated to the left action.")
        .defaultValue(500).min(1).max(10000).sliderMin(100).sliderMax(3000)
        .visible(leftActionEnabled::get).build());

    private final Setting<Integer> leftPressIntervalMs = sg.add(new IntSetting.Builder()
        .name("left-press-interval").description("Time between separate left-button presses in tap mode.")
        .defaultValue(150).min(50).max(2000).sliderMin(50).sliderMax(500)
        .visible(() -> leftActionEnabled.get() && leftTapMode.get()).build());

    private final Setting<Boolean> delayAfterLeftEnabled = sg.add(new BoolSetting.Builder()
        .name("delay-after-left-enabled").description("Enable the pause after the left action.")
        .defaultValue(true).build());

    private final Setting<Integer> afterLeftMs = sg.add(new IntSetting.Builder()
        .name("delay-after-left").description("Pause after the left action before the next cycle.")
        .defaultValue(250).min(0).max(10000).sliderMin(0).sliderMax(2000)
        .visible(delayAfterLeftEnabled::get).build());

    private final Setting<Boolean> initialDelayEnabled = sg.add(new BoolSetting.Builder()
        .name("initial-delay-enabled").description("Wait before starting the first cycle.")
        .defaultValue(false).build());

    private final Setting<Integer> startDelayMs = sg.add(new IntSetting.Builder()
        .name("initial-delay").description("Pause after enabling the module.")
        .defaultValue(500).min(0).max(10000).sliderMin(0).sliderMax(2000)
        .visible(initialDelayEnabled::get).build());

    private enum Stage { START_DELAY, NEXT_CYCLE, RIGHT_ACTION, WAIT_AFTER_RIGHT, LEFT_ACTION, WAIT_AFTER_LEFT }
    private Stage stage;
    private long deadlineNs;
    private long nextPulseNs;
    private boolean leftHeld;
    private boolean leftPulseDown;

    public ClickCycle() {
        super(BlockBreakAddon.CATEGORY, "click-cycle",
            "Configurable click cycle with optional delays and discrete press pulses.");
    }

    @Override
    public void onActivate() {
        releaseLeft();
        if (initialDelayEnabled.get()) {
            stage = Stage.START_DELAY;
            deadlineNs = System.nanoTime() + startDelayMs.get() * 1_000_000L;
        } else {
            beginCycle();
        }
    }

    @Override
    public void onDeactivate() {
        releaseLeft();
        stage = null;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.level == null || mc.screen != null || mc.options == null) {
            releaseLeft();
            return;
        }
        if (stage == null) return;

        long now = System.nanoTime();
        switch (stage) {
            case START_DELAY -> {
                if (now >= deadlineNs) beginCycle();
            }
            case NEXT_CYCLE -> beginCycle();
            case RIGHT_ACTION -> performRightAction();
            case WAIT_AFTER_RIGHT -> {
                if (now >= deadlineNs) beginLeftOrFinish();
            }
            case LEFT_ACTION -> tickLeftAction(now);
            case WAIT_AFTER_LEFT -> {
                if (now >= deadlineNs) beginCycle();
            }
        }
    }

    private void beginCycle() {
        if (!rightClickEnabled.get() && !leftActionEnabled.get()) {
            stage = null;
            return;
        }
        if (rightClickEnabled.get()) {
            stage = Stage.RIGHT_ACTION;
            performRightAction();
        } else {
            beginLeftOrFinish();
        }
    }

    private void performRightAction() {
        InputConstants.Key rightMouse = InputConstants.Type.MOUSE.getOrCreate(1);
        for (int i = 0; i < rightClickCount.get(); i++) KeyMapping.click(rightMouse);
        if (delayAfterRightEnabled.get()) {
            stage = Stage.WAIT_AFTER_RIGHT;
            deadlineNs = System.nanoTime() + afterRightMs.get() * 1_000_000L;
        } else {
            beginLeftOrFinish();
        }
    }

    private void beginLeftOrFinish() {
        if (leftActionEnabled.get()) {
            stage = Stage.LEFT_ACTION;
            long now = System.nanoTime();
            deadlineNs = now + leftActionDurationMs.get() * 1_000_000L;
            nextPulseNs = now;
            if (leftTapMode.get()) pulseLeft();
            else setLeft(true);
        } else {
            finishCycle();
        }
    }

    private void tickLeftAction(long now) {
        if (!leftTapMode.get()) {
            if (now >= deadlineNs) {
                releaseLeft();
                finishCycle();
            } else {
                setLeft(true);
            }
            return;
        }

        // A pulse lasts one client tick. Releasing before the next pulse creates a
        // distinct press/release edge rather than leaving the key continuously down.
        if (leftPulseDown) {
            setLeft(false);
            leftPulseDown = false;
            nextPulseNs = now + leftPressIntervalMs.get() * 1_000_000L;
        }
        if (now >= deadlineNs) {
            finishCycle();
        } else if (now >= nextPulseNs) {
            pulseLeft();
        }
    }

    private void pulseLeft() {
        InputConstants.Key leftMouse = InputConstants.Type.MOUSE.getOrCreate(0);
        KeyMapping.click(leftMouse);
        setLeft(true);
        leftPulseDown = true;
    }

    private void setLeft(boolean pressed) {
        if (mc.options != null) mc.options.keyAttack.setDown(pressed);
        leftHeld = pressed;
    }

    private void releaseLeft() {
        if (mc.options != null && (leftHeld || leftPulseDown)) mc.options.keyAttack.setDown(false);
        leftHeld = false;
        leftPulseDown = false;
    }

    private void finishCycle() {
        releaseLeft();
        if (delayAfterLeftEnabled.get()) {
            stage = Stage.WAIT_AFTER_LEFT;
            deadlineNs = System.nanoTime() + afterLeftMs.get() * 1_000_000L;
        } else {
            stage = Stage.NEXT_CYCLE;
        }
    }
}
