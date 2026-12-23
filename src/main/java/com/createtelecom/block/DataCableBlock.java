package com.createtelecom.block;

import net.minecraft.world.level.block.state.BlockState;

/**
 * Copper/network wire used by the provider backbone:
 * server <-> server and server <-> main transmitter.
 */
public class DataCableBlock extends CableBlock {
    public DataCableBlock(Properties properties) {
        super(properties, 2.0F / 16.0F);
    }

    @Override
    protected boolean canConnectTo(BlockState neighbourState) {
        return neighbourState.getBlock() instanceof DataCableBlock
                || neighbourState.getBlock() instanceof NetworkSwitchBlock
                || neighbourState.getBlock() instanceof ProviderServerBlock
                || neighbourState.getBlock() instanceof SignalTransceiverBlock;
    }
}
