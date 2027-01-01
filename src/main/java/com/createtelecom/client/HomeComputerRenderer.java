package com.createtelecom.client;

import com.createtelecom.CreateTelecom;
import com.createtelecom.block.HomeComputerBlock;
import com.createtelecom.blockentity.HomeComputerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/**
 * Draws the author's laptop model from PC.json. The screen is hinged at 75
 * degrees, which vanilla block elements cannot express (their limit is 45),
 * so the two slabs are rendered here with exact UVs from the supplied model.
 */
public class HomeComputerRenderer implements BlockEntityRenderer<HomeComputerBlockEntity> {
    private static final ResourceLocation SCREEN_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "textures/block/home_computer.png");
    private static final ResourceLocation BASE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "textures/block/home_computer_keyboard.png");

    // UV rectangles from PC.json, normalized to 0..1 (16 UV units over a 32 px atlas).
    private static final float[][] BASE_UV = {
            uv(6, 0, 12, 0.5F),    // north
            uv(6, 0.5F, 12, 1),    // south
            uv(6, 1, 10, 1.5F),    // east
            uv(6, 1.5F, 10, 2),    // west
            uv(0, 0, 6, 4),        // up
            uv(0, 4, 6, 8),        // down
    };
    private static final float[][] SCREEN_UV = {
            uv(6, 0, 12, 0.5F),
            uv(6, 0.5F, 12, 1),
            uv(6, 1, 10, 1.5F),
            uv(6, 1.5F, 10, 2),
            uv(0, 0, 6, 4),
            uv(0, 4, 6, 8),
    };
    /** Simple per-face shading so the entity-rendered slabs read as solid 3D. */
    private static final float[] FACE_SHADE = {0.72F, 0.86F, 0.80F, 0.80F, 1.0F, 0.52F};

    public HomeComputerRenderer(BlockEntityRendererProvider.Context context) {
    }

    private static float[] uv(float u0, float v0, float u1, float v1) {
        return new float[]{u0 / 16.0F, v0 / 16.0F, u1 / 16.0F, v1 / 16.0F};
    }

    @Override
    public void render(HomeComputerBlockEntity computer, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Direction facing = computer.getBlockState().hasProperty(HomeComputerBlock.FACING)
                ? computer.getBlockState().getValue(HomeComputerBlock.FACING) : Direction.SOUTH;
        poseStack.pushPose();
        if (facing != Direction.SOUTH) {
            poseStack.translate(0.5F, 0.0F, 0.5F);
            poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot()));
            poseStack.translate(-0.5F, 0.0F, -0.5F);
        }
        VertexConsumer base = bufferSource.getBuffer(RenderType.entityCutoutNoCull(BASE_TEXTURE));
        drawBox(poseStack, base, packedLight, packedOverlay,
                2.0F, 0.0F, 3.0F, 14.0F, 1.0F, 11.0F, BASE_UV);

        VertexConsumer screen = bufferSource.getBuffer(RenderType.entityCutoutNoCull(SCREEN_TEXTURE));
        float pivotX = 2.0F / 16.0F;
        float pivotY = 8.0F / 16.0F;
        float pivotZ = 0.0F;
        poseStack.pushPose();
        poseStack.translate(pivotX, pivotY, pivotZ);
        poseStack.mulPose(Axis.XP.rotationDegrees(75.0F));
        poseStack.translate(-pivotX, -pivotY, -pivotZ);
        drawBox(poseStack, screen, packedLight, packedOverlay,
                2.0F, 8.0F, 0.0F, 14.0F, 9.0F, 8.0F, SCREEN_UV);
        poseStack.popPose();
        poseStack.popPose();
    }

    private static void drawBox(PoseStack poseStack, VertexConsumer consumer, int light, int overlay,
                                float fx0, float fy0, float fz0, float fx1, float fy1, float fz1,
                                float[][] uvs) {
        float x0 = fx0 / 16.0F;
        float y0 = fy0 / 16.0F;
        float z0 = fz0 / 16.0F;
        float x1 = fx1 / 16.0F;
        float y1 = fy1 / 16.0F;
        float z1 = fz1 / 16.0F;

        // North (-Z)
        float[] u = uvs[0];
        quad(poseStack, consumer, light, overlay, 0, 0, -1, FACE_SHADE[0],
                x1, y0, z0, u[0], u[3],
                x0, y0, z0, u[2], u[3],
                x0, y1, z0, u[2], u[1],
                x1, y1, z0, u[0], u[1]);
        // South (+Z)
        u = uvs[1];
        quad(poseStack, consumer, light, overlay, 0, 0, 1, FACE_SHADE[1],
                x0, y0, z1, u[0], u[3],
                x1, y0, z1, u[2], u[3],
                x1, y1, z1, u[2], u[1],
                x0, y1, z1, u[0], u[1]);
        // East (+X)
        u = uvs[2];
        quad(poseStack, consumer, light, overlay, 1, 0, 0, FACE_SHADE[2],
                x1, y0, z1, u[0], u[3],
                x1, y0, z0, u[2], u[3],
                x1, y1, z0, u[2], u[1],
                x1, y1, z1, u[0], u[1]);
        // West (-X)
        u = uvs[3];
        quad(poseStack, consumer, light, overlay, -1, 0, 0, FACE_SHADE[3],
                x0, y0, z0, u[0], u[3],
                x0, y0, z1, u[2], u[3],
                x0, y1, z1, u[2], u[1],
                x0, y1, z0, u[0], u[1]);
        // Up (+Y)
        u = uvs[4];
        quad(poseStack, consumer, light, overlay, 0, 1, 0, FACE_SHADE[4],
                x0, y1, z0, u[0], u[1],
                x0, y1, z1, u[0], u[3],
                x1, y1, z1, u[2], u[3],
                x1, y1, z0, u[2], u[1]);
        // Down (-Y)
        u = uvs[5];
        quad(poseStack, consumer, light, overlay, 0, -1, 0, FACE_SHADE[5],
                x0, y0, z0, u[0], u[1],
                x1, y0, z0, u[2], u[1],
                x1, y0, z1, u[2], u[3],
                x0, y0, z1, u[0], u[3]);
    }

    private static void quad(PoseStack poseStack, VertexConsumer consumer, int light, int overlay,
                             float nx, float ny, float nz, float shade,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3) {
        PoseStack.Pose pose = poseStack.last();
        vertex(consumer, pose, light, overlay, nx, ny, nz, shade, x0, y0, z0, u0, v0);
        vertex(consumer, pose, light, overlay, nx, ny, nz, shade, x1, y1, z1, u1, v1);
        vertex(consumer, pose, light, overlay, nx, ny, nz, shade, x2, y2, z2, u2, v2);
        vertex(consumer, pose, light, overlay, nx, ny, nz, shade, x3, y3, z3, u3, v3);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int light, int overlay,
                               float nx, float ny, float nz, float shade,
                               float x, float y, float z, float u, float v) {
        int c = Math.max(0, Math.min(255, Math.round(255.0F * shade)));
        consumer.addVertex(pose, x, y, z)
                .setColor(c, c, c, 255)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }
}
