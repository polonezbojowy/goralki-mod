package com.goralki.mod;

import net.minecraftforge.common.ForgeConfigSpec;

/** Config file: config/goralki-common.toml */
public class GoralkiConfig {
    public static final ForgeConfigSpec SPEC;

    public static final ForgeConfigSpec.IntValue NEEDED;
    public static final ForgeConfigSpec.IntValue WINDOW_MINUTES;
    public static final ForgeConfigSpec.IntValue ADDICTION_MINUTES;
    public static final ForgeConfigSpec.IntValue GRACE_MINUTES;
    public static final ForgeConfigSpec.IntValue HUNGER_MINUTES;
    public static final ForgeConfigSpec.IntValue DETOX_MINUTES;
    public static final ForgeConfigSpec.IntValue CRASH_HEARTS;
    public static final ForgeConfigSpec.IntValue CRASH_SECONDS;
    public static final ForgeConfigSpec.BooleanValue LEVELS_ENABLED;
    public static final ForgeConfigSpec.BooleanValue SYMPTOMS_ENABLED;
    public static final ForgeConfigSpec.BooleanValue EXPLOSION_BREAKS_BLOCKS;
    public static final ForgeConfigSpec.DoubleValue EXPLOSION_POWER;
    public static final ForgeConfigSpec.IntValue VENDING_PRICE;
    public static final ForgeConfigSpec.BooleanValue LOOT_ENABLED;
    public static final ForgeConfigSpec.IntValue HAZELNUT_PERCENT;
    public static final ForgeConfigSpec.BooleanValue RAIN_SPAWN;
    public static final ForgeConfigSpec.IntValue COCONUT_SPACING;

    public static final ForgeConfigSpec.BooleanValue BANK_ALARM;
    public static final ForgeConfigSpec.IntValue BANK_GUARDS;
    public static final ForgeConfigSpec.IntValue DEALER_MARKUP;
    public static final ForgeConfigSpec.BooleanValue DREAM_ENABLED;
    public static final ForgeConfigSpec.BooleanValue GIVE_GUIDE;
    public static final ForgeConfigSpec.BooleanValue EPIC_ADVANCEMENTS;
    public static final ForgeConfigSpec.IntValue BOSS_HEALTH;
    public static final ForgeConfigSpec.IntValue BOSS_DAMAGE;
    public static final ForgeConfigSpec.IntValue KING_HEALTH;
    public static final ForgeConfigSpec.IntValue KING_DAMAGE;
    public static final ForgeConfigSpec.DoubleValue EXPLOSIVE_BOX_POWER;

    static {
        ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

        b.push("addiction");
        NEEDED = b.comment("How many Goralki you must eat within the time window to get addicted (level 0)")
                .defineInRange("goralkiNeeded", 16, 1, 1000);
        WINDOW_MINUTES = b.comment("Time window for eating them, in minutes")
                .defineInRange("windowMinutes", 30, 1, 1440);
        ADDICTION_MINUTES = b.comment("How long the addiction lasts, in minutes")
                .defineInRange("addictionMinutes", 60, 1, 1440);
        GRACE_MINUTES = b.comment("Minutes after the last Goralki before fake hunger starts")
                .defineInRange("graceMinutes", 5, 1, 1440);
        HUNGER_MINUTES = b.comment("Minutes the fake hunger needs to drain the food bar to zero")
                .defineInRange("hungerMinutes", 5, 1, 1440);
        DETOX_MINUTES = b.comment("Minutes of immunity after drinking a Detox (0 = none)")
                .defineInRange("detoxImmunityMinutes", 20, 0, 1440);
        CRASH_HEARTS = b.comment("Base crash damage in hearts (+1 heart per addiction level)")
                .defineInRange("crashDamageHearts", 4, 0, 100);
        CRASH_SECONDS = b.comment("Base crash effect duration in seconds (+10 s per addiction level)")
                .defineInRange("crashEffectSeconds", 30, 1, 3600);
        LEVELS_ENABLED = b.comment("Repeated addictions get faster to catch and hit harder")
                .define("addictionLevels", true);
        SYMPTOMS_ENABLED = b.comment("Craving messages, heartbeat sounds and nausea during fake hunger")
                .define("symptoms", true);
        EXPLOSION_POWER = b.comment("Explosion power of explosive Goralki (1.0 = about 2 blocks around, TNT is 4.0)")
                .defineInRange("explosivePower", 1.0D, 0.5D, 4.0D);
        EXPLOSION_BREAKS_BLOCKS = b.comment("Explosive Goralki can break blocks")
                .define("explosiveBreaksBlocks", true);
        EXPLOSIVE_BOX_POWER = b.comment("Explosion power of an opened explosive Goralki box (TNT is 4.0)")
                .defineInRange("explosiveBoxPower", 2.5D, 0.5D, 8.0D);
        b.pop();

        b.push("bank");
        BANK_ALARM = b.comment("Opening an unlooted bank chest sets off the alarm")
                .define("bankAlarm", true);
        BANK_GUARDS = b.comment("How many guards the alarm calls")
                .defineInRange("bankGuards", 3, 0, 16);
        DEALER_MARKUP = b.comment("How much more (%) an addicted player pays the dealer, per addiction level")
                .defineInRange("dealerMarkupPercent", 50, 0, 1000);
        b.pop();

        b.push("dream");
        DREAM_ENABLED = b.comment("The Dream Altar can take players to the Dream dimension")
                .define("dreamEnabled", true);
        BOSS_HEALTH = b.comment("Health of the Wafer Baron for one player (+25% for every extra player, at most 1024)")
                .defineInRange("waferBaronHealth", 600, 50, 1024);
        BOSS_DAMAGE = b.comment("Damage (%) of the Wafer Baron's attacks")
                .defineInRange("waferBaronDamagePercent", 120, 10, 500);
        KING_HEALTH = b.comment("Health of the Bitter King for one player (+25% for every extra player, at most 1024)")
                .defineInRange("bitterKingHealth", 450, 50, 1024);
        KING_DAMAGE = b.comment("Damage (%) of the Bitter King's attacks (not of the spikes)")
                .defineInRange("bitterKingDamagePercent", 100, 10, 500);
        b.pop();

        b.push("world");
        GIVE_GUIDE = b.comment("Also put the Goralki Guide into the inventory of new players (everybody can get it with /goralkimod helpbook)")
                .define("giveGuideOnFirstJoin", false);
        EPIC_ADVANCEMENTS = b.comment("Harmless thunder for the legendary advancements")
                .define("epicAdvancements", true);
        VENDING_PRICE = b.comment("Emeralds per Goralki in the vending machine")
                .defineInRange("vendingMachineEmeralds", 1, 1, 64);
        LOOT_ENABLED = b.comment("Add Goralki to village houses, dungeons, mineshafts and treasure chests")
                .define("lootInChests", true);
        HAZELNUT_PERCENT = b.comment("Chance (%) that leaves drop a hazelnut when broken or decaying (not with shears/silk touch)")
                .defineInRange("hazelnutDropPercent", 30, 0, 100);
        RAIN_SPAWN = b.comment("New coconuts appear on beaches during rain and thunderstorms")
                .define("coconutsSpawnInRain", true);
        COCONUT_SPACING = b.comment("No new coconut appears within this many blocks of another coconut")
                .defineInRange("coconutSpacing", 30, 1, 64);
        b.pop();

        SPEC = b.build();
    }
}
