package com.goralki.mod;

import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemNameBlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(GoralkiMod.MODID)
public class GoralkiMod {
    public static final String MODID = "goralki";

    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, MODID);
    public static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MODID);
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, MODID);
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(ForgeRegistries.MOB_EFFECTS, MODID);
    public static final DeferredRegister<net.minecraft.sounds.SoundEvent> SOUNDS =
            DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MODID);
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(ForgeRegistries.MENU_TYPES, MODID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    // ---------- Food ----------
    // 2.5 hunger icons = 5 hunger points.
    // Saturation = nutrition * modifier * 2  ->  5 * 0.4 * 2 = 4.0
    // alwaysEat: can be eaten with a full hunger bar, otherwise
    // reaching the addiction threshold would be practically impossible.
    private static FoodProperties food() {
        return new FoodProperties.Builder()
                .nutrition(5)
                .alwaysEat()
                .saturationMod(0.4f)
                .build();
    }

    private static RegistryObject<Item> goralki(String name) {
        return ITEMS.register(name, () -> new GoralkiItem(
                new Item.Properties().stacksTo(16).food(food())));
    }

    public static final RegistryObject<Item> GUIDE = ITEMS.register("guide",
            () -> new GuideBookItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<Item> MILK = goralki("goralki_milk");
    public static final RegistryObject<Item> CHOCOLATE = goralki("goralki_chocolate");
    public static final RegistryObject<Item> NUT = goralki("goralki_nut");
    public static final RegistryObject<Item> COCONUT = goralki("goralki_coconut");

    // Secret sabotage: explosive Goralki* of every flavor (flavor Goralki + 4 gunpowder). Eating one blows up.
    // Same texture as the normal ones, the name only ends with a "*".
    private static RegistryObject<Item> explosive(String name) {
        return ITEMS.register(name, () -> new ExplosiveGoralkiItem(
                new Item.Properties().stacksTo(16).food(food())));
    }

    public static final RegistryObject<Item> EXPLOSIVE_MILK = explosive("goralki_explosive_milk");
    public static final RegistryObject<Item> EXPLOSIVE_CHOCOLATE = explosive("goralki_explosive_chocolate");
    public static final RegistryObject<Item> EXPLOSIVE_NUT = explosive("goralki_explosive_nut");
    public static final RegistryObject<Item> EXPLOSIVE_COCONUT = explosive("goralki_explosive_coconut");

    // Wafer: 2 hunger icons (4 points), saturation 2 (4 * 0.25 * 2 = 2.0)
    public static final RegistryObject<Item> WAFER = ITEMS.register("wafer",
            () -> new Item(new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(4).saturationMod(0.25f).build())));

    // Raw flavor ingredients: hazelnut (drops from leaves) and coconut (generates on beaches)
    // Hazelnut: 1 hunger icon (2 points), saturation 4 (2 * 1.0 * 2 = 4.0), in exchange for 1 heart of damage
    public static final RegistryObject<Item> HAZELNUT = ITEMS.register("hazelnut",
            () -> new HazelnutItem(GoralkiMod.HAZELNUT_CROP.get(), new Item.Properties().food(
                    new FoodProperties.Builder().nutrition(2).saturationMod(1.0f).build())));

    public static final RegistryObject<Block> COCONUT_BLOCK = BLOCKS.register("coconut",
            () -> new CoconutBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN)
                    .strength(0.3F).sound(SoundType.WOOD).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Item> COCONUT_ITEM = ITEMS.register("coconut",
            () -> new CoconutItem(COCONUT_BLOCK.get(), new Item.Properties()));

    public static final RegistryObject<EntityType<ThrownCoconut>> THROWN_COCONUT = ENTITIES.register("thrown_coconut",
            () -> EntityType.Builder.<ThrownCoconut>of(ThrownCoconut::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
                    .build("thrown_coconut"));

    public static final RegistryObject<EntityType<ThrownGoralki>> THROWN_GORALKI = ENTITIES.register("thrown_goralki",
            () -> EntityType.Builder.<ThrownGoralki>of(ThrownGoralki::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10)
                    .build("thrown_goralki"));

    // Slingshot: fires Goralki only
    public static final RegistryObject<Item> SLINGSHOT = ITEMS.register("slingshot",
            () -> new SlingshotItem(new Item.Properties().durability(250)));

    // ---------- Crops ----------
    // Coconut seeds (any axe + coconut = 8) grow into a coconut crop: 12 stages, 1.5x longer than wheat.
    public static final RegistryObject<Block> COCONUT_CROP = BLOCKS.register("coconut_crop",
            () -> new CoconutCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT)));
    public static final RegistryObject<Item> COCONUT_SEEDS = ITEMS.register("coconut_seeds",
            () -> new ItemNameBlockItem(COCONUT_CROP.get(), new Item.Properties()));
    // A planted hazelnut grows like wheat and gives 4 hazelnuts.
    public static final RegistryObject<Block> HAZELNUT_CROP = BLOCKS.register("hazelnut_crop",
            () -> new HazelnutCropBlock(BlockBehaviour.Properties.copy(Blocks.WHEAT)));

    // ---------- Wrapper armor ----------
    // Eating a Goralki leaves a wrapper. Armor made of wrappers: brand new it protects nothing,
    // the more worn it is the better it protects (netherite level at 1 durability left).
    public static final RegistryObject<Item> WRAPPER = ITEMS.register("wrapper",
            () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> WRAPPER_HELMET = ITEMS.register("wrapper_helmet",
            () -> new GoralkiArmorItem(ArmorItem.Type.HELMET, new Item.Properties()));
    public static final RegistryObject<Item> WRAPPER_CHESTPLATE = ITEMS.register("wrapper_chestplate",
            () -> new GoralkiArmorItem(ArmorItem.Type.CHESTPLATE, new Item.Properties()));
    public static final RegistryObject<Item> WRAPPER_LEGGINGS = ITEMS.register("wrapper_leggings",
            () -> new GoralkiArmorItem(ArmorItem.Type.LEGGINGS, new Item.Properties()));
    public static final RegistryObject<Item> WRAPPER_BOOTS = ITEMS.register("wrapper_boots",
            () -> new GoralkiArmorItem(ArmorItem.Type.BOOTS, new Item.Properties()));

    public static final RegistryObject<Item> DETOX = ITEMS.register("detox",
            () -> new DetoxItem(new Item.Properties().stacksTo(16)));

    // Supercharged Goralki (6 minutes of near-immortality, then death) and the Ultra Detox that cures it
    public static final RegistryObject<Item> SUPER = ITEMS.register("goralki_super",
            () -> new SuperGoralkiItem(new Item.Properties().stacksTo(16).food(food())));
    public static final RegistryObject<Item> ANTI_DETOX = ITEMS.register("anti_detox",
            () -> new AntiDetoxItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<Item> ULTRA_DETOX = ITEMS.register("ultra_detox",
            () -> new UltraDetoxItem(new Item.Properties().stacksTo(16)));

    // ---------- Boxes (placeable, stack to 2) ----------
    private static BlockBehaviour.Properties boxProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                .strength(0.5F).sound(SoundType.WOOL).noOcclusion().pushReaction(PushReaction.DESTROY);
    }

    private static RegistryObject<Block> box(String flavor, RegistryObject<Item> content) {
        return BLOCKS.register("box_" + flavor, () -> new GoralkiBoxBlock(boxProperties(), content));
    }

    /** Goralki bomb: looks like a normal box, explodes when opened. */
    private static RegistryObject<Block> bombBox(String flavor, RegistryObject<Item> content) {
        return BLOCKS.register("box_explosive_" + flavor, () -> new ExplosiveBoxBlock(boxProperties(), content));
    }

    private static RegistryObject<Item> boxItem(String flavor, RegistryObject<Block> block) {
        return ITEMS.register("box_" + flavor,
                () -> new BlockItem(block.get(), new Item.Properties().stacksTo(2)));
    }

    public static final RegistryObject<Block> BOX_MILK = box("milk", MILK);
    public static final RegistryObject<Block> BOX_CHOCOLATE = box("chocolate", CHOCOLATE);
    public static final RegistryObject<Block> BOX_NUT = box("nut", NUT);
    public static final RegistryObject<Block> BOX_COCONUT = box("coconut", COCONUT);
    public static final RegistryObject<Item> BOX_MILK_ITEM = boxItem("milk", BOX_MILK);
    public static final RegistryObject<Item> BOX_CHOCOLATE_ITEM = boxItem("chocolate", BOX_CHOCOLATE);
    public static final RegistryObject<Item> BOX_NUT_ITEM = boxItem("nut", BOX_NUT);
    public static final RegistryObject<Item> BOX_COCONUT_ITEM = boxItem("coconut", BOX_COCONUT);

    public static final RegistryObject<Block> BOMB_MILK = bombBox("milk", EXPLOSIVE_MILK);
    public static final RegistryObject<Item> BOMB_MILK_ITEM = boxItem("explosive_milk", BOMB_MILK);
    public static final RegistryObject<Block> BOMB_CHOCOLATE = bombBox("chocolate", EXPLOSIVE_CHOCOLATE);
    public static final RegistryObject<Item> BOMB_CHOCOLATE_ITEM = boxItem("explosive_chocolate", BOMB_CHOCOLATE);
    public static final RegistryObject<Block> BOMB_NUT = bombBox("nut", EXPLOSIVE_NUT);
    public static final RegistryObject<Item> BOMB_NUT_ITEM = boxItem("explosive_nut", BOMB_NUT);
    public static final RegistryObject<Block> BOMB_COCONUT = bombBox("coconut", EXPLOSIVE_COCONUT);
    public static final RegistryObject<Item> BOMB_COCONUT_ITEM = boxItem("explosive_coconut", BOMB_COCONUT);

    // ---------- Shop machine (owned by a player) ----------
    public static final RegistryObject<Block> SHOP_MACHINE = BLOCKS.register("shop_machine",
            () -> new ShopMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLUE)
                    .strength(3.0F, 1200.0F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Item> SHOP_MACHINE_ITEM = ITEMS.register("shop_machine",
            () -> new BlockItem(SHOP_MACHINE.get(), new Item.Properties().stacksTo(16)));
    public static final RegistryObject<BlockEntityType<ShopMachineBlockEntity>> SHOP_MACHINE_BE =
            BLOCK_ENTITIES.register("shop_machine", () -> BlockEntityType.Builder
                    .of(ShopMachineBlockEntity::new, SHOP_MACHINE.get()).build(null));
    public static final RegistryObject<MenuType<ShopMenu>> SHOP_MENU = MENUS.register("shop_machine",
            () -> new MenuType<>(ShopMenu::new, FeatureFlags.VANILLA_SET));

    // ---------- Bank: the dealer and the guards ----------
    public static final RegistryObject<EntityType<GoralkiDealer>> DEALER = ENTITIES.register("dealer",
            () -> EntityType.Builder.of(GoralkiDealer::new, MobCategory.MISC)
                    .sized(0.6F, 1.95F).clientTrackingRange(10).build("dealer"));
    public static final RegistryObject<EntityType<BankGuard>> BANK_GUARD = ENTITIES.register("bank_guard",
            () -> EntityType.Builder.of(BankGuard::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.95F).clientTrackingRange(8).build("bank_guard"));
    public static final RegistryObject<Item> DEALER_EGG = ITEMS.register("dealer_spawn_egg",
            () -> new ForgeSpawnEggItem(DEALER, 0x2B1B3D, 0xE53935, new Item.Properties()));
    public static final RegistryObject<Item> BANK_GUARD_EGG = ITEMS.register("bank_guard_spawn_egg",
            () -> new ForgeSpawnEggItem(BANK_GUARD, 0x1F2F55, 0xF2C230, new Item.Properties()));

    // ---------- Vending machine (2 blocks tall) ----------
    public static final RegistryObject<Block> VENDING_MACHINE = BLOCKS.register("vending_machine",
            () -> new VendingMachineBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_RED)
                    .strength(3.0F, 6.0F).sound(SoundType.METAL).noOcclusion().pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Item> VENDING_MACHINE_ITEM = ITEMS.register("vending_machine",
            () -> new BlockItem(VENDING_MACHINE.get(), new Item.Properties().stacksTo(16)));

    /** Flavor by index (0 milk, 1 chocolate, 2 nut, 3 coconut), used by the vending machine. */
    public static Item goralekByIndex(int i) {
        return switch (i) {
            case 0 -> MILK.get();
            case 1 -> CHOCOLATE.get();
            case 2 -> NUT.get();
            default -> COCONUT.get();
        };
    }

    // ---------- Effects ----------
    public static final RegistryObject<MobEffect> ADDICTION = EFFECTS.register("addiction",
            () -> new GoralkiEffect(MobEffectCategory.HARMFUL, 0xC62828));
    public static final RegistryObject<MobEffect> DETOXED = EFFECTS.register("detoxed",
            () -> new GoralkiEffect(MobEffectCategory.BENEFICIAL, 0x4CAF50));
    public static final RegistryObject<MobEffect> SUPERCHARGED = EFFECTS.register("supercharged",
            () -> new GoralkiEffect(MobEffectCategory.NEUTRAL, 0xFFD54F));

    // ---------- Creative tab ----------
    public static final RegistryObject<CreativeModeTab> TAB = TABS.register("goralki_tab",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.goralki"))
                    .icon(() -> MILK.get().getDefaultInstance())
                    .displayItems((params, output) -> {
                        output.accept(GUIDE.get());
                        output.accept(MILK.get());
                        output.accept(CHOCOLATE.get());
                        output.accept(NUT.get());
                        output.accept(COCONUT.get());
                        output.accept(WAFER.get());
                        output.accept(HAZELNUT.get());
                        output.accept(COCONUT_ITEM.get());
                        output.accept(DETOX.get());
                        output.accept(ULTRA_DETOX.get());
                        output.accept(ANTI_DETOX.get());
                        output.accept(SUPER.get());
                        output.accept(SLINGSHOT.get());
                        output.accept(EXPLOSIVE_MILK.get());
                        output.accept(EXPLOSIVE_CHOCOLATE.get());
                        output.accept(EXPLOSIVE_NUT.get());
                        output.accept(EXPLOSIVE_COCONUT.get());
                        output.accept(COCONUT_SEEDS.get());
                        output.accept(WRAPPER.get());
                        output.accept(WRAPPER_HELMET.get());
                        output.accept(WRAPPER_CHESTPLATE.get());
                        output.accept(WRAPPER_LEGGINGS.get());
                        output.accept(WRAPPER_BOOTS.get());
                        output.accept(BOX_MILK_ITEM.get());
                        output.accept(BOX_CHOCOLATE_ITEM.get());
                        output.accept(BOX_NUT_ITEM.get());
                        output.accept(BOX_COCONUT_ITEM.get());
                        output.accept(VENDING_MACHINE_ITEM.get());
                        output.accept(SHOP_MACHINE_ITEM.get());
                        output.accept(BOMB_MILK_ITEM.get());
                        output.accept(BOMB_CHOCOLATE_ITEM.get());
                        output.accept(BOMB_NUT_ITEM.get());
                        output.accept(BOMB_COCONUT_ITEM.get());
                        output.accept(DEALER_EGG.get());
                        output.accept(BANK_GUARD_EGG.get());
                        DreamBlocks.addToTab(output);
                    })
                    .build());

    public GoralkiMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, GoralkiConfig.SPEC);

        // the Dream: loading these classes registers their content
        DreamBlocks.init();
        CandyBlocks.init();
        DreamItems.init();
        DreamMobs.init();

        BLOCKS.register(bus);
        SOUNDS.register(bus);
        bus.addListener(GoralkiMod::setup);
        DeepStructure.init();
        FlatStructure.TYPES.register(bus);
        CandyBlocks.FLUIDS.register(bus);
        DreamFeatures.FEATURES.register(bus);
        ENTITIES.register(bus);
        ITEMS.register(bus);
        EFFECTS.register(bus);
        BLOCK_ENTITIES.register(bus);
        MENUS.register(bus);
        TABS.register(bus);
        bus.addListener(GoralkiMod::registerAttributes);
    }

    /** The Góralki Dream dimension (defined in data/goralki/dimension/dream.json). */
    public static final ResourceKey<Level> DREAM = ResourceKey.create(Registries.DIMENSION, new ResourceLocation(MODID, "dream"));

    private static void registerAttributes(EntityAttributeCreationEvent e) {
        e.put(DEALER.get(), GoralkiDealer.createAttributes().build());
        e.put(BANK_GUARD.get(), BankGuard.createAttributes().build());
    }

    /** Plants can be composted, with the same chances as similar vanilla items. */
    private static void setup(net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) {
        e.enqueueWork(() -> {
            var compost = net.minecraft.world.level.block.ComposterBlock.COMPOSTABLES;
            for (Block block : ForgeRegistries.BLOCKS) {
                if (!MODID.equals(ForgeRegistries.BLOCKS.getKey(block).getNamespace())) continue;
                if (block instanceof net.minecraft.world.level.block.LeavesBlock
                        || block instanceof net.minecraft.world.level.block.SaplingBlock) compost.put(block, 0.3F);
            }
            compost.put(COCONUT_SEEDS.get(), 0.3F);
            compost.put(HAZELNUT.get(), 0.3F);
            compost.put(DreamBlocks.SUGAR_FLOWER.get(), 0.65F);
            compost.put(DreamBlocks.CREAM_MUSHROOM.get(), 0.65F);
            compost.put(COCONUT_ITEM.get(), 0.65F);
            compost.put(WAFER.get(), 0.65F);
        });
    }
}
