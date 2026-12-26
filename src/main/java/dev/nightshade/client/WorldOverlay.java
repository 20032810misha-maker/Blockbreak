package dev.nightshade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.world.entity.Entity;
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
        Minecraft client = Minecraft.getInstance();
        if (client.level == null || client.player == null) return;

        boolean showEsp = NightshadeConfig.esp;
        boolean showTracers = NightshadeConfig.tracers;
        if (!showEsp && !showTracers) return;

        Vec3 camera = client.gameRenderer.getMainCamera().position();
        PoseStack.Pose pose = context.matrices().last();
        VertexConsumer vertices = context.consumers().getBuffer(RenderTypes.lines());

        for (Entity entity : client.level.entitiesForRendering()) {
            if (!(entity instanceof Player) || entity == client.player || !entity.isAlive()) continue;
            if (client.player.distanceToSqr(entity) > MAX_DISTANCE_SQUARED) continue;

            if (showEsp) {
                AABB box = entity.getBoundingBox().move(-camera.x, -camera.y, -camera.z).inflate(0.035);
                drawBox(vertices, pose, box, 0xFFB15CFF);
            }

            if (showTracers) {
                Vec3 target = entity.position()
                    .add(0.0, entity.getBbHeight() * 0.55, 0.0)
                    .subtract(camera);
                drawLine(vertices, pose, 0, 0, 0,
                    (float) target.x, (float) target.y, (float) target.z, 0xFFFF57C8);
            }
        }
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
        out.addVertex(pose, x1, y1, z1).setColor(color).setNormal(pose, 0, 1, 0);
        out.addVertex(pose, x2, y2, z2).setColor(color).setNormal(pose, 0, 1, 0);
    }
}
