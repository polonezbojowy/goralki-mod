package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Explosive Góralki: eaten = a small explosion and 4 hearts of damage to the eater.
 * Fired from a slingshot = explodes on contact (see ThrownGoralki).
 */
public class ExplosiveGoralkiItem extends GoralkiItem {
    public ExplosiveGoralkiItem(Properties properties) {
        super(properties);
    }

    /** Explosion power from the config (default 1.0 = about 2 blocks around; TNT is 4.0). */
    public static float explosionPower() {
        return GoralkiConfig.EXPLOSION_POWER.get().floatValue();
    }

    public static Level.ExplosionInteraction explosionInteraction() {
        return GoralkiConfig.EXPLOSION_BREAKS_BLOCKS.get()
                ? Level.ExplosionInteraction.TNT
                : Level.ExplosionInteraction.NONE;
    }

    @Override
    protected void applyEffects(Level level, ServerPlayer player) {
        // no taste bonus and no addiction, only the explosion
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        ItemStack result = super.finishUsingItem(stack, level, entity);

        if (!level.isClientSide && entity instanceof ServerPlayer player) {
            player.sendSystemMessage(Component.literal("That Flavor Was... Really Explosive.")
                    .withStyle(ChatFormatting.GOLD));
            Addiction.award(player, "explosive_flavor");

            // The explosion must not also hit the eater: only the fixed 4 hearts below should.
            boolean wasInvulnerable = player.isInvulnerable();
            player.setInvulnerable(true);
            level.explode(null, player.getX(), player.getY(0.5D), player.getZ(),
                    explosionPower(), explosionInteraction());
            player.setInvulnerable(wasInvulnerable);

            player.hurt(player.damageSources().explosion(null, null), 8.0F); // 4 hearts
            if (!player.isAlive()) Addiction.award(player, "last_meal");
        }
        return result;
    }
}
