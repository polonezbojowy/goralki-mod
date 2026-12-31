package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;

/**
 * Supercharged Góralki: 6 minutes of near-immortality (Saturation II, Resistance V, Strength II, Speed II, Jump Boost II).
 * Eating more extends it. When time runs out the player dies, unless cured with an Ultra Detox.
 * State is stored as the game time at which the effect ends.
 */
public final class SuperGoralki {
    private SuperGoralki() {}

    public static final int DURATION = 6 * 60 * 20; // 6 minutes per Góralki

    private static final String END = "goralki_super_end";
    private static final String LAST_SEC = "goralki_super_last_sec";
    private static final String WARNED = "goralki_super_warned";

    /** Called when a Supercharged Góralki is eaten (server side). */
    public static void consume(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();

        if (d.getLong(END) > now) Addiction.award(p, "double_dose");
        else Potions.rememberAll(p);
        long end = Math.max(now, d.getLong(END)) + DURATION; // eating more extends the time
        d.putLong(END, end);
        d.remove(LAST_SEC);
        d.remove(WARNED);
        p.removeEffect(MobEffects.DARKNESS);

        applyEffects(p, end - now);
        p.sendSystemMessage(Component.literal("Sugar and an unknown power fill your blood.")
                .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC));
        Addiction.award(p, "supercharged");
    }

    private static void applyEffects(ServerPlayer p, long ticks) {
        int t = (int) Math.min(ticks, Integer.MAX_VALUE);
        int resistance = 4;
        MobEffectInstance old = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (old != null && old.getAmplifier() != resistance) p.removeEffect(MobEffects.DAMAGE_RESISTANCE); // see Potions
        p.addEffect(new MobEffectInstance(MobEffects.SATURATION, t, 1, false, false, true));        // Saturation II
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, t, resistance, false, false, true)); // Resistance V
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, t, 1, false, false, true));    // Speed II
        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, t, 1, false, false, true));      // Strength II
        p.addEffect(new MobEffectInstance(MobEffects.JUMP, t, 1, false, false, true));              // Jump Boost II
        p.addEffect(new MobEffectInstance(GoralkiMod.SUPERCHARGED.get(), t, 0, false, false, true));
    }

    public static boolean isActive(ServerPlayer p) {
        return p.getPersistentData().getLong(END) > p.level().getGameTime();
    }

    /** Called every 10 ticks for every player (server side). */
    public static void tick(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();
        long end = d.getLong(END);
        if (end == 0) return;

        // time is up: the dream ends
        if (now >= end) {
            clear(d);
            Addiction.award(p, "dream_over");
            // same as /kill (ignores totems and invulnerability) but with its own death message
            DamageSource generic = p.damageSources().genericKill();
            DamageSource sanity = new DamageSource(generic.typeHolder()) {
                @Override
                public Component getLocalizedDeathMessage(LivingEntity victim) {
                    return Component.empty().append(victim.getDisplayName())
                            .append(Component.literal(" Lost His Sanity To Góralik"));
                }
            };
            p.hurt(sanity, Float.MAX_VALUE);
            return;
        }
        long remaining = end - now;

        // restore the effects if something removed them (e.g. a milk bucket) or if their clock is wrong
        MobEffectInstance clock = p.getEffect(GoralkiMod.SUPERCHARGED.get());
        MobEffectInstance resistance = p.getEffect(MobEffects.DAMAGE_RESISTANCE);
        if (clock == null || Math.abs(clock.getDuration() - remaining) > 60 || !p.hasEffect(MobEffects.DAMAGE_BOOST)
                || resistance == null || resistance.getAmplifier() < 4) {
            p.removeEffect(GoralkiMod.SUPERCHARGED.get()); // or a longer time would stay
            applyEffects(p, remaining);
        }

        // 30 seconds left
        if (remaining <= 600 && !d.getBoolean(WARNED)) {
            d.putBoolean(WARNED, true);
            p.sendSystemMessage(Component.literal("Your strength is fading.").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        }

        // last 10 seconds: darkness and a message every second
        if (remaining <= 200) {
            if (!p.hasEffect(MobEffects.DARKNESS)) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, (int) remaining + 40, 0, false, false, true));
            }
            int sec = (int) Math.ceil(remaining / 20.0);
            if (sec != d.getInt(LAST_SEC)) {
                d.putInt(LAST_SEC, sec);
                p.sendSystemMessage(Component.literal("I DONT WANNA END THIS DREAM.")
                        .withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }
    }

    /** Ultra Detox: cancels the effect without dying. */
    public static void cure(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();
        long remaining = d.getLong(END) - now;
        boolean active = remaining > 0;
        clear(d);
        if (!active) return;

        p.removeEffect(GoralkiMod.SUPERCHARGED.get());
        Potions.restore(p);
        p.removeEffect(MobEffects.DARKNESS);
        p.sendSystemMessage(Component.literal("The dream fades. You feel like yourself again.")
                .withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC));
        Addiction.award(p, "wake_up");
        if (remaining <= 200) Addiction.award(p, "last_second");
    }

    /** Copies the state to the new player object the game makes when returning from the End. */
    public static void copyAll(CompoundTag from, CompoundTag to) {
        for (String key : new String[]{END, LAST_SEC, WARNED, Potions.KEY}) {
            if (from.contains(key)) to.put(key, from.get(key).copy());
        }
    }

    /** The dream is paused while the player is offline. */
    public static void shiftTimes(CompoundTag d, long offline) {
        if (d.contains(END)) d.putLong(END, d.getLong(END) + offline);
        Potions.shiftTimes(d, offline);
    }

    public static void clear(CompoundTag d) {
        d.remove(END);
        d.remove(LAST_SEC);
        d.remove(WARNED);
    }
}
