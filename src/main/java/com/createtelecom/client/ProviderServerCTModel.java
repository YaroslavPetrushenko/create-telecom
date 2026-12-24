package com.createtelecom.client;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.HorizontalCTBehaviour;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Client-side equivalent of Create's fluid tank model: removes internal faces
 * between blocks of the same server cuboid and shifts UVs to the connected
 * 4x4 casing sheet so a 3x3 server looks like one big cabinet.
 */
public class ProviderServerCTModel extends CTModel {
    protected static final ModelProperty<CullData> CULL_PROPERTY = new ModelProperty<>();

    public ProviderServerCTModel(BakedModel originalModel, CTSpriteShiftEntry shift) {
        super(originalModel, new ServerCTBehaviour(shift));
    }

    @Override
    protected ModelData.Builder gatherModelData(ModelData.Builder builder, BlockAndTintGetter world,
                                                BlockPos pos, BlockState state, ModelData blockEntityData) {
        builder = super.gatherModelData(builder, world, pos, state, blockEntityData);
        CullData cull = new CullData();
        for (Direction direction : Direction.values()) {
            if (ConnectivityHandler.isConnected(world, pos, pos.relative(direction))) {
                cull.culled[direction.get3DDataValue()] = true;
            }
        }
        return builder.with(CULL_PROPERTY, cull);
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource rand,
                                    ModelData extraData, RenderType renderType) {
        if (side != null) {
            return Collections.emptyList();
        }
        CullData cull = extraData.get(CULL_PROPERTY);
        if (cull == null) {
            return super.getQuads(state, null, rand, extraData, renderType);
        }
        List<BakedQuad> quads = new ArrayList<>();
        for (Direction direction : Direction.values()) {
            if (!cull.culled[direction.get3DDataValue()]) {
                quads.addAll(super.getQuads(state, direction, rand, extraData, renderType));
            }
        }
        quads.addAll(super.getQuads(state, null, rand, extraData, renderType));
        return quads;
    }

    private static class CullData {
        final boolean[] culled = new boolean[6];
    }

    private static class ServerCTBehaviour extends HorizontalCTBehaviour {
        ServerCTBehaviour(CTSpriteShiftEntry shift) {
            super(shift, shift);
        }

        @Override
        public boolean buildContextForOccludedDirections() {
            return true;
        }

        @Override
        public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader,
                                  BlockPos pos, BlockPos otherPos, Direction face) {
            return state.getBlock() == other.getBlock()
                    && ConnectivityHandler.isConnected(reader, pos, otherPos);
        }
    }
}
