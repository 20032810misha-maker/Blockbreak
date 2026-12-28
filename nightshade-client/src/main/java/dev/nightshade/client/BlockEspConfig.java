package dev.nightshade.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/** Persists Block ESP settings in the user's Minecraft config directory. */
final class BlockEspConfig {
    private static final String FILE_NAME = "nightshade-block-esp.properties";
    private static boolean loaded;

    private BlockEspConfig() {}

    static void load(Minecraft minecraft) {
        Path file = configPath(minecraft);
        Properties properties = new Properties();
        Set<Identifier> blocks = new LinkedHashSet<>();
        int range = 12;
        int color = 0xFFB987FF;
        boolean hasBlockSetting = false;

        if (Files.isRegularFile(file)) {
            try (InputStream input = Files.newInputStream(file)) {
                properties.load(input);
                range = parseInt(properties.getProperty("range"), range);
                color = parseColor(properties.getProperty("color"), color);
                hasBlockSetting = properties.containsKey("blocks");
                String configuredBlocks = properties.getProperty("blocks", "");
                for (String value : configuredBlocks.split(",")) {
                    if (value.isBlank()) continue;
                    try {
                        blocks.add(Identifier.parse(value.trim()));
                    } catch (RuntimeException ignored) {
                        // Ignore malformed entries without discarding valid settings.
                    }
                }
            } catch (IOException ignored) {
                // Keep safe defaults if the configuration cannot be read.
            }
        }

        if (!hasBlockSetting) {
            blocks.add(Identifier.parse("minecraft:diamond_ore"));
            blocks.add(Identifier.parse("minecraft:deepslate_diamond_ore"));
            blocks.add(Identifier.parse("minecraft:ancient_debris"));
        }
        BlockEspModule.applyConfig(range, color, blocks);
        loaded = true;
    }

    static void save(Minecraft minecraft) {
        if (!loaded || minecraft == null) return;
        Properties properties = new Properties();
        properties.setProperty("range", Integer.toString(BlockEspModule.range()));
        properties.setProperty("color", String.format("0x%08X", BlockEspModule.color()));
        properties.setProperty("blocks", BlockEspModule.selectedBlocks().stream()
                .map(Identifier::toString).sorted().reduce((a, b) -> a + "," + b).orElse(""));

        Path file = configPath(minecraft);
        try {
            Files.createDirectories(file.getParent());
            try (OutputStream output = Files.newOutputStream(file)) {
                properties.store(output, "Nightshade Client - Block ESP");
            }
        } catch (IOException ignored) {
            // A read-only config directory must not crash the client.
        }
    }

    private static Path configPath(Minecraft minecraft) {
        return minecraft.gameDirectory.toPath().resolve("config").resolve(FILE_NAME);
    }

    private static int parseInt(String value, int fallback) {
        try {
            return Integer.parseInt(value);
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }

    private static int parseColor(String value, int fallback) {
        try {
            return (int) Long.decode(value).longValue() | 0xFF000000;
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
