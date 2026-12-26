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

    public static boolean espPlayers = true;
    public static boolean espMobs = false;
    public static boolean espBlocks = false;
    public static boolean oreDiamond = true;
    public static boolean oreAncientDebris = true;
    public static boolean oreEmerald = false;
    public static boolean oreGold = false;
    public static boolean oreIron = false;
    public static boolean oreCoal = false;
    public static boolean oreLapis = false;
    public static boolean oreRedstone = false;
    public static int playerEspColor = 0xFFB15CFF;
    public static int mobEspColor = 0xFFFF57C8;
    public static int blockEspColor = 0xFF55D6FF;
    public static int tracerColor = 0xFFFF57C8;
    public static int espRange = 32;
    public static int espFillOpacity = 48;

    private NightshadeConfig() {}

    public static void load() {
        if (!Files.exists(FILE)) return;
        Properties p = new Properties();
        try (InputStream in = Files.newInputStream(FILE)) {
            p.load(in);
            opacity = integer(p, "opacity", 232, 80, 255);
            esp = bool(p, "esp", true);
            tracers = bool(p, "tracers", true);
            freecam = bool(p, "freecam", false);
            xray = bool(p, "xray", false);
            flight = bool(p, "flight", false);
            speed = bool(p, "speed", false);
            autoEat = bool(p, "autoEat", false);
            autoTool = bool(p, "autoTool", false);

            espPlayers = bool(p, "espPlayers", true);
            espMobs = bool(p, "espMobs", false);
            espBlocks = bool(p, "espBlocks", false);
            oreDiamond = bool(p, "oreDiamond", true);
            oreAncientDebris = bool(p, "oreAncientDebris", true);
            oreEmerald = bool(p, "oreEmerald", false);
            oreGold = bool(p, "oreGold", false);
            oreIron = bool(p, "oreIron", false);
            oreCoal = bool(p, "oreCoal", false);
            oreLapis = bool(p, "oreLapis", false);
            oreRedstone = bool(p, "oreRedstone", false);
            playerEspColor = integer(p, "playerEspColor", 0xFFB15CFF, 0, 0xFFFFFFFF);
            mobEspColor = integer(p, "mobEspColor", 0xFFFF57C8, 0, 0xFFFFFFFF);
            blockEspColor = integer(p, "blockEspColor", 0xFF55D6FF, 0, 0xFFFFFFFF);
            tracerColor = integer(p, "tracerColor", 0xFFFF57C8, 0, 0xFFFFFFFF);
            espRange = integer(p, "espRange", 32, 8, 64);
            espFillOpacity = integer(p, "espFillOpacity", 48, 0, 200);
        } catch (Exception ignored) {
            // Keep safe defaults if the user's config is malformed.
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
        p.setProperty("espPlayers", Boolean.toString(espPlayers));
        p.setProperty("espMobs", Boolean.toString(espMobs));
        p.setProperty("espBlocks", Boolean.toString(espBlocks));
        p.setProperty("oreDiamond", Boolean.toString(oreDiamond));
        p.setProperty("oreAncientDebris", Boolean.toString(oreAncientDebris));
        p.setProperty("oreEmerald", Boolean.toString(oreEmerald));
        p.setProperty("oreGold", Boolean.toString(oreGold));
        p.setProperty("oreIron", Boolean.toString(oreIron));
        p.setProperty("oreCoal", Boolean.toString(oreCoal));
        p.setProperty("oreLapis", Boolean.toString(oreLapis));
        p.setProperty("oreRedstone", Boolean.toString(oreRedstone));
        p.setProperty("playerEspColor", Integer.toString(playerEspColor));
        p.setProperty("mobEspColor", Integer.toString(mobEspColor));
        p.setProperty("blockEspColor", Integer.toString(blockEspColor));
        p.setProperty("tracerColor", Integer.toString(tracerColor));
        p.setProperty("espRange", Integer.toString(espRange));
        p.setProperty("espFillOpacity", Integer.toString(espFillOpacity));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream out = Files.newOutputStream(FILE)) {
                p.store(out, "Nightshade Client settings");
            }
        } catch (IOException ignored) {
        }
    }

    private static boolean bool(Properties p, String key, boolean fallback) {
        return Boolean.parseBoolean(p.getProperty(key, Boolean.toString(fallback)));
    }

    private static int integer(Properties p, String key, int fallback, int min, int max) {
        try {
            return Math.max(min, Math.min(max, Integer.parseInt(p.getProperty(key, Integer.toString(fallback)))));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }
}
