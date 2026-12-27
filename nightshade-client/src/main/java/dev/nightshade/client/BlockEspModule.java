package dev.nightshade.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Configuration and tick-cached scan results for the block overlay. */
public final class BlockEspModule extends Module {
    private static final Set<Identifier> BLOCKS = ConcurrentHashMap.newKeySet();
    private static volatile List<BlockPos> visibleBlocks = List.of();
    private static volatile int range = 12;
    private static volatile int color = 0xFFB987FF;
    private static long ticks;
    private static BlockPos lastCenter;
    private static Object lastLevel;

    public BlockEspModule() {
        super("Block ESP", "Highlights selected block types through the world", Category.RENDER);
        BLOCKS.add(Identifier.parse("minecraft:diamond_ore"));
        BLOCKS.add(Identifier.parse("minecraft:deepslate_diamond_ore"));
        BLOCKS.add(Identifier.parse("minecraft:ancient_debris"));
    }

    public static Set<Identifier> selectedBlocks() { return Set.copyOf(BLOCKS); }
    public static void setSelected(String id, boolean selected) {
        Identifier key = Identifier.parse(id);
        if (selected) BLOCKS.add(key); else BLOCKS.remove(key);
        invalidate();
    }
    public static int range() { return range; }
    public static void setRange(int value) {
        int next = Math.max(4, Math.min(32, value));
        if (range != next) { range = next; invalidate(); }
    }
    public static int color() { return color; }
    public static void setColor(int argb) { color = argb | 0xFF000000; }
    public static List<BlockPos> visibleBlocks() { return visibleBlocks; }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            invalidate();
            lastLevel = null;
            return;
        }
        if (!NightshadeClient.MODULES.find("Block ESP").map(Module::enabled).orElse(false)) return;

        BlockPos center = mc.player.blockPosition();
        if (lastLevel != mc.level || lastCenter == null || lastCenter.distManhattan(center) >= 2) {
            invalidate();
        }
        lastLevel = mc.level;
        lastCenter = center.immutable();
        if (++ticks % 10 != 0) return;

        int scanRange = range;
        int minY = Math.max(mc.level.getMinY(), center.getY() - Math.min(8, scanRange));
        int maxY = Math.min(mc.level.getMaxY(), center.getY() + Math.min(8, scanRange));
        Set<Identifier> selected = selectedBlocks();
        if (selected.isEmpty()) {
            visibleBlocks = List.of();
            return;
        }

        java.util.ArrayList<BlockPos> found = new java.util.ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(
                center.getX() - scanRange, minY, center.getZ() - scanRange,
                center.getX() + scanRange, maxY, center.getZ() + scanRange)) {
            if (mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5)
                    > (double) scanRange * scanRange) continue;
            BlockState state = mc.level.getBlockState(pos);
            if (!state.isAir() && selected.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
                found.add(pos.immutable());
            }
        }
        visibleBlocks = List.copyOf(found);
    }

    private static void invalidate() {
        visibleBlocks = List.of();
        ticks = 0;
    }
}
