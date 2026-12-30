package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Dream Altar. In the overworld: right-click holding a Supercharged Góralki to fall asleep into the Dream.
 * In the Dream: right-click to wake up (no item needed).
 */
public class DreamAltarBlock extends Block {
    public DreamAltarBlock(Properties properties) {
        super(properties);
    }

    /** A column of sparks, so that the altar can be found from far away. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        for (int i = 0; i < 3; i++) {
            level.addAlwaysVisibleParticle(ParticleTypes.END_ROD, true, pos.getX() + 0.3 + random.nextDouble() * 0.4,
                    pos.getY() + 1.1 + random.nextDouble() * 12, pos.getZ() + 0.3 + random.nextDouble() * 0.4, 0, 0.03, 0);
        }
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp)) return InteractionResult.PASS;

        if (level.dimension().equals(GoralkiMod.DREAM)) {
            DreamTravel.leave(sp);
            return InteractionResult.CONSUME;
        }

        ItemStack held = player.getItemInHand(hand);
        if (!held.is(GoralkiMod.SUPER.get())) {
            sp.displayClientMessage(Component.literal("The altar hums. It wants a Supercharged Góralki."), true);
            return InteractionResult.CONSUME;
        }
        if (DreamTravel.enter(sp) && !player.getAbilities().instabuild) held.shrink(1);
        return InteractionResult.CONSUME;
    }
}
