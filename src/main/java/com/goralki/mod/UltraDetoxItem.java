package com.goralki.mod;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Ultra Detox: cures the Supercharged Góralki dream and also works as a normal Detox. */
public class UltraDetoxItem extends DetoxItem {
    public UltraDetoxItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isFoil(ItemStack stack) {
        return true;
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            SuperGoralki.cure(player);
        }
        return super.finishUsingItem(stack, level, entity); // normal detox, nausea and the empty bottle
    }
}
