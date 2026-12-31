package com.goralki.mod;

import net.minecraft.Util;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.RecordItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.registries.RegistryObject;

import java.util.EnumMap;
import java.util.function.Supplier;

/** Items found or made in the Dream: food, Sugarite gear and the Baron's treasures. */
public final class DreamItems {
    private DreamItems() {}

    public static void init() {}

    private static RegistryObject<Item> item(String name, Supplier<Item> supplier) {
        RegistryObject<Item> item = GoralkiMod.ITEMS.register(name, supplier);
        DreamBlocks.TAB_ITEMS.add(item);
        return item;
    }

    private static RegistryObject<Item> food(String name, FoodProperties food) {
        return item(name, () -> new Item(new Item.Properties().food(food)));
    }

    // ---------- Food and ingredients ----------
    public static final RegistryObject<Item> JELLY = food("jelly",
            new FoodProperties.Builder().nutrition(3).saturationMod(0.3F).fast().build());
    public static final RegistryObject<Item> BISCUIT = food("biscuit",
            new FoodProperties.Builder().nutrition(5).saturationMod(0.6F).build());
    public static final RegistryObject<Item> COCOA_BALLS = food("cocoa_balls",
            new FoodProperties.Builder().nutrition(6).saturationMod(0.8F).build());
    public static final RegistryObject<Item> LOLLIPOP = food("lollipop",
            new FoodProperties.Builder().nutrition(2).saturationMod(0.2F).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 200, 0), 1.0F).build());
    public static final RegistryObject<Item> BITTER_CHOCOLATE = food("bitter_chocolate",
            new FoodProperties.Builder().nutrition(4).saturationMod(1.0F).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 300, 0), 1.0F).build());
    public static final RegistryObject<Item> SUGAR_POWDER = item("sugar_powder", () -> new Item(new Item.Properties()));

    // ---------- Sugarite tools and armor (between iron and diamond) ----------
    public static final Tier SUGARITE_TIER = new ForgeTier(2, 900, 7.0F, 2.5F, 22, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(DreamBlocks.SUGARITE.get()));

    public static final RegistryObject<Item> SUGARITE_SWORD = item("sugarite_sword",
            () -> new SwordItem(SUGARITE_TIER, 3, -2.4F, new Item.Properties()));
    public static final RegistryObject<Item> SUGARITE_PICKAXE = item("sugarite_pickaxe",
            () -> new PickaxeItem(SUGARITE_TIER, 1, -2.8F, new Item.Properties()));
    public static final RegistryObject<Item> SUGARITE_AXE = item("sugarite_axe",
            () -> new AxeItem(SUGARITE_TIER, 5.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> SUGARITE_SHOVEL = item("sugarite_shovel",
            () -> new ShovelItem(SUGARITE_TIER, 1.5F, -3.0F, new Item.Properties()));
    public static final RegistryObject<Item> SUGARITE_HOE = item("sugarite_hoe",
            () -> new HoeItem(SUGARITE_TIER, -2, -1.0F, new Item.Properties()));

    private static EnumMap<ArmorItem.Type, Integer> defense(int boots, int leggings, int chestplate, int helmet) {
        return Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
            m.put(ArmorItem.Type.BOOTS, boots);
            m.put(ArmorItem.Type.LEGGINGS, leggings);
            m.put(ArmorItem.Type.CHESTPLATE, chestplate);
            m.put(ArmorItem.Type.HELMET, helmet);
        });
    }

    /** name = texture: textures/models/armor/(name)_layer_1.png / _2.png */
    private record Material(String name, int durability, EnumMap<ArmorItem.Type, Integer> defense, int enchantment,
                            float toughness, SoundEvent sound, Supplier<Item> repair) implements ArmorMaterial {
        private static final EnumMap<ArmorItem.Type, Integer> BASE = DreamItems.defense(13, 15, 16, 11);

        @Override public int getDurabilityForType(ArmorItem.Type type) { return BASE.get(type) * durability; }
        @Override public int getDefenseForType(ArmorItem.Type type) { return defense.get(type); }
        @Override public int getEnchantmentValue() { return enchantment; }
        @Override public SoundEvent getEquipSound() { return sound; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(repair.get()); }
        @Override public String getName() { return GoralkiMod.MODID + ":" + name; }
        @Override public float getToughness() { return toughness; }
        @Override public float getKnockbackResistance() { return 0.0F; }
    }

    private static final ArmorMaterial SUGARITE_ARMOR = new Material("sugarite", 24, defense(2, 6, 7, 3), 22, 1.0F,
            SoundEvents.ARMOR_EQUIP_DIAMOND, DreamBlocks.SUGARITE);
    private static final ArmorMaterial CROWN_ARMOR = new Material("baron_crown", 40, defense(3, 6, 8, 4), 25, 3.0F,
            SoundEvents.ARMOR_EQUIP_GOLD, DreamBlocks.SUGARITE);

    private static RegistryObject<Item> armor(String name, ArmorItem.Type type) {
        return item(name, () -> new ArmorItem(SUGARITE_ARMOR, type, new Item.Properties()));
    }

    public static final RegistryObject<Item> SUGARITE_HELMET = armor("sugarite_helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> SUGARITE_CHESTPLATE = armor("sugarite_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> SUGARITE_LEGGINGS = armor("sugarite_leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> SUGARITE_BOOTS = armor("sugarite_boots", ArmorItem.Type.BOOTS);

    // ---------- The Baron ----------
    public static final RegistryObject<Item> GOLDEN_WRAPPER = item("golden_wrapper",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> SWEET_CORE = item("sweet_core",
            () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> BARON_CROWN = item("baron_crown",
            () -> new ArmorItem(CROWN_ARMOR, ArmorItem.Type.HELMET, new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> BARON_BLADE = item("baron_blade",
            () -> new BaronBlade(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    // ---------- Amber, Frostmint and Nougatite ----------
    public static final RegistryObject<Item> AMBER = item("amber", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> FROSTMINT = item("frostmint", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NOUGATITE = item("nougatite",
            () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.UNCOMMON)));

    public static final RegistryObject<Item> ICE_CREAM = food("ice_cream",
            new FoodProperties.Builder().nutrition(5).saturationMod(0.5F).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600, 0), 1.0F).build());
    public static final RegistryObject<Item> MINT_CANDY = food("mint_candy",
            new FoodProperties.Builder().nutrition(2).saturationMod(0.3F).alwaysEat().fast()
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 600, 0), 1.0F).build());

    private static final Tier AMBER_TIER = new ForgeTier(3, 1400, 6.0F, 3.0F, 16, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(DreamItems.AMBER.get()));
    private static final Tier FROSTMINT_TIER = new ForgeTier(3, 1100, 7.5F, 3.0F, 20, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(DreamItems.FROSTMINT.get()));
    private static final Tier NOUGATITE_TIER = new ForgeTier(4, 2300, 9.5F, 4.5F, 18, BlockTags.NEEDS_DIAMOND_TOOL,
            () -> Ingredient.of(DreamItems.NOUGATITE.get()));

    public static final RegistryObject<Item> AMBER_HAMMER = item("amber_hammer",
            () -> new AmberHammerItem(AMBER_TIER, new Item.Properties()));
    public static final RegistryObject<Item> FROSTMINT_SWORD = item("frostmint_sword",
            () -> new FrostmintSword(new Item.Properties()));

    /** Freezes: slows the target down and lets it shiver like in powder snow. */
    private static class FrostmintSword extends SwordItem {
        FrostmintSword(Properties properties) {
            super(FROSTMINT_TIER, 3, -2.4F, properties);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 2), attacker);
            if (target.canFreeze()) target.setTicksFrozen(Math.min(target.getTicksRequiredToFreeze() + 60, target.getTicksFrozen() + 120));
            if (attacker.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY(0.6D), target.getZ(), 10, 0.4, 0.5, 0.4, 0.02);
            }
            return super.hurtEnemy(stack, target, attacker);
        }
    }

    public static final RegistryObject<Item> NOUGATITE_SWORD = item("nougatite_sword",
            () -> new SwordItem(NOUGATITE_TIER, 3, -2.4F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> NOUGATITE_PICKAXE = item("nougatite_pickaxe",
            () -> new PickaxeItem(NOUGATITE_TIER, 1, -2.8F, new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> NOUGATITE_AXE = item("nougatite_axe",
            () -> new AxeItem(NOUGATITE_TIER, 5.0F, -3.0F, new Item.Properties().fireResistant()));

    private static final ArmorMaterial NOUGATITE_ARMOR = new Material("nougatite", 38, defense(3, 6, 8, 3), 18, 3.0F,
            SoundEvents.ARMOR_EQUIP_NETHERITE, () -> DreamItems.NOUGATITE.get());

    private static RegistryObject<Item> nougatArmor(String name, ArmorItem.Type type) {
        return item(name, () -> new ArmorItem(NOUGATITE_ARMOR, type, new Item.Properties().fireResistant()));
    }

    public static final RegistryObject<Item> NOUGATITE_HELMET = nougatArmor("nougatite_helmet", ArmorItem.Type.HELMET);
    public static final RegistryObject<Item> NOUGATITE_CHESTPLATE = nougatArmor("nougatite_chestplate", ArmorItem.Type.CHESTPLATE);
    public static final RegistryObject<Item> NOUGATITE_LEGGINGS = nougatArmor("nougatite_leggings", ArmorItem.Type.LEGGINGS);
    public static final RegistryObject<Item> NOUGATITE_BOOTS = nougatArmor("nougatite_boots", ArmorItem.Type.BOOTS);

    /** The full Nougatite set: heals below half health and shakes off slowness. Called once a second. */
    static void tickNougatite(net.minecraft.world.entity.player.Player player) {
        for (ItemStack piece : player.getArmorSlots()) {
            if (!(piece.getItem() instanceof ArmorItem armor) || armor.getMaterial() != NOUGATITE_ARMOR) return;
        }
        player.removeEffect(MobEffects.MOVEMENT_SLOWDOWN);
        if (player.getHealth() <= player.getMaxHealth() / 2 && !player.hasEffect(MobEffects.REGENERATION)) {
            player.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100, 1, false, false, true));
        }
    }

    // ---------- Music discs ----------
    private static RegistryObject<Item> disc(String name, int seconds, int signal) {
        RegistryObject<SoundEvent> sound = GoralkiMod.SOUNDS.register("music_disc." + name, () -> SoundEvent.createVariableRangeEvent(
                new net.minecraft.resources.ResourceLocation(GoralkiMod.MODID, "music_disc." + name)));
        return item("music_disc_" + name, () -> new RecordItem(signal, sound,
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), seconds * 20));
    }

    public static final RegistryObject<Item> DISC_WALTZ = disc("waltz", 74, 5);
    public static final RegistryObject<Item> DISC_BOOGIE = disc("boogie", 72, 9);
    public static final RegistryObject<Item> DISC_MARCH = disc("march", 70, 13);

    // ---------- The Bitter King ----------
    public static final RegistryObject<Item> BITTER_SHARD = item("bitter_shard", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BITTER_KEY = item("bitter_key",
            () -> new Item(new Item.Properties().stacksTo(16).rarity(Rarity.UNCOMMON)));
    public static final RegistryObject<Item> BITTER_CORE = item("bitter_core",
            () -> new Item(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));
    public static final RegistryObject<Item> BITTER_CLEAVER = item("bitter_cleaver",
            () -> new BitterCleaver(new Item.Properties().fireResistant().rarity(Rarity.EPIC)));

    /** Slow and heavy. Every hit withers and slows down. */
    private static class BitterCleaver extends AxeItem {
        BitterCleaver(Properties properties) {
            super(Tiers.NETHERITE, 7.0F, -3.0F, properties);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            target.addEffect(new MobEffectInstance(MobEffects.WITHER, 80, 1), attacker);
            target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), attacker);
            return super.hurtEnemy(stack, target, attacker);
        }
    }

    /** Leaves a trail of sugar and heals 2 hearts for every mob it kills. */
    private static class BaronBlade extends SwordItem {
        BaronBlade(Properties properties) {
            super(Tiers.NETHERITE, 5, -2.4F, properties);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
            if (attacker.level() instanceof ServerLevel level) {
                level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY(0.6D), target.getZ(), 8, 0.4, 0.4, 0.4, 0.05);
                if (target.isDeadOrDying()) {
                    attacker.heal(4.0F);
                    level.sendParticles(ParticleTypes.HEART, attacker.getX(), attacker.getY(1.0D), attacker.getZ(), 3, 0.4, 0.2, 0.4, 0);
                }
            }
            return super.hurtEnemy(stack, target, attacker);
        }
    }
}
