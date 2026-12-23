package com.createtelecom.block;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Optical fibre: transmitter <-> transmitter, transmitter <-> router.
 * Fibre poles and optical splitters are pass-through routing nodes.
 */
public class FiberCableBlock extends CableBlock {
    public FiberCableBlock(Properties properties) {
        super(properties, 1.5F / 16.0F);
    }

    @Override
    protected boolean canConnectTo(BlockState neighbourState) {
        return neighbourState.getBlock() instanceof FiberCableBlock
                || neighbourState.getBlock() instanceof OpticalSplitterBlock
                || neighbourState.getBlock() instanceof FiberPoleBlock
                || neighbourState.getBlock() instanceof SignalTransceiverBlock
                || neighbourState.getBlock() instanceof RouterBlock;
    }
}
