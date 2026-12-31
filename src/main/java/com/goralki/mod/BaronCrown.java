package com.goralki.mod;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/** The servants of the Baron (Jelly Blobs, Sugar Bombers and Candy Guards) obey whoever wears his crown, until they get hurt. */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public final class BaronCrown {
    private BaronCrown() {}

    static boolean keepsAway(LivingEntity servant, LivingEntity target) {
        return (servant instanceof JellyBlob || servant instanceof SugarBomber || servant instanceof CandyGuard)
                && target instanceof Player
                && target.getItemBySlot(EquipmentSlot.HEAD).is(DreamItems.BARON_CROWN.get())
                && servant.getLastHurtByMob() != target;
    }

    @SubscribeEvent
    public static void onTarget(LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && e.getEntity() instanceof Mob && keepsAway(e.getEntity(), e.getNewTarget())) {
            e.setCanceled(true);
        }
    }
}
