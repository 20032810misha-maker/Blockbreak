package dev.nightshade.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class NightshadeConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("nightshade.properties");
    public static int opacity = 232;
    public static boolean esp = true;
    public static boolean tracers = true;
    public static boolean freecam = false;
    public static boolean xray = false;
    public static boolean flight = false;
    public static boolean speed = false;
    public static boolean autoEat = false;
    public static boolean autoTool = false;

    private NightshadeConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            opacity = clamp(Integer.parseInt(p.getProperty("opacity", "232")), 80, 255);
            esp = Boolean.parseBoolean(p.getProperty("esp", "true"));
            tracers = Boolean.parseBoolean(p.getProperty("tracers", "true"));
            freecam = Boolean.parseBoolean(p.getProperty("freecam", "false"));
            xray = Boolean.parseBoolean(p.getProperty("xray", "false"));
            flight = Boolean.parseBoolean(p.getProperty("flight", "false"));
            speed = Boolean.parseBoolean(p.getProperty("speed", "false"));
            autoEat = Boolean.parseBoolean(p.getProperty("autoEat", "false"));
            autoTool = Boolean.parseBoolean(p.getProperty("autoTool", "false"));
        } catch (Exception ignored) {
            // Keep safe defaults when the config is malformed.
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("opacity", Integer.toString(opacity));
        p.setProperty("esp", Boolean.toString(esp));
        p.setProperty("tracers", Boolean.toString(tracers));
        p.setProperty("freecam", Boolean.toString(freecam));
        p.setProperty("xray", Boolean.toString(xray));
        p.setProperty("flight", Boolean.toString(flight));
        p.setProperty("speed", Boolean.toString(speed));
        p.setProperty("autoEat", Boolean.toString(autoEat));
        p.setProperty("autoTool", Boolean.toString(autoTool));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "Nightshade Client settings");
            }
        } catch (IOException ignored) {
        }
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
