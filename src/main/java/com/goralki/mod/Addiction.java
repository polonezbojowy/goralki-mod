package com.goralki.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodData;

import java.util.ArrayList;
import java.util.List;

/** All addiction logic. State is stored in the player's persistent data. */
public final class Addiction {
    private Addiction() {}

    private static final int MAX_LEVEL = 4;

    // NBT keys
    private static final String LOG = "goralki_log";            // eat times (rolling window)
    private static final String ADD_END = "goralki_add_end";    // when the addiction ends
    private static final String REF = "goralki_ref";            // last Goralki eaten / addiction start
    private static final String START_FOOD = "goralki_start_food";
    private static final String DETOX_END = "goralki_detox_end";
    private static final String NEXT_SYMPTOM = "goralki_next_symptom";
    private static final String COUNT = "goralki_count";        // how many times the player got addicted
    private static final String TOTAL = "goralki_total";        // total Goralki eaten (survives death)

    private static final String[] CRAVINGS = {
            "You can't stop thinking about Góralki...",
            "Your hands are shaking.",
            "Just one more Góralki...",
            "Your stomach growls loudly.",
            "You need a Góralki. Now.",
            "Everything smells like wafers."
    };

    // ---------- Durations (from config, in ticks) ----------
    private static long mins(int minutes) { return minutes * 60L * 20L; }
    private static long windowTicks() { return mins(GoralkiConfig.WINDOW_MINUTES.get()); }
    private static long addictionTicks() { return mins(GoralkiConfig.ADDICTION_MINUTES.get()); }
    private static long graceTicks() { return mins(GoralkiConfig.GRACE_MINUTES.get()); }
    private static long hungerTicks() { return mins(GoralkiConfig.HUNGER_MINUTES.get()); }
    private static long detoxTicks() { return mins(GoralkiConfig.DETOX_MINUTES.get()); }

    // ---------- Levels ----------
    /** Goralki needed to get addicted: gets lower with every previous addiction. */
    public static int needed(CompoundTag d) {
        int base = GoralkiConfig.NEEDED.get();
        if (!GoralkiConfig.LEVELS_ENABLED.get()) return base;
        int count = Math.min(d.getInt(COUNT), MAX_LEVEL);
        return Math.max(Math.min(base, 4), base - 3 * count);
    }

    /** 0 for the first addiction, up to 4 for repeated ones. */
    private static int severity(CompoundTag d) {
        if (!GoralkiConfig.LEVELS_ENABLED.get()) return 0;
        return Math.max(0, Math.min(d.getInt(COUNT) - 1, MAX_LEVEL));
    }

    /** 0 = not addicted, 1-5 = current addiction level. */
    public static int level(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        return d.getLong(ADD_END) > p.level().getGameTime() ? severity(d) + 1 : 0;
    }

    private static void clearAll(CompoundTag d) {
        d.remove(LOG);
        d.remove(ADD_END);
        d.remove(REF);
        d.remove(START_FOOD);
        d.remove(DETOX_END);
        d.remove(NEXT_SYMPTOM);
        d.remove(COUNT);
    }

    public static void clearOnDeath(CompoundTag d) {
        clearAll(d);
    }

    private static final String[] TIME_KEYS = {ADD_END, REF, DETOX_END, NEXT_SYMPTOM};
    private static final String[] ALL_KEYS = {LOG, ADD_END, REF, START_FOOD, DETOX_END, NEXT_SYMPTOM, COUNT, TOTAL};

    /** Copies the whole state to the new player object the game makes when returning from the End. */
    public static void copyAll(CompoundTag from, CompoundTag to) {
        for (String key : ALL_KEYS) {
            if (from.contains(key)) to.put(key, from.get(key).copy());
        }
    }

    /** Moves every stored time forward by the time spent offline, so nothing runs while the player is away. */
    public static void shiftTimes(CompoundTag d, long offline) {
        for (String key : TIME_KEYS) {
            if (d.contains(key)) d.putLong(key, d.getLong(key) + offline);
        }
        if (d.contains(LOG)) {
            long[] log = d.getLongArray(LOG).clone();
            for (int i = 0; i < log.length; i++) log[i] += offline;
            d.putLongArray(LOG, log);
        }
    }

    /** Keeps the lifetime counter after death. */
    public static void carryOver(CompoundTag from, CompoundTag to) {
        to.putInt(TOTAL, from.getInt(TOTAL));
    }

    public static void award(ServerPlayer p, String id) {
        var adv = p.server.getAdvancements().getAdvancement(new ResourceLocation(GoralkiMod.MODID, id));
        if (adv != null) p.getAdvancements().award(adv, "trigger");
    }

    // ---------- Eating ----------

