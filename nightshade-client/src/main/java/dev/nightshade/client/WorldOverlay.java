package dev.nightshade.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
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
        boolean esp = NightshadeClient.MODULES.find("ESP").map(Module::enabled).orElse(false);
        boolean tracers = NightshadeClient.MODULES.find("Tracers").map(Module::enabled).orElse(false);
        boolean blockEsp = NightshadeClient.MODULES.find("Block ESP").map(Module::enabled).orElse(false);
        if (!esp && !tracers && !blockEsp) return;

        Vec3 camera = mc.gameRenderer.getMainCamera().position();
        PoseStack.Pose pose = context.matrices().last();
        VertexConsumer out = context.consumers().getBuffer(RenderTypes.lines());

        if (esp || tracers) {
            for (Entity entity : mc.level.entitiesForRendering()) {
                if (!(entity instanceof Player) || entity == mc.player || !entity.isAlive()) continue;
                if (mc.player.distanceToSqr(entity) > MAX_DISTANCE_SQUARED) continue;
                AABB box = entity.getBoundingBox().move(-camera.x, -camera.y, -camera.z).inflate(0.035);
                if (esp) drawBox(out, pose, box, 0xFFB987FF);
                if (tracers) {
                    Vec3 target = entity.position().add(0, entity.getBbHeight() * 0.55, 0).subtract(camera);
                    line(out, pose, 0, 0, 0, (float) target.x, (float) target.y, (float) target.z, 0xFFDBB8FF);
                }
            }
        }

        if (blockEsp) renderBlocks(mc, out, pose, camera);
    }

    private static void renderBlocks(Minecraft mc, VertexConsumer out, PoseStack.Pose pose, Vec3 camera) {
        int range = BlockEspModule.range();
        BlockPos origin = mc.player.blockPosition();
        int minY = Math.max(mc.level.getMinY(), origin.getY() - Math.min(8, range));
        int maxY = Math.min(mc.level.getMaxY(), origin.getY() + Math.min(8, range));
        var selected = BlockEspModule.selectedBlocks();
        int color = BlockEspModule.color();

        for (BlockPos pos : BlockPos.betweenClosed(
                origin.getX() - range, minY, origin.getZ() - range,
                origin.getX() + range, maxY, origin.getZ() + range)) {
            if (mc.player.distanceToSqr(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) > (double) range * range) continue;
            BlockState state = mc.level.getBlockState(pos);
            if (state.isAir() || !selected.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()))) continue;
            AABB box = new AABB(pos).move(-camera.x, -camera.y, -camera.z).inflate(0.002);
            drawBox(out, pose, box, color);
        }
    }

    private static void drawBox(VertexConsumer out, PoseStack.Pose pose, AABB b, int color) {
        float x1=(float)b.minX, y1=(float)b.minY, z1=(float)b.minZ;
        float x2=(float)b.maxX, y2=(float)b.maxY, z2=(float)b.maxZ;
        line(out,pose,x1,y1,z1,x2,y1,z1,color); line(out,pose,x2,y1,z1,x2,y1,z2,color);
        line(out,pose,x2,y1,z2,x1,y1,z2,color); line(out,pose,x1,y1,z2,x1,y1,z1,color);
        line(out,pose,x1,y2,z1,x2,y2,z1,color); line(out,pose,x2,y2,z1,x2,y2,z2,color);
        line(out,pose,x2,y2,z2,x1,y2,z2,color); line(out,pose,x1,y2,z2,x1,y2,z1,color);
        line(out,pose,x1,y1,z1,x1,y2,z1,color); line(out,pose,x2,y1,z1,x2,y2,z1,color);
        line(out,pose,x2,y1,z2,x2,y2,z2,color); line(out,pose,x1,y1,z2,x1,y2,z2,color);
    }

    private static void line(VertexConsumer out, PoseStack.Pose pose, float x1,float y1,float z1,float x2,float y2,float z2,int color) {
        out.addVertex(pose,x1,y1,z1).setColor(color).setNormal(pose,0,1,0);
        out.addVertex(pose,x2,y2,z2).setColor(color).setNormal(pose,0,1,0);
    }
}
