package com.createtelecom.block;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.EnumMap;
import java.util.Map;

/**
 * A cable block which connects to adjacent compatible blocks on all six sides.
 * Connection booleans live in the block state, so no block entity is required.
 */
public abstract class CableBlock extends Block implements IWrenchable {
    public static final BooleanProperty NORTH = BooleanProperty.create("north");
    public static final BooleanProperty EAST = BooleanProperty.create("east");
    public static final BooleanProperty SOUTH = BooleanProperty.create("south");
    public static final BooleanProperty WEST = BooleanProperty.create("west");
    public static final BooleanProperty UP = BooleanProperty.create("up");
    public static final BooleanProperty DOWN = BooleanProperty.create("down");

    public static final Map<Direction, BooleanProperty> PROPERTY_BY_DIRECTION = createProperties();

    private final VoxelShape[] shapeByIndex;

    protected CableBlock(Properties properties, float apothem) {
        super(properties);
        this.shapeByIndex = makeShapes(apothem);
    }

    private static Map<Direction, BooleanProperty> createProperties() {
        EnumMap<Direction, BooleanProperty> map = new EnumMap<>(Direction.class);
        map.put(Direction.NORTH, NORTH);
        map.put(Direction.EAST, EAST);
        map.put(Direction.SOUTH, SOUTH);
        map.put(Direction.WEST, WEST);
        map.put(Direction.UP, UP);
        map.put(Direction.DOWN, DOWN);
        return map;
    }

    /** Whether this cable should visually and logically connect to that neighbour. */
    protected abstract boolean canConnectTo(BlockState neighbourState);

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction direction : Direction.values()) {
            boolean connected = canConnectTo(
                    context.getLevel().getBlockState(context.getClickedPos().relative(direction)));
            state = state.setValue(PROPERTY_BY_DIRECTION.get(direction), connected);
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
                                     LevelAccessor level, BlockPos pos, BlockPos neighbourPos) {
        return state.setValue(PROPERTY_BY_DIRECTION.get(direction),
                canConnectTo(neighbourState));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos,
                                  CollisionContext context) {
        return shapeByIndex[getAABBIndex(state)];
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    public static boolean isConnected(BlockState state, Direction direction) {
        return state.getValue(PROPERTY_BY_DIRECTION.get(direction));
    }

    private int getAABBIndex(BlockState state) {
        int index = 0;
        Direction[] directions = Direction.values();
        for (int i = 0; i < directions.length; i++) {
            if (state.getValue(PROPERTY_BY_DIRECTION.get(directions[i]))) {
                index |= 1 << i;
            }
        }
        return index;
    }

    private static VoxelShape[] makeShapes(float apothem) {
        float low = (0.5F - apothem) * 16.0F;
        float high = (0.5F + apothem) * 16.0F;
        VoxelShape core = Shapes.box(low, low, low, high, high, high);
        Direction[] directions = Direction.values();
        VoxelShape[] arms = new VoxelShape[directions.length];

        for (int i = 0; i < directions.length; i++) {
            Direction direction = directions[i];
            arms[i] = Shapes.box(
                    0.5 + Math.min(-apothem, direction.getStepX() * 0.5),
                    0.5 + Math.min(-apothem, direction.getStepY() * 0.5),
                    0.5 + Math.min(-apothem, direction.getStepZ() * 0.5),
                    0.5 + Math.max(apothem, direction.getStepX() * 0.5),
                    0.5 + Math.max(apothem, direction.getStepY() * 0.5),
                    0.5 + Math.max(apothem, direction.getStepZ() * 0.5));
        }

        VoxelShape[] shapes = new VoxelShape[64];
        for (int mask = 0; mask < shapes.length; mask++) {
            VoxelShape shape = core;
            for (int i = 0; i < directions.length; i++) {
                if ((mask & (1 << i)) != 0) {
                    shape = Shapes.or(shape, arms[i]);
                }
            }
            shapes[mask] = shape;
        }
        return shapes;
    }
}
