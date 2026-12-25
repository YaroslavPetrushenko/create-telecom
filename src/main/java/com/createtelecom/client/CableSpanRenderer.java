package com.createtelecom.client;

import com.createtelecom.CreateTelecom;
import com.createtelecom.entity.CableSpanEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/** Renders a sagging cable span as a thin four-sided tube along its catenary-like curve. */
public class CableSpanRenderer extends EntityRenderer<CableSpanEntity> {
    private static final ResourceLocation DATA_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "textures/block/data_cable.png");
    private static final ResourceLocation FIBER_TEXTURE = ResourceLocation.fromNamespaceAndPath(
            CreateTelecom.MODID, "textures/block/fiber_cable.png");

    public CableSpanRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(CableSpanEntity entity) {
        return entity.kind() == CableSpanEntity.Kind.FIBER ? FIBER_TEXTURE : DATA_TEXTURE;
    }

    @Override
    public void render(CableSpanEntity entity, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        Vec3 worldStart = entity.start();
        Vec3 worldEnd = entity.end();
        if (worldStart.distanceToSqr(worldEnd) < 1.0E-4D) {
            return;
        }
        Vec3 origin = entity.getPosition(partialTick);
        Vec3 start = worldStart.subtract(origin);
        Vec3 end = worldEnd.subtract(origin);

        double length = start.distanceTo(end);
        double sag = CableSpanEntity.sagFor(start, end);
        int segments = Math.max(6, Math.min(64, (int) Math.ceil(length * 2.0D) + 4));
        float radius = entity.kind() == CableSpanEntity.Kind.FIBER ? 0.034F : 0.046F;

        Vec3[] ringCenters = new Vec3[segments + 1];
        Vec3[] sideBasis = new Vec3[segments + 1];
        Vec3[] upBasis = new Vec3[segments + 1];
        for (int i = 0; i <= segments; i++) {
            double t = i / (double) segments;
            ringCenters[i] = CableSpanEntity.curvePoint(start, end, sag, t);
            double ta = Math.max(0.0D, t - 0.01D);
            double tb = Math.min(1.0D, t + 0.01D);
            Vec3 tangent = CableSpanEntity.curvePoint(start, end, sag, tb)
                    .subtract(CableSpanEntity.curvePoint(start, end, sag, ta)).normalize();
            Vec3 reference = Math.abs(tangent.y) > 0.92D ? new Vec3(1.0D, 0.0D, 0.0D) : new Vec3(0.0D, 1.0D, 0.0D);
            Vec3 side = tangent.cross(reference).normalize();
            Vec3 up = side.cross(tangent).normalize();
            sideBasis[i] = side;
            upBasis[i] = up;
        }

        VertexConsumer consumer = bufferSource.getBuffer(
                RenderType.entityCutoutNoCull(getTextureLocation(entity)));
        PoseStack.Pose pose = poseStack.last();

        for (int i = 0; i < segments; i++) {
            double t0 = i / (double) segments;
            double t1 = (i + 1) / (double) segments;
            float u0 = (float) (t0 * length);
            float u1 = (float) (t1 * length);
            for (int sideIndex = 0; sideIndex < 4; sideIndex++) {
                double angle0 = sideIndex * Math.PI * 0.5D;
                double angle1 = (sideIndex + 1) * Math.PI * 0.5D;
                Vec3 normal0 = sideBasis[i].scale(Math.cos(angle0)).add(upBasis[i].scale(Math.sin(angle0))).normalize();
                Vec3 normal1 = sideBasis[i].scale(Math.cos(angle1)).add(upBasis[i].scale(Math.sin(angle1))).normalize();
                Vec3 normal0n = sideBasis[i + 1].scale(Math.cos(angle0)).add(upBasis[i + 1].scale(Math.sin(angle0))).normalize();
                Vec3 normal1n = sideBasis[i + 1].scale(Math.cos(angle1)).add(upBasis[i + 1].scale(Math.sin(angle1))).normalize();
                Vec3 a = ringCenters[i].add(normal0.scale(radius));
                Vec3 b = ringCenters[i].add(normal1.scale(radius));
                Vec3 c = ringCenters[i + 1].add(normal1n.scale(radius));
                Vec3 d = ringCenters[i + 1].add(normal0n.scale(radius));
                float v0 = sideIndex / 4.0F;
                float v1 = (sideIndex + 1) / 4.0F;
                vertex(consumer, pose, packedLight, normal0, a, u0, v0);
                vertex(consumer, pose, packedLight, normal1, b, u0, v1);
                vertex(consumer, pose, packedLight, normal1n, c, u1, v1);
                vertex(consumer, pose, packedLight, normal0n, d, u1, v0);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, PoseStack.Pose pose, int light,
                               Vec3 normal, Vec3 point, float u, float v) {
        consumer.addVertex(pose, (float) point.x, (float) point.y, (float) point.z)
                .setColor(255, 255, 255, 255)
                .setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, (float) normal.x, (float) normal.y, (float) normal.z);
    }
}
