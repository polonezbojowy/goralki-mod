package com.goralki.mod;

import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Supercharged Góralki: see SuperGoralki. Shines like an enchanted item. */
public class SuperGoralkiItem extends Item {
    public SuperGoralkiItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            SuperGoralki.consume(player);
        }
        return result;
    }

    /** Lights the frame of a Dream Portal. A frame that is not complete never makes the player eat it by accident. */
    @Override
    public InteractionResult useOn(UseOnContext ctx) {
        Level level = ctx.getLevel();
        if (!level.getBlockState(ctx.getClickedPos()).is(DreamBlocks.CHOCOLATE_BRICKS.get())) return super.useOn(ctx);
        if (!(ctx.getPlayer() instanceof ServerPlayer player)) return InteractionResult.sidedSuccess(level.isClientSide);
        if (!DreamPortalBlock.light(level, ctx.getClickedPos().relative(ctx.getClickedFace()))) {
            player.displayClientMessage(Component.literal("The frame is not complete (Chocolate Bricks, inside at least 2x3)."), true);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) ctx.getItemInHand().shrink(1);
        Addiction.award(player, "dream_portal");
        return InteractionResult.CONSUME;
    }
}
