package net.j40climb.florafauna_hammer.common.item.abilities.multiblock;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.Map;

/** Mining outlines follow the depth buffer; future stair placements and exposed lava remain visible through it. */
final class LegacyOutlineRenderer {
    private static final double EDGE = 0.005;
    private static final Map<Direction, VoxelShape> FACES = Map.of(
            Direction.NORTH, Shapes.box(0, 0, 0, 1, 1, EDGE),
            Direction.SOUTH, Shapes.box(0, 0, 1 - EDGE, 1, 1, 1),
            Direction.WEST, Shapes.box(0, 0, 0, EDGE, 1, 1),
            Direction.EAST, Shapes.box(1 - EDGE, 0, 0, 1, 1, 1),
            Direction.DOWN, Shapes.box(0, 0, 0, 1, EDGE, 1),
            Direction.UP, Shapes.box(0, 1 - EDGE, 0, 1, 1, 1));
    private static final RenderType PREVIEW = new RenderType("hammer_preview", DefaultVertexFormat.POSITION_COLOR_NORMAL,
            VertexFormat.Mode.LINES, 1536, false, false, () -> {
                RenderType.lines().setupRenderState();
                RenderSystem.disableDepthTest();
                RenderSystem.depthMask(false);
            }, () -> {
                RenderSystem.depthMask(true);
                RenderSystem.enableDepthTest();
                RenderType.lines().clearRenderState();
            }) {};

    static void draw(MultiBlockOutlineRenderer.Preview preview, MultiBufferSource buffers, PoseStack pose, Vec3 camera) {
        var origin = camera.scale(-1);
        var mining = buffers.getBuffer(RenderType.lines());
        for (var shape : preview.outlines()) drawEdges(shape, origin, pose, mining, 0xADBCA0E8);
        if (preview.placements().isEmpty() && preview.lava().isEmpty()) return;
        var warnings = buffers.getBuffer(PREVIEW);
        for (var stair : preview.placements()) drawEdges(stair, origin, pose, warnings, 0xD92DE7B1);
        for (var lava : preview.lava()) {
            drawEdges(FACES.get(lava.face()), origin.add(Vec3.atLowerCornerOf(lava.pos())), pose, warnings, 0xFFFF780D);
        }
    }

    private static void drawEdges(VoxelShape shape, Vec3 offset, PoseStack stack, VertexConsumer vertices, int color) {
        var pose = stack.last();
        shape.forAllEdges((x1, y1, z1, x2, y2, z2) -> {
            var normal = new Vec3(x2 - x1, y2 - y1, z2 - z1).normalize();
            vertices.addVertex(pose, (float) (offset.x + x1), (float) (offset.y + y1), (float) (offset.z + z1))
                    .setColor(color).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
            vertices.addVertex(pose, (float) (offset.x + x2), (float) (offset.y + y2), (float) (offset.z + z2))
                    .setColor(color).setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
        });
    }

    private LegacyOutlineRenderer() {}
}
