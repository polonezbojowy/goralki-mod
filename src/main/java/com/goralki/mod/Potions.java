package com.goralki.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * The Supercharged Góralki gives the same effects as some potions, and the game forgets the weaker one of two. This
 * remembers what the player had from potions, beacons and commands, so that the Ultra Detox can give it back.
 */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public final class Potions {
    private Potions() {}

    static final String KEY = "goralki_super_potions";

    static Set<MobEffect> effects() {
        return Set.of(MobEffects.SATURATION, MobEffects.DAMAGE_RESISTANCE, MobEffects.DAMAGE_BOOST,
                MobEffects.MOVEMENT_SPEED, MobEffects.JUMP);
    }

    /** Called when the supercharge starts. */
    static void rememberAll(ServerPlayer p) {
        p.getPersistentData().remove(KEY);
        for (MobEffect effect : effects()) {
            MobEffectInstance active = p.getEffect(effect);
            if (active != null) remember(p, active);
        }
    }

    private static void remember(ServerPlayer p, MobEffectInstance potion) {
        CompoundTag data = p.getPersistentData();
        ListTag list = data.getList(KEY, Tag.TAG_COMPOUND);
        long end = potion.isInfiniteDuration() ? -1 : p.level().getGameTime() + potion.getDuration();
        // a beacon refreshes its effects all the time: forget what the new one covers anyway
        list.removeIf(t -> t instanceof CompoundTag old && old.getInt("Effect") == MobEffect.getId(potion.getEffect())
                && old.getInt("Strength") <= potion.getAmplifier() && (end == -1 || old.getLong("End") != -1 && old.getLong("End") <= end));
        CompoundTag tag = new CompoundTag();
        tag.putInt("Effect", MobEffect.getId(potion.getEffect()));
        tag.putInt("Strength", potion.getAmplifier());
        tag.putLong("End", end);
        tag.putBoolean("Ambient", potion.isAmbient());
        tag.putBoolean("Icon", potion.showIcon());
        if (list.size() >= 32) list.remove(0);
        list.add(tag);
        data.put(KEY, list);
    }

    /** A potion while supercharged. Our own effects are the ones without particles. */
    @SubscribeEvent
    public static void onAdded(MobEffectEvent.Added e) {
        MobEffectInstance added = e.getEffectInstance();
        if (e.getEntity() instanceof ServerPlayer p && added.isVisible() && effects().contains(added.getEffect())
                && SuperGoralki.isActive(p)) remember(p, added);
    }

    /** Milk also washes the potions away: the Ultra Detox must not bring them back. */
    @SubscribeEvent
    public static void onDrink(net.minecraftforge.event.entity.living.LivingEntityUseItemEvent.Finish e) {
        if (e.getEntity() instanceof ServerPlayer p && e.getItem().is(net.minecraft.world.item.Items.MILK_BUCKET)) {
            p.getPersistentData().remove(KEY);
        }
    }

    /** The supercharge is over: only what is left of the potions stays. */
    static void restore(ServerPlayer p) {
        for (MobEffect effect : effects()) p.removeEffect(effect);
        ListTag list = p.getPersistentData().getList(KEY, Tag.TAG_COMPOUND).copy();
        p.getPersistentData().remove(KEY);
        long now = p.level().getGameTime();
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            MobEffect effect = MobEffect.byId(tag.getInt("Effect"));
            long end = tag.getLong("End");
            if (effect == null || end != -1 && end <= now) continue;
            p.addEffect(new MobEffectInstance(effect, end == -1 ? -1 : (int) (end - now), tag.getInt("Strength"),
                    tag.getBoolean("Ambient"), true, tag.getBoolean("Icon")));
        }
    }

    /** Potions do not run while the player is offline. */
    static void shiftTimes(CompoundTag data, long offline) {
        ListTag list = data.getList(KEY, Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag tag = list.getCompound(i);
            if (tag.getLong("End") != -1) tag.putLong("End", tag.getLong("End") + offline);
        }
    }
}
