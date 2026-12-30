package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * A hazelnut can be planted on farmland (like wheat, 4 hazelnuts per harvest).
 * It is also edible, but eating a raw hazelnut hurts: 1 heart of damage.
 */
public class HazelnutItem extends ItemNameBlockItem {
    public HazelnutItem(Block cropBlock, Properties properties) {
        super(cropBlock, properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);
        if (!level.isClientSide) {
            entity.hurt(level.damageSources().magic(), 2.0F); // 1 heart
        }
        return result;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.goralki.hazelnut.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.hazelnut.2").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.hazelnut.3").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.hazelnut.4").withStyle(ChatFormatting.DARK_GREEN, ChatFormatting.ITALIC));
    }
}
