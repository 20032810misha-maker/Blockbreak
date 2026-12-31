package dev.nightshade.client.mixin;

import dev.nightshade.client.Module;
import dev.nightshade.client.NightshadeClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class MouseTweaksMixin {
    @Shadow @Final protected AbstractContainerMenu menu;
    @Shadow @Nullable protected Slot hoveredSlot;

    @Inject(method = "mouseScrolled", at = @At("HEAD"), cancellable = true)
    private void nightshade$scrollQuickMove(double mouseX, double mouseY,
                                             double horizontalAmount, double verticalAmount,
                                             CallbackInfoReturnable<Boolean> cir) {
        boolean enabled = NightshadeClient.MODULES.find("Mouse Tweaks")
                .map(Module::enabled).orElse(false);
        if (!enabled || Math.abs(verticalAmount) < 0.5
                || hoveredSlot == null || !hoveredSlot.isActive() || !hoveredSlot.hasItem()) {
            return;
        }

        Minecraft client = Minecraft.getInstance();
        if (client.gameMode == null || client.player == null) return;

        client.gameMode.handleInventoryMouseClick(
                menu.containerId, hoveredSlot.index, 0, ClickType.QUICK_MOVE, client.player);
        cir.setReturnValue(true);
    }
}
