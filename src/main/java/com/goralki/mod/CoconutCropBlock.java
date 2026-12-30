package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Coconut crop: 12 growth stages (wheat has 8), so it takes 1.5 times longer to grow. Yields 1 coconut. */
public class CoconutCropBlock extends CropBlock {
    public static final int MAX_AGE = 11;
    public static final IntegerProperty AGE = IntegerProperty.create("age", 0, MAX_AGE);
    private static final VoxelShape[] SHAPES = new VoxelShape[MAX_AGE + 1];

    static {
        for (int i = 0; i <= MAX_AGE; i++) {
            SHAPES[i] = Block.box(0.0, 0.0, 0.0, 16.0, 2.0 + 14.0 * i / MAX_AGE, 16.0);
        }
    }

    public CoconutCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected IntegerProperty getAgeProperty() {
        return AGE;
    }

    @Override
    public int getMaxAge() {
        return MAX_AGE;
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return GoralkiMod.COCONUT_SEEDS.get();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AGE);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPES[getAge(state)];
    }
}
