package dev.blockbreak;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;

import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.IntSetting;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

public class ClickCycle extends Module {
    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> rightClickCount = sg.add(new IntSetting.Builder()
        .name("right-click-count")
        .description("Number of right clicks sent at the start of each cycle.")
        .defaultValue(1).min(1).max(5).sliderMin(1).sliderMax(5).build()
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

    private enum Stage { START_DELAY, WAIT_AFTER_RIGHT, LEFT_DOWN, WAIT_AFTER_LEFT }
    private Stage stage;
    private long deadlineNs;
    private boolean leftHeld;

    public ClickCycle() {
        super(BlockBreakAddon.CATEGORY, "click-cycle",
            "Repeats right click, a delay, timed left click, and a delay.");
    }

    @Override
    public void onActivate() {
        releaseButtons();
        stage = Stage.START_DELAY;
        deadlineNs = System.nanoTime() + startDelayMs.get() * 1_000_000L;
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
        switch (stage) {
            case START_DELAY -> {
                if (now >= deadlineNs) pressRight();
            }
            case WAIT_AFTER_RIGHT -> {
                if (now >= deadlineNs) pressLeft();
            }
            case LEFT_DOWN -> {
                setLeft(true);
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
        var rightMouse = InputConstants.Type.MOUSE.getOrCreate(1);
        for (int i = 0; i < rightClickCount.get(); i++) KeyMapping.click(rightMouse);
        stage = Stage.WAIT_AFTER_RIGHT;
        deadlineNs = System.nanoTime() + afterRightMs.get() * 1_000_000L;
    }

    private void pressLeft() {
        setLeft(true);
        stage = Stage.LEFT_DOWN;
        deadlineNs = System.nanoTime() + leftHoldMs.get() * 1_000_000L;
    }

    private void setLeft(boolean pressed) {
        mc.options.keyAttack.setDown(pressed);
        leftHeld = pressed;
    }

    private void releaseButtons() {
        if (mc.options != null) {
            if (leftHeld) setLeft(false);
        }
        leftHeld = false;
    }
}
