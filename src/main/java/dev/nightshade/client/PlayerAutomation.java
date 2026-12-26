package dev.nightshade.client;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public final class PlayerAutomation {
    private enum Override { NONE, EAT, TOOL }

    private static Override activeOverride = Override.NONE;
    private static int restoreSlot = -1;
    private static int activeSlot = -1;

    private PlayerAutomation() {}

    public static void initialize() {
        ClientTickEvents.END_CLIENT_TICK.register(PlayerAutomation::tick);
    }

    private static void tick(Minecraft client) {
        if (client.player == null || client.level == null) {
            release(client);
            return;
        }

        Inventory inventory = client.player.getInventory();

        if (NightshadeConfig.autoEat && client.player.getFoodData().getFoodLevel() <= 17) {
            int foodSlot = findFood(inventory);
            if (foodSlot >= 0) {
                beginOverride(inventory, Override.EAT, foodSlot);
                client.options.keyUse.setDown(true);
                return;
            }
        }

        if (activeOverride == Override.EAT) {
            client.options.keyUse.setDown(false);
            endOverride(inventory);
        }

        if (NightshadeConfig.autoTool && client.options.keyAttack.isDown()
            && client.hitResult instanceof BlockHitResult hit) {
            BlockState state = client.level.getBlockState(hit.getBlockPos());
            int toolSlot = findBestTool(inventory, state);
            if (toolSlot >= 0) {
                if (activeOverride == Override.TOOL) {
                    // Keep the selected tool active for the entire mining hold.
                    if (inventory.getSelectedSlot() == activeSlot) return;
                    endOverride(inventory);
                }
                if (activeOverride == Override.NONE && toolSlot != inventory.getSelectedSlot()) {
                    beginOverride(inventory, Override.TOOL, toolSlot);
                    return;
                }
            }
        }

        if (activeOverride == Override.TOOL) {
            endOverride(inventory);
        }
    }

    private static int findFood(Inventory inventory) {
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty() && stack.get(DataComponents.FOOD) != null) return slot;
        }
        return -1;
    }

    private static int findBestTool(Inventory inventory, BlockState state) {
        int bestSlot = -1;
        float bestSpeed = 1.0f;
        for (int slot = 0; slot < 9; slot++) {
            ItemStack stack = inventory.getItem(slot);
            if (stack.isEmpty()) continue;
            float speed = stack.getDestroySpeed(state);
            if (speed > bestSpeed) {
                bestSpeed = speed;
                bestSlot = slot;
            }
        }
        return bestSlot;
    }

    private static void beginOverride(Inventory inventory, Override reason, int slot) {
        if (activeOverride == Override.NONE) restoreSlot = inventory.getSelectedSlot();
        activeOverride = reason;
        activeSlot = slot;
        inventory.setSelectedSlot(slot);
    }

    private static void endOverride(Inventory inventory) {
        if (activeSlot >= 0 && inventory.getSelectedSlot() == activeSlot && restoreSlot >= 0) {
            inventory.setSelectedSlot(restoreSlot);
        }
        activeOverride = Override.NONE;
        activeSlot = -1;
        restoreSlot = -1;
    }

    private static void release(Minecraft client) {
        client.options.keyUse.setDown(false);
        if (client.player != null && activeOverride != Override.NONE) {
            endOverride(client.player.getInventory());
        } else {
            activeOverride = Override.NONE;
            activeSlot = -1;
            restoreSlot = -1;
        }
    }
}
