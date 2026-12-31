package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BonemealableBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;

/** The grass of the Dream. Grows on chocolate dirt. */
public class SugarGrassBlock extends Block implements BonemealableBlock {
    public SugarGrassBlock(Properties properties) {
        super(properties);
    }

    private static boolean canLive(LevelReader level, BlockPos pos) {
        BlockState above = level.getBlockState(pos.above());
        return above.getFluidState().getAmount() < 8 && !above.isSolidRender(level, pos.above());
    }

    @Override
    public void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!canLive(level, pos)) {
            level.setBlockAndUpdate(pos, DreamBlocks.CHOCOLATE_DIRT.get().defaultBlockState());
            return;
        }
        if (level.getMaxLocalRawBrightness(pos.above()) < 9 || !level.isAreaLoaded(pos, 3)) return;
        for (int i = 0; i < 4; i++) {
            BlockPos to = pos.offset(random.nextInt(3) - 1, random.nextInt(5) - 3, random.nextInt(3) - 1);
            if (level.getBlockState(to).is(DreamBlocks.CHOCOLATE_DIRT.get()) && canLive(level, to)) {
                level.setBlockAndUpdate(to, defaultBlockState());
            }
        }
    }

    @Override
    public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
        if (action == ToolActions.HOE_TILL && context.getLevel().getBlockState(context.getClickedPos().above()).isAir()) {
            return Blocks.FARMLAND.defaultBlockState();
        }
        return super.getToolModifiedState(state, context, action, simulate);
    }

    @Override
    public boolean isValidBonemealTarget(LevelReader level, BlockPos pos, BlockState state, boolean client) {
        return level.getBlockState(pos.above()).isAir();
    }

    @Override
    public boolean isBonemealSuccess(Level level, RandomSource random, BlockPos pos, BlockState state) {
        return true;
    }

    @Override
    public void performBonemeal(ServerLevel level, RandomSource random, BlockPos pos, BlockState state) {
        for (int i = 0; i < 48; i++) {
            BlockPos at = pos.above().offset(random.nextInt(7) - 3, random.nextInt(3) - 1, random.nextInt(7) - 3);
            Block plant = random.nextInt(8) == 0 ? DreamBlocks.SUGAR_FLOWER.get() : CandyBlocks.SUGAR_GRASS.get();
            if (level.isEmptyBlock(at) && level.getBlockState(at.below()).is(this)) {
                level.setBlockAndUpdate(at, plant.defaultBlockState());
            }
        }
    }
}
