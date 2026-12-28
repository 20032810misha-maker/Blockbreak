package dev.nightshade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class WorldOverlay {
    private static final double MAX_DISTANCE_SQUARED = 128.0 * 128.0;

    private WorldOverlay() {}

    public static void initialize() {
        WorldRenderEvents.AFTER_ENTITIES.register(WorldOverlay::render);
    }

    private static void render(WorldRenderContext context) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;

        boolean playerEsp = enabled("ESP");
        boolean playerTracers = enabled("Tracers");
        boolean entityEsp = enabled("Entity ESP");
        boolean entityTracers = enabled("Entity Tracers");
        boolean blockEsp = enabled("Block ESP");
        if (!playerEsp && !playerTracers && !entityEsp && !entityTracers && !blockEsp) return;

        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        PoseStack.Pose pose = context.matrices().last();
        VertexConsumer out = context.consumers().getBuffer(RenderTypes.lines());

        if (playerEsp || playerTracers || entityEsp || entityTracers) {
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (entity == mc.player || !entity.isAlive()) continue;
                if (mc.player.distanceToSqr(entity) > MAX_DISTANCE_SQUARED) continue;

                boolean player = entity instanceof Player;
                boolean livingNonPlayer = entity instanceof LivingEntity && !player;
                if ((!player || (!playerEsp && !playerTracers))
                        && (!livingNonPlayer || (!entityEsp && !entityTracers))) continue;

                AABB box = entity.getBoundingBox()
                        .move(-camera.x, -camera.y, -camera.z)
                        .inflate(0.035);
                if (player && playerEsp) drawBox(out, pose, box, 0xFFB987FF);
                if (livingNonPlayer && entityEsp) drawBox(out, pose, box, 0xFFFFB45E);

                Vec3 target = entity.position()
                        .add(0, entity.getBbHeight() * 0.55, 0)
                        .subtract(camera);
                if (player && playerTracers) {
                    line(out, pose, 0, 0, 0, (float) target.x, (float) target.y,
                            (float) target.z, 0xFFDBB8FF);
                }
                if (livingNonPlayer && entityTracers) {
                    line(out, pose, 0, 0, 0, (float) target.x, (float) target.y,
                            (float) target.z, 0xFFFFC27D);
                }
            }
        }

        if (blockEsp) {
            int color = BlockEspModule.color();
            for (BlockPos pos : BlockEspModule.visibleBlocks()) {
                AABB box = new AABB(pos).move(-camera.x, -camera.y, -camera.z).inflate(0.002);
                drawBox(out, pose, box, color);
            }
        }
    }

    private static boolean enabled(String name) {
        return NightshadeClient.MODULES.find(name).map(Module::enabled).orElse(false);
    }

    private static void drawBox(VertexConsumer out, PoseStack.Pose pose, AABB box, int color) {
        float x1 = (float) box.minX, y1 = (float) box.minY, z1 = (float) box.minZ;
        float x2 = (float) box.maxX, y2 = (float) box.maxY, z2 = (float) box.maxZ;
        line(out, pose, x1, y1, z1, x2, y1, z1, color);
        line(out, pose, x2, y1, z1, x2, y1, z2, color);
        line(out, pose, x2, y1, z2, x1, y1, z2, color);
        line(out, pose, x1, y1, z2, x1, y1, z1, color);
        line(out, pose, x1, y2, z1, x2, y2, z1, color);
        line(out, pose, x2, y2, z1, x2, y2, z2, color);
        line(out, pose, x2, y2, z2, x1, y2, z2, color);
        line(out, pose, x1, y2, z2, x1, y2, z1, color);
        line(out, pose, x1, y1, z1, x1, y2, z1, color);
        line(out, pose, x2, y1, z1, x2, y2, z1, color);
        line(out, pose, x2, y1, z2, x2, y2, z2, color);
        line(out, pose, x1, y1, z2, x1, y2, z2, color);
    }

    private static void line(VertexConsumer out, PoseStack.Pose pose,
                             float x1, float y1, float z1,
                             float x2, float y2, float z2, int color) {
        out.addVertex(pose, x1, y1, z1).setColor(color).setNormal(pose, 0, 1, 0);
        out.addVertex(pose, x2, y2, z2).setColor(color).setNormal(pose, 0, 1, 0);
    }
}
