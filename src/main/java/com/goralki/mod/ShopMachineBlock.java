package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

/**
 * Player-run shop: the owner stocks it, sets the price and collects the emeralds (right-click opens the menu).
 * Customers: right-click = see the next item and its price, right-click with emeralds = buy.
 * Only the owner can break it.
 */
public class ShopMachineBlock extends VendingMachineBlock implements EntityBlock {
    public ShopMachineBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.LOWER ? new ShopMachineBlockEntity(pos, state) : null;
    }

    static ShopMachineBlockEntity shopAt(BlockGetter level, BlockPos pos, BlockState state) {
        BlockPos lower = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        return level.getBlockEntity(lower) instanceof ShopMachineBlockEntity shop ? shop : null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide && placer instanceof Player player) {
            ShopMachineBlockEntity shop = shopAt(level, pos, state);
            if (shop != null) shop.setOwner(player);
        }
    }

    @Override
    public float getDestroyProgress(BlockState state, Player player, BlockGetter level, BlockPos pos) {
        ShopMachineBlockEntity shop = shopAt(level, pos, state);
        if (shop != null && !shop.canManage(player)) return 0.0F; // customers cannot break it
        return super.getDestroyProgress(state, player, level, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof ShopMachineBlockEntity shop) {
            shop.dropContents();
        }
        super.onRemove(state, level, pos, newState, moving);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        ShopMachineBlockEntity shop = shopAt(level, pos, state);
        if (shop == null) return InteractionResult.PASS;
        if (level.isClientSide) return InteractionResult.SUCCESS;

        // the owner manages the shop; an operator in creative mode does it with an empty hand
        ItemStack held = player.getItemInHand(hand);
        if (shop.isOwner(player) || (shop.canManage(player) && held.isEmpty())) {
            player.openMenu(shop);
            return InteractionResult.CONSUME;
        }
        if (held.is(Items.EMERALD)) {
            if (shop.buy(player, held)) {
                level.playSound(null, pos, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (player instanceof ServerPlayer sp) Addiction.award(sp, "vending");
            }
        } else {
            shop.nextOffer();
            shop.showOffer(player);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.goralki.shop_machine.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.shop_machine.2").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
