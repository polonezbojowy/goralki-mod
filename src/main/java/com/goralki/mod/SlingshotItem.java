package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * Slingshot: load a Góralki in your off hand, hold right-click to pull back, release to fire.
 * Works the same in survival and creative: it always needs (and uses up) a Góralki.
 */
public class SlingshotItem extends Item {
    public SlingshotItem(Properties properties) {
        super(properties);
    }

    /** Ammo is loaded from the off hand: any Góralki (explosive ones too). */
    private static ItemStack findAmmo(Player player) {
        ItemStack off = player.getOffhandItem();
        return off.getItem() instanceof GoralkiItem ? off : ItemStack.EMPTY;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || findAmmo(player).isEmpty()) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.literal("Load a Góralki in your off hand"), true);
            }
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player)) return;
        int charge = getUseDuration(stack) - timeLeft;
        float power = BowItem.getPowerForTime(charge);
        if (power < 0.1F) return;

        ItemStack ammo = findAmmo(player);
        if (ammo.isEmpty()) return;

        ItemStack shot = ammo.copy();
        shot.setCount(1);

        if (!level.isClientSide) {
            ThrownGoralki projectile = new ThrownGoralki(level, player, shot);
            projectile.shootFromRotation(player, player.getXRot(), player.getYRot(), 0.0F, power * 2.2F, 1.0F);
            level.addFreshEntity(projectile);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(player.getUsedItemHand()));
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.SNOWBALL_THROW,
                SoundSource.PLAYERS, 0.5F, 0.8F);
        ammo.shrink(1); // the Góralki is always used up
        player.awardStat(Stats.ITEM_USED.get(this));
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.goralki.slingshot.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.slingshot.2").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.slingshot.3").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
