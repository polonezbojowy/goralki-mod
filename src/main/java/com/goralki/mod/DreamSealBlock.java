package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Closes the entrance of a boss arena during the fight. Opens by itself when the boss is gone. */
public class DreamSealBlock extends Block {
    public static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final int RANGE = 24;
    private static final int CHECK_TICKS = 40;

    public DreamSealBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(OPEN) ? Shapes.empty() : Shapes.block();
    }

    @Override
    public VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return Shapes.empty();
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN)) return;
        boolean fight = !level.getEntitiesOfClass(DreamBoss.class, new AABB(pos).inflate(RANGE * 2), DreamBoss::isAlive).isEmpty();
        if (fight) level.scheduleTick(pos, this, CHECK_TICKS);
        else level.setBlock(pos, state.setValue(OPEN, true), 3);
    }

    /** Closes every seal around the altar. */
    public static void close(Level level, BlockPos center) {
        for (BlockPos pos : BlockPos.betweenClosed(center.offset(-RANGE, -6, -RANGE), center.offset(RANGE, 10, RANGE))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof DreamSealBlock && state.getValue(OPEN)) {
                level.setBlock(pos, state.setValue(OPEN, false), 3);
                level.scheduleTick(pos.immutable(), state.getBlock(), CHECK_TICKS);
            }
        }
    }
}
