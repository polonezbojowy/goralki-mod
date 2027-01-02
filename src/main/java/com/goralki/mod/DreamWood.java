package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.function.Supplier;

/** The wood and leaves of the Dream burn exactly like oak: (chance to burn away, chance to catch fire). */
final class DreamWood {
    private DreamWood() {}

    static class Log extends RotatedPillarBlock {
        Log(Properties p) { super(p.ignitedByLava()); }
        @Override public int getFlammability(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 5; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 5; }
    }

    static class Planks extends Block {
        Planks(Properties p) { super(p.ignitedByLava()); }
        @Override public int getFlammability(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 20; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 5; }
    }

    static class Stairs extends StairBlock {
        Stairs(Supplier<BlockState> base, Properties p) { super(base, p); }
        @Override public int getFlammability(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 20; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 5; }
    }

    static class Slab extends SlabBlock {
        Slab(Properties p) { super(p); }
        @Override public int getFlammability(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 20; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 5; }
    }

    static class Fence extends net.minecraft.world.level.block.FenceBlock {
        Fence(Properties p) { super(p.ignitedByLava()); }
        @Override public int getFlammability(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 20; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 5; }
    }

    static class Leaves extends LeavesBlock {
        Leaves(Properties p) { super(p.ignitedByLava()); }
        @Override public int getFlammability(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 60; }
        @Override public int getFireSpreadSpeed(BlockState s, BlockGetter g, BlockPos pos, Direction d) { return 30; }
    }
}
