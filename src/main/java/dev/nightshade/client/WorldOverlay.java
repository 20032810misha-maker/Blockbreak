package dev.nightshade.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class WorldOverlay {
    private static final int MAX_BLOCK_MARKERS = 256;
    private static final int SCAN_RADIUS = 16;
    private static final int SCAN_VERTICAL = 12;

    private static final RenderPipeline THROUGH_WALLS_LINES_PIPELINE = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.LINES_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("nightshade", "pipeline/esp_lines"))
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .build()
    );
    private static final RenderType THROUGH_WALLS_LINES = RenderType.create(
        "nightshade_esp_lines", RenderSetup.builder(THROUGH_WALLS_LINES_PIPELINE).createRenderSetup()
    );

    private static final RenderPipeline THROUGH_WALLS_FILL_PIPELINE = RenderPipelines.register(
        RenderPipeline.builder(RenderPipelines.DEBUG_FILLED_SNIPPET)
            .withLocation(Identifier.fromNamespaceAndPath("nightshade", "pipeline/esp_fill"))
            .withVertexFormat(DefaultVertexFormat.POSITION_COLOR, VertexFormat.Mode.QUADS)
            .withDepthTestFunction(DepthTestFunction.NO_DEPTH_TEST)
            .withDepthWrite(false)
            .withCull(false)
            .build()
    );
    private static final RenderType THROUGH_WALLS_FILL = RenderType.create(
        "nightshade_esp_fill", RenderSetup.builder(THROUGH_WALLS_FILL_PIPELINE).createRenderSetup()
    );

    private static final List<BlockPos> BLOCK_MARKERS = new ArrayList<>();
    private static int scanCooldown;

    private WorldOverlay() {}

    public static void initialize() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldOverlay::render);
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.level == null || client.player == null || !NightshadeConfig.espBlocks) {
                BLOCK_MARKERS.clear();
                scanCooldown = 0;
                return;
            }
            if (scanCooldown-- <= 0) {
                scanCooldown = 8;
                scanNearbyBlocks(client);
            }
        });
    }

    private static void scanNearbyBlocks(Minecraft client) {
        BLOCK_MARKERS.clear();
        int range = SCAN_RADIUS;
        BlockPos origin = client.player.blockPosition();
        int minY = Math.max(client.level.getMinY(), origin.getY() - SCAN_VERTICAL);
        int maxY = Math.min(client.level.getMaxY() - 1, origin.getY() + SCAN_VERTICAL);
        outer:
        for (int x = origin.getX() - range; x <= origin.getX() + range; x++) {
            for (int z = origin.getZ() - range; z <= origin.getZ() + range; z++) {
                for (int y = minY; y <= maxY; y++) {
                    BlockPos pos = new BlockPos(x, y, z);
                    if (!client.level.hasChunkAt(pos)) continue;
                    if (isSelectedBlock(client.level.getBlockState(pos).getBlock())) {
                        BLOCK_MARKERS.add(pos.immutable());
                        if (BLOCK_MARKERS.size() >= MAX_BLOCK_MARKERS) break outer;
                    }
                }
            }
        }
    }

    private static boolean isSelectedBlock(Block block) {
        return (NightshadeConfig.oreDiamond && (block == Blocks.DIAMOND_ORE || block == Blocks.DEEPSLATE_DIAMOND_ORE))
            || (NightshadeConfig.oreAncientDebris && block == Blocks.ANCIENT_DEBRIS)
            || (NightshadeConfig.oreEmerald && (block == Blocks.EMERALD_ORE || block == Blocks.DEEPSLATE_EMERALD_ORE))
            || (NightshadeConfig.oreGold && (block == Blocks.GOLD_ORE || block == Blocks.DEEPSLATE_GOLD_ORE || block == Blocks.NETHER_GOLD_ORE))
            || (NightshadeConfig.oreIron && (block == Blocks.IRON_ORE || block == Blocks.DEEPSLATE_IRON_ORE))
            || (NightshadeConfig.oreCoal && (block == Blocks.COAL_ORE || block == Blocks.DEEPSLATE_COAL_ORE))
            || (NightshadeConfig.oreLapis && (block == Blocks.LAPIS_ORE || block == Blocks.DEEPSLATE_LAPIS_ORE))
            || (NightshadeConfig.oreRedstone && (block == Blocks.REDSTONE_ORE || block == Blocks.DEEPSLATE_REDSTONE_ORE));
    }

    private static void render(WorldRenderContext context) {
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;

        boolean showPlayers = NightshadeConfig.esp && NightshadeConfig.espPlayers;
        boolean showMobs = NightshadeConfig.esp && NightshadeConfig.espMobs;
        boolean showTracers = NightshadeConfig.tracers;
        boolean showBlocks = NightshadeConfig.espBlocks;
        if (!showPlayers && !showMobs && !showTracers && !showBlocks) return;

        Vec3 camera = client.gameRenderer.getMainCamera().position();
        PoseStack.Pose pose = context.matrices().last();
        double maxDistance = NightshadeConfig.espRange * (double) NightshadeConfig.espRange;

        VertexConsumer lines = null;
        VertexConsumer fills = null;

        if (showPlayers || showMobs || showTracers || showBlocks) {
            lines = context.consumers().getBuffer(THROUGH_WALLS_LINES);
        }
        if (showPlayers || showMobs || showBlocks) {
            fills = context.consumers().getBuffer(THROUGH_WALLS_FILL);
        }

        if (showPlayers || showMobs || showTracers) {
            for (Entity entity : client.level.entitiesForRendering()) {
                if (entity == client.player || !entity.isAlive()) continue;
                boolean player = entity instanceof Player;
                boolean mob = entity instanceof Mob;
                if (!(player && (showPlayers || showTracers)) && !(mob && showMobs)) continue;
                if (client.player.distanceToSqr(entity) > maxDistance) continue;

                int color = player ? NightshadeConfig.playerEspColor : NightshadeConfig.mobEspColor;
                if ((showPlayers && player) || (showMobs && mob)) {
                    AABB box = entity.getBoundingBox().move(-camera.x, -camera.y, -camera.z).inflate(0.025);
                    drawFilledBox(fills, pose, box, withAlpha(color, NightshadeConfig.espFillOpacity));
                    drawBox(lines, pose, box, color);
                }
                if (showTracers && player) {
                    Vec3 target = entity.position().add(0.0, entity.getBbHeight() * 0.55, 0.0).subtract(camera);
                    drawLine(lines, pose, 0, 0, 0,
                        (float) target.x, (float) target.y, (float) target.z, NightshadeConfig.tracerColor);
                }
            }
        }

        if (showBlocks) {
            for (BlockPos pos : BLOCK_MARKERS) {
                if (client.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > maxDistance) continue;
                AABB box = new AABB(pos).move(-camera.x, -camera.y, -camera.z).inflate(0.008);
                drawFilledBox(fills, pose, box, withAlpha(NightshadeConfig.blockEspColor, NightshadeConfig.espFillOpacity));
                drawBox(lines, pose, box, NightshadeConfig.blockEspColor);
            }
        }
    }

    private static int withAlpha(int argb, int alpha) {
        return (argb & 0x00FFFFFF) | ((Math.max(0, Math.min(255, alpha)) & 0xFF) << 24);
    }

    private static void drawFilledBox(VertexConsumer out, PoseStack.Pose pose, AABB b, int color) {
        if (out == null || (color >>> 24) == 0) return;
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        quad(out, pose, x1,y1,z1, x2,y1,z1, x2,y1,z2, x1,y1,z2, color);
        quad(out, pose, x1,y2,z1, x1,y2,z2, x2,y2,z2, x2,y2,z1, color);
        quad(out, pose, x1,y1,z1, x1,y2,z1, x2,y2,z1, x2,y1,z1, color);
        quad(out, pose, x1,y1,z2, x2,y1,z2, x2,y2,z2, x1,y2,z2, color);
        quad(out, pose, x1,y1,z1, x1,y1,z2, x1,y2,z2, x1,y2,z1, color);
        quad(out, pose, x2,y1,z1, x2,y2,z1, x2,y2,z2, x2,y1,z2, color);
    }

    private static void quad(VertexConsumer out, PoseStack.Pose pose,
                             float ax,float ay,float az, float bx,float by,float bz,
                             float cx,float cy,float cz, float dx,float dy,float dz, int color) {
        out.addVertex(pose, ax, ay, az).setColor(color);
        out.addVertex(pose, bx, by, bz).setColor(color);
        out.addVertex(pose, cx, cy, cz).setColor(color);
        out.addVertex(pose, dx, dy, dz).setColor(color);
    }

    private static void drawBox(VertexConsumer out, PoseStack.Pose pose, AABB box, int color) {
        float x1 = (float) box.minX, y1 = (float) box.minY, z1 = (float) box.minZ;
        float x2 = (float) box.maxX, y2 = (float) box.maxY, z2 = (float) box.maxZ;
        drawLine(out, pose, x1,y1,z1, x2,y1,z1, color);
        drawLine(out, pose, x2,y1,z1, x2,y1,z2, color);
        drawLine(out, pose, x2,y1,z2, x1,y1,z2, color);
        drawLine(out, pose, x1,y1,z2, x1,y1,z1, color);
        drawLine(out, pose, x1,y2,z1, x2,y2,z1, color);
        drawLine(out, pose, x2,y2,z1, x2,y2,z2, color);
        drawLine(out, pose, x2,y2,z2, x1,y2,z2, color);
        drawLine(out, pose, x1,y2,z2, x1,y2,z1, color);
        drawLine(out, pose, x1,y1,z1, x1,y2,z1, color);
        drawLine(out, pose, x2,y1,z1, x2,y2,z1, color);
        drawLine(out, pose, x2,y1,z2, x2,y2,z2, color);
        drawLine(out, pose, x1,y1,z2, x1,y2,z2, color);
    }

    private static void drawLine(VertexConsumer out, PoseStack.Pose pose,
                                 float x1, float y1, float z1,
                                 float x2, float y2, float z2, int color) {
        if (out == null) return;
        out.addVertex(pose, x1, y1, z1).setColor(color).setNormal(pose, 0, 1, 0);
        out.addVertex(pose, x2, y2, z2).setColor(color).setNormal(pose, 0, 1, 0);
    }
}
