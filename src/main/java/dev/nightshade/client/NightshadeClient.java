package dev.nightshade.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public final class NightshadeClient implements ClientModInitializer {
    public static final String MOD_ID = "nightshade";
    private static final KeyMapping.Category CATEGORY =
        KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "general"));
    private static final KeyMapping OPEN_MENU = KeyBindingHelper.registerKeyBinding(
        new KeyMapping("key.nightshade.open_menu", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, CATEGORY)
    );

    @Override
    public void onInitializeClient() {
        NightshadeConfig.load();
        WorldOverlay.initialize();
        PlayerAutomation.initialize();
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (OPEN_MENU.consumeClick()) {
                if (client.screen == null) client.setScreen(new NightshadeScreen());
                else if (client.screen instanceof NightshadeScreen) client.setScreen(null);
            }
        });
    }
}
