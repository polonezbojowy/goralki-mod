package com.goralki.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GoralkiItem extends Item {
    private static final String TAG = "goralki_last_eaten";
    private static final long COOLDOWN_TICKS = 10L * 60L * 20L; // 10 minutes

    /** Keeps the bonus cooldown when the game replaces the player object (returning from the End). */
    public static void copyCooldown(CompoundTag from, CompoundTag to) {
        if (from.contains(TAG)) to.putLong(TAG, from.getLong(TAG));
    }

    public GoralkiItem(Properties properties) {
        super(properties);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            applyEffects(level, player);

            // Eating leaves a wrapper behind (used to craft wrapper armor)
            ItemStack wrapper = new ItemStack(GoralkiMod.WRAPPER.get());
            if (!player.getInventory().add(wrapper)) player.drop(wrapper, false);
        }
        return super.finishUsingItem(stack, level, entity);
    }

    /** Every flavor has its own bonus on top of that. */
    private void flavorBonus(ServerPlayer player) {
        if (this == GoralkiMod.CHOCOLATE.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 60 * 20, 0));
        } else if (this == GoralkiMod.NUT.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 60 * 20, 0));
        } else if (this == GoralkiMod.COCONUT.get()) {
            player.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 180 * 20, 0));
        } else if (this == GoralkiMod.MILK.get()) {
            // milk takes away one bad effect, but it does not cure the addiction
            player.getActiveEffects().stream().map(MobEffectInstance::getEffect)
                    .filter(e -> e.getCategory() == MobEffectCategory.HARMFUL && e != GoralkiMod.ADDICTION.get())
                    .findFirst().ifPresent(player::removeEffect);
        }
    }

    /** The taste bonus and the addiction. Explosive Góralki have neither. */
    protected void applyEffects(Level level, ServerPlayer player) {
        long now = level.getGameTime();
        CompoundTag data = player.getPersistentData();

        // Bonus: if no Goralki was eaten in the last 10 minutes
        boolean bonus = !data.contains(TAG) || now - data.getLong(TAG) >= COOLDOWN_TICKS;
        data.putLong(TAG, now);

        if (bonus) {
            // Luck I for 1 minute, Regeneration I for 5 seconds
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 60 * 20, 0));
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 5 * 20, 0));

            flavorBonus(player);

            // Sweet pink action bar text, visible only to the player who ate it
            player.displayClientMessage(
                    Component.literal("The Delicious Taste Melts In Your Mouth")
                            .withStyle(style -> style.withColor(0xFF9ED2)),
                    true);
        }

        // Addiction mechanic
        Addiction.onGoralekEaten(player);
    }
}
