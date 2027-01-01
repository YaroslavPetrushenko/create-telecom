package com.createtelecom.entity;

import com.simibubi.create.AllItems;
import com.createtelecom.registry.ModEntities;
import com.createtelecom.registry.ModItems;
import com.createtelecom.telecom.CableCurve;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;

/**
 * A point-to-point cable that hangs with sag between two clicked block points.
 *
 * <p>The server keeps an index of loaded span entities so the data and fibre
 * network searches can treat a span as an edge between its two anchor blocks.
 * The entity itself is only the rendered cable; it has no model or AI.</p>
 */
public class CableSpanEntity extends Entity {
    public enum Kind {
        DATA, FIBER;

        public int id() {
            return this == FIBER ? 1 : 0;
        }

        public static Kind byId(int id) {
            return id == 1 ? FIBER : DATA;
        }
    }

    private static final EntityDataAccessor<Byte> KIND =
            SynchedEntityData.defineId(CableSpanEntity.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Vector3f> START =
            SynchedEntityData.defineId(CableSpanEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> END =
            SynchedEntityData.defineId(CableSpanEntity.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<BlockPos> START_BLOCK =
            SynchedEntityData.defineId(CableSpanEntity.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<BlockPos> END_BLOCK =
            SynchedEntityData.defineId(CableSpanEntity.class, EntityDataSerializers.BLOCK_POS);

    /** Loaded spans indexed by server level; used by graph searches. */
    private static final Map<ServerLevel, Set<CableSpanEntity>> SERVER_SPANS = new WeakHashMap<>();

    public CableSpanEntity(EntityType<? extends CableSpanEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, (byte) 0);
        builder.define(START, new Vector3f());
        builder.define(END, new Vector3f());
        builder.define(START_BLOCK, BlockPos.ZERO);
        builder.define(END_BLOCK, BlockPos.ZERO);
    }

    public static CableSpanEntity create(Level level, Kind kind, Vec3 start, Vec3 end,
                                         BlockPos startBlock, BlockPos endBlock) {
        CableSpanEntity entity = new CableSpanEntity(ModEntities.CABLE_SPAN.get(), level);
        entity.setPos(start.x, start.y, start.z);
        entity.applySpan(kind, start, end, startBlock, endBlock);
        return entity;
    }

    private void applySpan(Kind kind, Vec3 start, Vec3 end, BlockPos startBlock, BlockPos endBlock) {
        entityData.set(KIND, (byte) kind.id());
        entityData.set(START, new Vector3f((float) start.x, (float) start.y, (float) start.z));
        entityData.set(END, new Vector3f((float) end.x, (float) end.y, (float) end.z));
        entityData.set(START_BLOCK, startBlock.immutable());
        entityData.set(END_BLOCK, endBlock.immutable());
        refreshBoundingBox();
    }

    public Kind kind() {
        return Kind.byId(entityData.get(KIND));
    }

    public Vec3 start() {
        Vector3f value = entityData.get(START);
        return new Vec3(value.x(), value.y(), value.z());
    }

    public Vec3 end() {
        Vector3f value = entityData.get(END);
        return new Vec3(value.x(), value.y(), value.z());
    }

    public BlockPos startBlock() {
        return entityData.get(START_BLOCK);
    }

    public BlockPos endBlock() {
        return entityData.get(END_BLOCK);
    }

    /** The other endpoint block of this span, or null when the span is not attached to {@code pos}. */
    public BlockPos otherBlock(BlockPos pos) {
        if (pos.equals(startBlock())) {
            return endBlock();
        }
        if (pos.equals(endBlock())) {
            return startBlock();
        }
        return null;
    }

    /** All loaded spans with an endpoint attached to the given block position. */
    public static List<CableSpanEntity> attachedTo(ServerLevel level, BlockPos pos) {
        return attachedTo(level, pos, null);
    }

    /** Loaded spans of one material attached to {@code pos}. */
    public static List<CableSpanEntity> attachedTo(ServerLevel level, BlockPos pos, Kind kind) {
        Set<CableSpanEntity> spans = SERVER_SPANS.get(level);
        if (spans == null || spans.isEmpty()) {
            return List.of();
        }
        List<CableSpanEntity> result = new ArrayList<>();
        for (CableSpanEntity span : spans) {
            if (!span.isRemoved()
                    && (kind == null || span.kind() == kind)
                    && (pos.equals(span.startBlock()) || pos.equals(span.endBlock()))) {
                result.add(span);
            }
        }
        return result;
    }

    public static double sagFor(Vec3 start, Vec3 end) {
        return CableCurve.sagForHorizontal(Math.hypot(end.x - start.x, end.z - start.z));
    }

    public double sag() {
        return sagFor(start(), end());
    }

    public static Vec3 curvePoint(Vec3 start, Vec3 end, double sag, double t) {
        double x = CableCurve.lerp(start.x, end.x, t);
        double y = CableCurve.y(start.y, end.y, sag, t);
        double z = CableCurve.lerp(start.z, end.z, t);
        return new Vec3(x, y, z);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        refreshBoundingBox();
        if (level() instanceof ServerLevel serverLevel) {
            SERVER_SPANS.computeIfAbsent(serverLevel, ignored -> Collections.newSetFromMap(new java.util.IdentityHashMap<>()))
                    .add(this);
        }
    }

    @Override
    public void tick() {
        super.tick();
        // Entity position packets can reset the default 0.25-box after the
        // synched span data has already arrived; keep the full span selectable.
        refreshBoundingBox();
    }

    @Override
    public void onRemovedFromLevel() {
        if (level() instanceof ServerLevel serverLevel) {
            Set<CableSpanEntity> spans = SERVER_SPANS.get(serverLevel);
            if (spans != null) {
                spans.remove(this);
            }
        }
        super.onRemovedFromLevel();
    }

    @Override
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean isAttackable() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        refreshBoundingBox();
    }

    private void refreshBoundingBox() {
        Vec3 start = start();
        Vec3 end = end();
        double sag = sagFor(start, end);
        double minX = Math.min(start.x, end.x) - 0.22D;
        double maxX = Math.max(start.x, end.x) + 0.22D;
        double minZ = Math.min(start.z, end.z) - 0.22D;
        double maxZ = Math.max(start.z, end.z) + 0.22D;
        double minY = Math.min(start.y, end.y) - sag - 0.22D;
        double maxY = Math.max(start.y, end.y) + 0.22D;
        setBoundingBox(new AABB(minX, minY, minZ, maxX, maxY, maxZ));
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distanceSqr) {
        return distanceSqr < 256.0D * 256.0D;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (level() instanceof ServerLevel && source.getEntity() instanceof Player player
                && holdsWrench(player)) {
            cut(player, !player.getAbilities().instabuild);
            return true;
        }
        return false;
    }

    @Override
    public InteractionResult interact(Player player, InteractionHand hand) {
        if (holdsWrench(player)) {
            if (!level().isClientSide) {
                cut(player, !player.getAbilities().instabuild);
            }
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /** Cables are removed only with Create's wrench, never by hand or another item. */
    public static boolean holdsWrench(Player player) {
        return player.getMainHandItem().is(AllItems.WRENCH.get())
                || player.getOffhandItem().is(AllItems.WRENCH.get());
    }

    private void cut(Player player, boolean drop) {
        if (isRemoved()) {
            return;
        }
        if (drop) {
            spawnAtLocation(new ItemStack(kind() == Kind.FIBER
                    ? ModItems.FIBER_CABLE.get() : ModItems.DATA_CABLE.get()));
        }
        discard();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putByte("Kind", (byte) kind().id());
        Vec3 start = start();
        Vec3 end = end();
        tag.putDouble("StartX", start.x);
        tag.putDouble("StartY", start.y);
        tag.putDouble("StartZ", start.z);
        tag.putDouble("EndX", end.x);
        tag.putDouble("EndY", end.y);
        tag.putDouble("EndZ", end.z);
        tag.putLong("StartBlock", startBlock().asLong());
        tag.putLong("EndBlock", endBlock().asLong());
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        Kind kind = Kind.byId(tag.getByte("Kind"));
        Vec3 start = new Vec3(tag.getDouble("StartX"), tag.getDouble("StartY"), tag.getDouble("StartZ"));
        Vec3 end = new Vec3(tag.getDouble("EndX"), tag.getDouble("EndY"), tag.getDouble("EndZ"));
        applySpan(kind, start, end, BlockPos.of(tag.getLong("StartBlock")), BlockPos.of(tag.getLong("EndBlock")));
    }
}