    /** Called after any Goralki is eaten (server side). */
    public static void onGoralekEaten(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();

        int total = d.getInt(TOTAL) + 1;
        d.putInt(TOTAL, total);
        if (total >= 100) award(p, "hundred");
        if (total >= 500) award(p, "five_hundred");
        if (total >= 1000) award(p, "thousand");

        // Already addicted: eating resets the fake hunger and the grace timer
        if (d.getLong(ADD_END) > now) {
            removeHunger(p, hungerLeft(d, now));
            d.putLong(REF, now);
            d.putInt(START_FOOD, -1);
            d.remove(NEXT_SYMPTOM);
            return;
        }
        // Immune after detox
        if (d.getLong(DETOX_END) > now) return;

        List<Long> log = new ArrayList<>();
        long window = windowTicks();
        for (long t : d.getLongArray(LOG)) {
            if (now - t < window) log.add(t);
        }
        log.add(now);

        if (log.size() >= needed(d)) {
            startAddiction(p, now);
        } else {
            d.putLongArray(LOG, log.stream().mapToLong(Long::longValue).toArray());
        }
    }

    private static void startAddiction(ServerPlayer p, long now) {
        CompoundTag d = p.getPersistentData();
        d.remove(LOG);
        d.putInt(COUNT, Math.min(d.getInt(COUNT) + 1, MAX_LEVEL + 1));
        int times = d.getInt(COUNT);
        if (times >= 3) award(p, "chronic");
        if (times >= MAX_LEVEL + 1) award(p, "hopeless");
        d.putLong(ADD_END, now + addictionTicks());
        d.putLong(REF, now);
        d.putInt(START_FOOD, -1);
        d.remove(NEXT_SYMPTOM);
        p.addEffect(new MobEffectInstance(GoralkiMod.ADDICTION.get(), (int) addictionTicks(), severity(d), false, true, true));
        // sendSystemMessage = only this player sees it
        p.sendSystemMessage(Component.literal(p.getGameProfile().getName() + ": I need more Góralki"));
        award(p, "hooked");
    }

    /** Detox: ends the addiction, lowers the addiction level and grants temporary immunity. */
    public static void detox(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();
        endAddiction(p);
        d.remove(LOG);
        d.putInt(COUNT, Math.max(0, d.getInt(COUNT) - 1));
        long immunity = detoxTicks();
        if (immunity > 0) {
            d.putLong(DETOX_END, now + immunity);
            p.removeEffect(GoralkiMod.DETOXED.get());
            MobEffectInstance detoxed = new MobEffectInstance(GoralkiMod.DETOXED.get(), (int) immunity, 0, false, true, true);
            if (!p.addEffect(detoxed)) p.forceAddEffect(detoxed, null);
            p.displayClientMessage(Component.literal("You feel clean. Immune to Góralki addiction for "
                    + (immunity / 1200) + " minutes."), true);
        }
        award(p, "clean");
    }

    /** Anti-Detox: the immunity is over, Góralki are dangerous again. Returns false if there was no immunity. */
    public static boolean antiDetox(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        boolean immune = d.getLong(DETOX_END) > p.level().getGameTime();
        d.remove(DETOX_END);
        p.removeEffect(GoralkiMod.DETOXED.get());
        p.displayClientMessage(Component.literal(immune ? "The craving is back. You are no longer immune."
                : "Nothing happens. You were not immune anyway."), true);
        if (immune) award(p, "relapse");
        return immune;
    }

    private static void endAddiction(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        long hungerLeft = hungerLeft(d, p.level().getGameTime());
        d.remove(ADD_END);
        d.remove(REF);
        d.remove(START_FOOD);
        d.remove(NEXT_SYMPTOM);
        p.removeEffect(GoralkiMod.ADDICTION.get());
        removeHunger(p, hungerLeft);
    }

    /** Takes away the hunger of the addiction, not the one from bad food (which has another duration). */
    private static void removeHunger(ServerPlayer p, long left) {
        MobEffectInstance hunger = p.getEffect(MobEffects.HUNGER);
        if (left > 0 && hunger != null && Math.abs(hunger.getDuration() - left) <= 60) p.removeEffect(MobEffects.HUNGER);
    }

    /** Ticks left of the hunger effect that belongs to the fake hunger, or 0 if there is none now. */
    private static long hungerLeft(CompoundTag d, long now) {
        if (d.getLong(ADD_END) == 0) return 0;
        long t = now - d.getLong(REF);
        return t < graceTicks() ? 0 : Math.max(0, graceTicks() + hungerTicks() - t) + 40;
    }

