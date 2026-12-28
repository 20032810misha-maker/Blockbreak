package dev.nightshade.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/** Configuration and incrementally tick-scanned results for the block overlay. */
public final class BlockEspModule extends Module {
    private static final int POSITIONS_PER_TICK = 2048;
    private static final Set<Identifier> BLOCKS = ConcurrentHashMap.newKeySet();
    private static volatile List<BlockPos> visibleBlocks = List.of();
    private static volatile int range = 12;
    private static volatile int color = 0xFFB987FF;

    private static Object scanLevel;
    private static BlockPos scanCenter;
    private static int scanRange;
    private static int minY;
    private static int maxY;
    private static int x;
    private static int y;
    private static int z;
    private static ArrayList<BlockPos> found = new ArrayList<>();
    private static boolean scanning;
    private static int idleTicks;

    public BlockEspModule() {
        super("Block ESP", "Highlights selected block types through the world", Category.RENDER);
        BLOCKS.add(Identifier.parse("minecraft:diamond_ore"));
        BLOCKS.add(Identifier.parse("minecraft:deepslate_diamond_ore"));
        BLOCKS.add(Identifier.parse("minecraft:ancient_debris"));
    }

    static void applyConfig(int configuredRange, int configuredColor, Set<Identifier> blocks) {
        range = Math.max(4, Math.min(32, configuredRange));
        color = configuredColor | 0xFF000000;
        BLOCKS.clear();
        BLOCKS.addAll(blocks);
        invalidate();
    }

    public static Set<Identifier> selectedBlocks() { return Set.copyOf(BLOCKS); }

    public static void setSelected(String id, boolean selected) {
        Identifier key = Identifier.parse(id);
        boolean changed = selected ? BLOCKS.add(key) : BLOCKS.remove(key);
        if (changed) {
            invalidate();
            persistConfig();
        }
    }

    public static int range() { return range; }

    public static void setRange(int value) {
        int next = Math.max(4, Math.min(32, value));
        if (range != next) {
            range = next;
            invalidate();
            persistConfig();
        }
    }

    public static int color() { return color; }

    public static void setColor(int argb) {
        int next = argb | 0xFF000000;
        if (color != next) {
            color = next;
            persistConfig();
        }
    }

    public static List<BlockPos> visibleBlocks() { return visibleBlocks; }

    private static void persistConfig() {
        BlockEspConfig.save(Minecraft.getInstance());
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            invalidate();
            scanLevel = null;
            return;
        }
        if (!NightshadeClient.MODULES.find("Block ESP").map(Module::enabled).orElse(false)) {
            invalidate();
            return;
        }

        Set<Identifier> selected = selectedBlocks();
        if (selected.isEmpty()) {
            visibleBlocks = List.of();
            scanning = false;
            idleTicks = 0;
            return;
        }

        BlockPos center = mc.player.blockPosition();
        int movementThreshold = Math.max(2, range / 2);
        if (scanLevel != mc.level || scanCenter == null
                || scanCenter.distManhattan(center) >= movementThreshold) {
            beginScan(mc, center);
        } else if (!scanning && scanRange != range) {
            beginScan(mc, center);
        } else if (!scanning && ++idleTicks >= 10) {
            // Refresh periodically so placed or broken blocks do not leave stale ESP results.
            beginScan(mc, center, false);
        } else if (!scanning && scanRange != range) {
            beginScan(mc, center, false);
        } else if (!scanning && ++idleTicks >= 10) {
            // Refresh periodically so placed or broken blocks do not leave stale ESP results.
            beginScan(mc, center, true);
        }

        int checked = 0;
        while (scanning && checked < POSITIONS_PER_TICK) {
            BlockPos pos = new BlockPos(x, y, z);
            if (mc.player.distanceToSqr(x + 0.5, y + 0.5, z + 0.5)
                    <= (double) scanRange * scanRange) {
                BlockState state = mc.level.getBlockState(pos);
                if (!state.isAir()
                        && selected.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) {
                    found.add(pos);
                }
            }
            checked++;
            advance();
        }
    }

    private static void beginScan(Minecraft mc, BlockPos center, boolean keepPreviousResults) {
        scanLevel = mc.level;
        scanCenter = center.immutable();
        scanRange = range;
        // Scan the full configured radius vertically as well as horizontally.
        minY = Math.max(mc.level.getMinY(), center.getY() - scanRange);
        maxY = Math.min(mc.level.getMaxY() - 1, center.getY() + scanRange);
        x = center.getX() - scanRange;
        y = minY;
        z = center.getZ() - scanRange;
        found = new ArrayList<>();
        idleTicks = 0;
        scanning = true;
        if (!keepPreviousResults) {
            visibleBlocks = List.of();
        }
    }

    private static void advance() {
        if (++x > scanCenter.getX() + scanRange) {
            x = scanCenter.getX() - scanRange;
            if (++z > scanCenter.getZ() + scanRange) {
                z = scanCenter.getZ() - scanRange;
                if (++y > maxY) {
                    visibleBlocks = List.copyOf(found);
                    scanning = false;
                }
            }
        }
    }

    private static void invalidate() {
        visibleBlocks = List.of();
        found = new ArrayList<>();
        scanning = false;
        idleTicks = 0;
        scanCenter = null;
    }
}
