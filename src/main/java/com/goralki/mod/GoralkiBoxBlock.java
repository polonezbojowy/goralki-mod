package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.function.Supplier;

/** A small placeable box of 8 Goralki. Right-click a placed box with an empty hand to open it. */
public class GoralkiBoxBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(1, 0, 2, 15, 6, 14);
    private final Supplier<Item> content;

    public GoralkiBoxBlock(Properties properties, Supplier<Item> content) {
        super(properties);
        this.content = content;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().isEmpty() || !player.mayBuild()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && player instanceof ServerPlayer sp) {
            level.removeBlock(pos, false);
            BankAlarm.boxTaken(sp, pos);
            open(server, pos, sp);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Called on the server after the box itself is gone. */
    protected void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        level.playSound(null, pos, SoundEvents.ITEM_FRAME_REMOVE_ITEM, SoundSource.BLOCKS, 1.0F, 0.8F);
        popResource(level, pos, new ItemStack(content.get(), 8));
    }
}
