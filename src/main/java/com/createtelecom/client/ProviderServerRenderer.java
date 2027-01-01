package com.createtelecom.client;

import com.createtelecom.CreateTelecom;
import com.createtelecom.block.NodeStatus;
import com.createtelecom.block.ProviderServerBlock;
import com.createtelecom.blockentity.ProviderServerBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Draws a formed provider server cuboid as one object.
 *
 * <p>The empty block-state model suppresses per-block cubes while a group is
 * formed. The controller then draws the outer shell once: one panel texture
 * over each whole side and one casing texture over the top and bottom,
 * instead of repeating a 16x16 frame on every block.</p>
 */
public class ProviderServerRenderer implements BlockEntityRenderer<ProviderServerBlockEntity> {
    private static final ResourceLocation SIDE_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "textures/block/provider_server_panel.png");
    private static final ResourceLocation CAP_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "textures/block/provider_server_casing.png");
    private static final RenderType CAP_TYPE = RenderType.entityCutoutNoCull(CAP_TEXTURE);

    private static RenderType sideType(NodeStatus status) {
        String suffix = switch (status) {
            case ACTIVE -> "active";
            case WARNING -> "warning";
            case FAULT -> "fault";
            default -> "idle";
        };
        return RenderType.entityCutoutNoCull(ResourceLocation.fromNamespaceAndPath(
                CreateTelecom.MODID, "textures/block/provider_server_panel_" + suffix + ".png"));
    }

    public ProviderServerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(ProviderServerBlockEntity server, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        if (!server.isController()) {
            return;
        }
        int width = Math.max(1, Math.min(ProviderServerBlockEntity.MAX_WIDTH, server.getWidth()));
        int height = Math.max(1, Math.min(ProviderServerBlockEntity.MAX_HEIGHT, server.getHeight()));
        if (width == 1 && height == 1) {
            // One block still uses the regular baked block model and item rendering.
            return;
        }

        float x0 = 0.0F;
        float z0 = 0.0F;
        float x1 = width;
        float z1 = width;
        float y0 = 0.0F;
        float y1 = height;

        NodeStatus status = server.getBlockState().hasProperty(ProviderServerBlock.STATUS)
                ? server.getBlockState().getValue(ProviderServerBlock.STATUS) : NodeStatus.IDLE;
        VertexConsumer side = bufferSource.getBuffer(sideType(status));
        drawSide(poseStack, side, x0, y0, z0, x1, y1, z1, packedLight, packedOverlay);

        VertexConsumer cap = bufferSource.getBuffer(CAP_TYPE);
        drawTop(poseStack, cap, x0, y0, z0, x1, y1, z1, packedLight, packedOverlay);
        drawBottom(poseStack, cap, x0, y0, z0, x1, y1, z1, packedLight, packedOverlay);
    }

    private static void drawSide(PoseStack poseStack, VertexConsumer consumer,
                                 float x0, float y0, float z0, float x1, float y1, float z1,
                                 int light, int overlay) {
        // North (-Z), viewed from outside: left is +X.
        quad(poseStack, consumer, light, overlay, 0, 0, -1,
                x1, y0, z0, 0, 1,
                x0, y0, z0, 1, 1,
                x0, y1, z0, 1, 0,
                x1, y1, z0, 0, 0);
        // South (+Z), viewed from outside: left is -X.
        quad(poseStack, consumer, light, overlay, 0, 0, 1,
                x0, y0, z1, 0, 1,
                x1, y0, z1, 1, 1,
                x1, y1, z1, 1, 0,
                x0, y1, z1, 0, 0);
        // West (-X), viewed from outside: left is -Z.
        quad(poseStack, consumer, light, overlay, -1, 0, 0,
                x0, y0, z0, 0, 1,
                x0, y0, z1, 1, 1,
                x0, y1, z1, 1, 0,
                x0, y1, z0, 0, 0);
        // East (+X), viewed from outside: left is +Z.
        quad(poseStack, consumer, light, overlay, 1, 0, 0,
                x1, y0, z1, 0, 1,
                x1, y0, z0, 1, 1,
                x1, y1, z0, 1, 0,
                x1, y1, z1, 0, 0);
    }

    private static void drawTop(PoseStack poseStack, VertexConsumer consumer,
                                float x0, float y0, float z0, float x1, float y1, float z1,
                                int light, int overlay) {
        // Top cap: texture north is up on the map.
        quad(poseStack, consumer, light, overlay, 0, 1, 0,
                x0, y1, z0, 0, 0,
                x0, y1, z1, 0, 1,
                x1, y1, z1, 1, 1,
                x1, y1, z0, 1, 0);
    }

    private static void drawBottom(PoseStack poseStack, VertexConsumer consumer,
                                   float x0, float y0, float z0, float x1, float y1, float z1,
                                   int light, int overlay) {
        quad(poseStack, consumer, light, overlay, 0, -1, 0,
                x0, y0, z0, 0, 0,
                x1, y0, z0, 1, 0,
                x1, y0, z1, 1, 1,
                x0, y0, z1, 0, 1);
    }

    private static void quad(PoseStack poseStack, VertexConsumer consumer, int light, int overlay,
                             float nx, float ny, float nz,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3) {
        PoseStack.Pose pose = poseStack.last();
        vertex(consumer, pose, light, overlay, nx, ny, nz, x0, y0, z0, u0, v0);
        vertex(consumer, pose, light, overlay, nx, ny, nz, x1, y1, z1, u1, v1);
        vertex(consumer, pose, light, overlay, nx, ny, nz, x2, y2, z2, u2, v2);
        vertex(consumer, pose, light, overlay, nx, ny, nz, x3, y3, z3, u3, v3);
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int light, int overlay,
                               float nx, float ny, float nz,
                               float x, float y, float z, float u, float v) {
        consumer.addVertex(pose, x, y, z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(overlay)
                .setLight(light)
                .setNormal(pose, nx, ny, nz);
    }

    @Override
    public int getViewDistance() {
        return 128;
    }

    /**
     * The controller draws the whole cuboid; its frustum bounds must cover
     * every member block, otherwise the server vanishes when the controller's
     * own 1x1x1 cell leaves the camera view.
     */
    @Override
    public AABB getRenderBoundingBox(ProviderServerBlockEntity server) {
        if (!server.isController()) {
            return new AABB(server.getBlockPos());
        }
        int width = Math.max(1, Math.min(ProviderServerBlockEntity.MAX_WIDTH, server.getWidth()));
        int height = Math.max(1, Math.min(ProviderServerBlockEntity.MAX_HEIGHT, server.getHeight()));
        return new AABB(server.getBlockPos()).expandTowards(width - 1, height - 1, width - 1);
    }
}