    private static void crash(ServerPlayer p) {
        CompoundTag d = p.getPersistentData();
        int sev = severity(d);
        int ticks = (GoralkiConfig.CRASH_SECONDS.get() + 10 * sev) * 20;
        float damage = (GoralkiConfig.CRASH_HEARTS.get() + sev) * 2.0F;

        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, ticks, 0));
        p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, ticks, 0));
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1)); // Slowness II
        endAddiction(p);
        p.hurt(p.damageSources().starve(), damage);
        if (p.isAlive()) award(p, "survive_crash");
    }

    // ---------- Ticking ----------

    /** Called every 10 ticks for every player (server side). */
    public static void tick(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();

        // --- "Detoxed" effect (immunity) ---
        long detoxEnd = d.getLong(DETOX_END);
        if (detoxEnd != 0) {
            if (now >= detoxEnd) {
                d.remove(DETOX_END);
            } else if (!p.hasEffect(GoralkiMod.DETOXED.get())) {
                // e.g. removed by milk - restore it
                p.addEffect(new MobEffectInstance(GoralkiMod.DETOXED.get(), (int) (detoxEnd - now), 0, false, true, true));
            }
        }

        // --- Addiction ---
        long end = d.getLong(ADD_END);
        if (end == 0) return;

        if (now >= end) { // addiction time is over
            endAddiction(p);
            return;
        }
        if (!p.hasEffect(GoralkiMod.ADDICTION.get())) {
            p.addEffect(new MobEffectInstance(GoralkiMod.ADDICTION.get(), (int) (end - now), severity(d), false, true, true));
        }

        long grace = graceTicks();
        long hunger = hungerTicks();
        long t = now - d.getLong(REF);
        if (t < grace) return; // not hungry yet

        // --- Fake hunger ---
        long remaining = grace + hunger - t;
        if (remaining <= 0) { // the bar must be empty by now
            crash(p);
            return;
        }

        FoodData food = p.getFoodData();
        int startFood = d.contains(START_FOOD) ? d.getInt(START_FOOD) : -1;
        if (startFood < 0) {
            startFood = food.getFoodLevel();
            d.putInt(START_FOOD, startFood);
        }

        // the maximum food level falls linearly to 0 in exactly the hunger time
        int cap = (int) Math.ceil(startFood * (double) remaining / hunger);
        if (food.getFoodLevel() > cap) food.setFoodLevel(cap);
        if (food.getSaturationLevel() > cap) food.setSaturation(cap);

        if (!p.hasEffect(MobEffects.HUNGER)) {
            p.addEffect(new MobEffectInstance(MobEffects.HUNGER, (int) remaining + 40, 0, false, false, true));
        }

        symptoms(p, d, now, (double) (t - grace) / hunger);

        if (food.getFoodLevel() <= 0) { // bar emptied (for any reason)
            crash(p);
        }
    }

    /** Craving messages, heartbeat and nausea; they get more frequent as the crash gets closer. */
    private static void symptoms(ServerPlayer p, CompoundTag d, long now, double progress) {
        if (!GoralkiConfig.SYMPTOMS_ENABLED.get()) return;
        if (now < d.getLong(NEXT_SYMPTOM)) return;
        double prog = Math.max(0.0, Math.min(1.0, progress));

        d.putLong(NEXT_SYMPTOM, now + (long) (1200 - 1000 * prog)); // 60 s -> 10 s
        p.displayClientMessage(Component.literal(CRAVINGS[p.getRandom().nextInt(CRAVINGS.length)]), true);
        p.playNotifySound(SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, (float) (0.5 + 0.5 * prog), 1.0F);
        if (prog > 0.75) {
            p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 100, 0, false, false, false));
        }
    }

    // ---------- Helpers (/goralkimod commands) ----------

    /** Gives addiction immediately (ignores the post-detox immunity). */
    public static void forceAddiction(ServerPlayer p) {
        p.getPersistentData().remove(DETOX_END);
        p.removeEffect(GoralkiMod.DETOXED.get());
        startAddiction(p, p.level().getGameTime());
    }

    /** Skips to the fake hunger phase (gives addiction first if needed). */
    public static void forceHunger(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();
        if (d.getLong(ADD_END) <= now) forceAddiction(p);
        d.putLong(REF, now - graceTicks());
        d.putInt(START_FOOD, -1);
    }

    /** Resets everything: addiction, level, immunity and the eaten counter. */
    public static void forceClear(ServerPlayer p) {
        endAddiction(p);
        CompoundTag d = p.getPersistentData();
        d.remove(DETOX_END);
        d.remove(LOG);
        d.remove(COUNT);
        p.removeEffect(GoralkiMod.DETOXED.get());
    }

    private static String fmt(long ticks) {
        long s = ticks / 20;
        return String.format("%d:%02d", s / 60, s % 60);
    }

    public static List<String> status(ServerPlayer p) {
        long now = p.level().getGameTime();
        CompoundTag d = p.getPersistentData();
        List<String> out = new ArrayList<>();
        long end = d.getLong(ADD_END);
        if (end > now) {
            out.add("Addicted: YES (level " + (severity(d) + 1) + "), " + fmt(end - now) + " left");
            long t = now - d.getLong(REF);
            if (t < graceTicks()) out.add("Fake hunger starts in " + fmt(graceTicks() - t));
            else out.add("Fake hunger active, crash in " + fmt(graceTicks() + hungerTicks() - t));
        } else {
            int c = 0;
            long window = windowTicks();
            for (long t : d.getLongArray(LOG)) if (now - t < window) c++;
            out.add("Addicted: NO (eaten in the window: " + c + "/" + needed(d) + ")");
        }
        long de = d.getLong(DETOX_END);
        if (de > now) out.add("Detoxed, immune for another " + fmt(de - now));
        out.add("Times addicted: " + d.getInt(COUNT) + ", total Góralki eaten: " + d.getInt(TOTAL));
        return out;
    }
}
