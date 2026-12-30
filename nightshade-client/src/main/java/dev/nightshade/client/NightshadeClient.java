package dev.nightshade.client;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import org.lwjgl.glfw.GLFW;

public final class NightshadeClient implements ClientModInitializer {
    public static final ModuleManager MODULES = new ModuleManager();

    @Override
    public void onInitializeClient() {
        BlockEspConfig.load(net.minecraft.client.Minecraft.getInstance());
        KeyMapping key = KeyBindingHelper.registerKeyBinding(
                new KeyMapping("key.nightshade.open_gui", GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            BlockEspModule.tick(client);
            FreecamModule.tick(client);
            while (key.consumeClick()) {
                if (client.screen == null) client.setScreen(new ClickGuiScreen(MODULES));
                else if (client.screen instanceof ClickGuiScreen) client.setScreen(null);
            }
        });
        WorldOverlay.initialize();
    }
}
