package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.MagmaBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The lava of the Dream: burns feet, and hardens into Caramel Stone when milk or water touches it from above or the side. */
public class MoltenCaramelBlock extends MagmaBlock {
    public MoltenCaramelBlock(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moved) {
        if (!harden(level, pos)) super.onPlace(state, level, pos, old, moved);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (!harden(level, pos)) super.neighborChanged(state, level, pos, block, from, moved);
    }

    private static boolean harden(Level level, BlockPos pos) {
        if (level.isClientSide) return false;
        for (Direction side : Direction.values()) {
            if (side == Direction.DOWN || !level.getFluidState(pos.relative(side)).is(FluidTags.WATER)) continue;
            level.setBlockAndUpdate(pos, DreamBlocks.CARAMEL_STONE.get().defaultBlockState());
            level.levelEvent(LevelEvent.LAVA_FIZZ, pos, 0); // the hiss and the smoke of lava
            return true;
        }
        return false;
    }
}
