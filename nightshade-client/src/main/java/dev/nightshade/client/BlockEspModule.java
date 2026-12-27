package dev.nightshade.client;

import net.minecraft.resources.ResourceLocation;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Configuration and module state for the block overlay. */
public final class BlockEspModule extends Module {
    private static final Set<ResourceLocation> BLOCKS = ConcurrentHashMap.newKeySet();
    private static volatile int range = 12;
    private static volatile int color = 0xFFB987FF;

    public BlockEspModule() {
        super("Block ESP", "Highlights selected block types through the world", Category.RENDER);
        BLOCKS.add(ResourceLocation.parse("minecraft:diamond_ore"));
        BLOCKS.add(ResourceLocation.parse("minecraft:deepslate_diamond_ore"));
        BLOCKS.add(ResourceLocation.parse("minecraft:ancient_debris"));
    }

    public static Set<ResourceLocation> selectedBlocks() { return Set.copyOf(BLOCKS); }
    public static void setSelected(String id, boolean selected) {
        ResourceLocation key = ResourceLocation.parse(id);
        if (selected) BLOCKS.add(key); else BLOCKS.remove(key);
    }
    public static int range() { return range; }
    public static void setRange(int value) { range = Math.max(4, Math.min(32, value)); }
    public static int color() { return color; }
    public static void setColor(int argb) { color = argb | 0xFF000000; }
}
