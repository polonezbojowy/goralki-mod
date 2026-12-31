package com.goralki.mod;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SlimeBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Blocks and items of the Góralki Dream dimension (terrain, ores, trees, plants, altars). */
public final class DreamBlocks {
    private DreamBlocks() {}

    static final List<RegistryObject<Item>> TAB_ITEMS = new ArrayList<>();

    /** Called from the mod constructor so that everything below is registered in time. */
    public static void init() {}

    public static void addToTab(CreativeModeTab.Output output) {
        for (RegistryObject<Item> item : TAB_ITEMS) output.accept(item.get());
    }

    private static BlockBehaviour.Properties props(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color);
    }

    private static RegistryObject<Block> block(String name, Supplier<Block> supplier) {
        RegistryObject<Block> b = GoralkiMod.BLOCKS.register(name, supplier);
        TAB_ITEMS.add(GoralkiMod.ITEMS.register(name, () -> new BlockItem(b.get(), new Item.Properties())));
        return b;
    }

    // ---------- Items ----------
    public static final RegistryObject<Item> SUGARITE = registerSugarite();

    private static RegistryObject<Item> registerSugarite() {
        RegistryObject<Item> item = GoralkiMod.ITEMS.register("sugarite", () -> new Item(new Item.Properties()));
        TAB_ITEMS.add(item);
        return item;
    }

    // ---------- Terrain and ores ----------
    public static final RegistryObject<Block> WAFER_STONE = block("wafer_stone",
            () -> new Block(props(MapColor.SAND).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> WAFER_BRICKS = block("wafer_bricks",
            () -> new Block(props(MapColor.SAND).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CHOCOLATE_DIRT = block("chocolate_dirt",
            () -> new Block(props(MapColor.COLOR_BROWN).strength(0.5F).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> SUGAR_SAND = block("sugar_sand",
            () -> new SandBlock(0xF1E6C8, props(MapColor.SNOW).strength(0.5F).sound(SoundType.SAND)));
    public static final RegistryObject<Block> SUGARITE_ORE = block("sugarite_ore",
            () -> new DropExperienceBlock(props(MapColor.SAND).strength(3.0F, 3.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE), UniformInt.of(1, 4)));
    public static final RegistryObject<Block> COCOA_ORE = block("cocoa_ore",
            () -> new DropExperienceBlock(props(MapColor.SAND).strength(2.0F, 3.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.STONE), UniformInt.of(0, 2)));
    public static final RegistryObject<Block> SUGARITE_BLOCK = block("sugarite_block",
            () -> new Block(props(MapColor.COLOR_PINK).strength(5.0F, 6.0F).requiresCorrectToolForDrops()
                    .sound(SoundType.AMETHYST)));

    // ---------- Altar ----------
    public static final RegistryObject<Block> DREAM_ALTAR = block("dream_altar",
            () -> new DreamAltarBlock(props(MapColor.COLOR_PURPLE).strength(3.5F, 1200.0F).requiresCorrectToolForDrops()
                    .lightLevel(state -> 8).sound(SoundType.AMETHYST)));

    /** No item: made by lighting a frame of Chocolate Bricks. */
    public static final RegistryObject<Block> DREAM_PORTAL = GoralkiMod.BLOCKS.register("dream_portal",
            () -> new DreamPortalBlock(props(MapColor.COLOR_PINK).noCollission().strength(-1.0F).noLootTable()
                    .lightLevel(state -> 11).sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> BARON_ALTAR = block("baron_altar",
            () -> new BossAltarBlock(props(MapColor.GOLD).strength(-1.0F, 3600000.0F).noLootTable()
                    .lightLevel(state -> 10).sound(SoundType.METAL),
                    () -> DreamItems.GOLDEN_WRAPPER.get(), () -> DreamMobs.WAFER_BARON.get(),
                    "The altar waits for a Golden Wrapper.", "The Wafer Baron wakes up!", "summon_baron"));
    public static final RegistryObject<Block> BITTER_ALTAR = block("bitter_altar",
            () -> new BossAltarBlock(props(MapColor.COLOR_BLACK).strength(-1.0F, 3600000.0F).noLootTable()
                    .lightLevel(state -> 7).sound(SoundType.NETHER_BRICKS),
                    () -> DreamItems.BITTER_KEY.get(), () -> DreamMobs.BITTER_KING.get(),
                    "The altar waits for a Bitter Key.", "The Bitter King rises!", "summon_king"));
    public static final RegistryObject<Block> BITTER_HEART = block("bitter_heart",
            () -> new BitterHeartBlock(props(MapColor.COLOR_RED).strength(-1.0F, 3600000.0F).noLootTable()
                    .lightLevel(state -> state.getValue(BitterHeartBlock.LIT) ? 14 : 3).sound(SoundType.NETHER_BRICKS)));
    public static final RegistryObject<Block> DREAM_SEAL = block("dream_seal",
            () -> new DreamSealBlock(props(MapColor.COLOR_PINK).strength(-1.0F, 3600000.0F).noLootTable()
                    .forceSolidOn() // or water would wash the open seal away
                    .noOcclusion().isViewBlocking((s, g, p) -> false).isSuffocating((s, g, p) -> false)
                    .sound(SoundType.GLASS).pushReaction(PushReaction.BLOCK)));
    public static final RegistryObject<Block> BARON_TROPHY = block("baron_trophy",
            () -> new TrophyBlock(props(MapColor.GOLD).strength(1.0F, 1200.0F).noOcclusion().sound(SoundType.METAL)));

    public static final RegistryObject<Block> BITTER_TROPHY = block("bitter_trophy",
            () -> new TrophyBlock(props(MapColor.COLOR_BLACK).strength(1.0F, 1200.0F).noOcclusion().sound(SoundType.METAL)));

    // ---------- Caves, cotton candy, jelly and lollipops ----------
    public static final RegistryObject<Block> BITTER_STONE = block("bitter_stone",
            () -> new Block(props(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final RegistryObject<Block> CREAM_BLOCK = block("cream_block",
            () -> new Block(props(MapColor.SNOW).strength(0.4F).sound(SoundType.SNOW)));
    public static final RegistryObject<Block> SUGAR_CRYSTAL = block("sugar_crystal",
            () -> new AmethystClusterBlock(7, 3, props(MapColor.COLOR_PINK).strength(1.0F).noOcclusion().forceSolidOn()
                    .lightLevel(state -> 7).sound(SoundType.AMETHYST_CLUSTER).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> JELLY_BLOCK = block("jelly_block",
            () -> new SlimeBlock(props(MapColor.COLOR_PINK).friction(0.8F).noOcclusion().sound(SoundType.SLIME_BLOCK)));
    public static final RegistryObject<Block> CANDY_STICK = block("candy_stick",
            () -> new RotatedPillarBlock(props(MapColor.SNOW).strength(1.0F).sound(SoundType.BONE_BLOCK)));
    private static RegistryObject<Block> lollipop(String color, MapColor map) {
        return block(color + "_lollipop", () -> new Block(props(map).strength(0.8F).sound(SoundType.GLASS)));
    }
    public static final RegistryObject<Block> RED_LOLLIPOP = lollipop("red", MapColor.COLOR_RED);
    public static final RegistryObject<Block> LIME_LOLLIPOP = lollipop("lime", MapColor.COLOR_LIGHT_GREEN);
    public static final RegistryObject<Block> BLUE_LOLLIPOP = lollipop("blue", MapColor.COLOR_LIGHT_BLUE);

    // ---------- Building blocks ----------
    public static final RegistryObject<Block> BITTER_BRICKS = block("bitter_bricks",
            () -> new Block(props(MapColor.COLOR_BLACK).strength(3.0F, 9.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE_BRICKS)));
    public static final RegistryObject<Block> BITTER_LANTERN = block("bitter_lantern",
            () -> new Block(props(MapColor.COLOR_RED).strength(0.5F).lightLevel(state -> 13).sound(SoundType.GLASS)));
    public static final RegistryObject<Block> CARAMEL_STONE = block("caramel_stone",
            () -> new Block(props(MapColor.COLOR_ORANGE).strength(1.2F, 5.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> CHOCOLATE_BRICKS = block("chocolate_bricks",
            () -> new Block(props(MapColor.COLOR_BROWN).strength(2.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.NETHER_BRICKS)));
    public static final RegistryObject<Block> CANDY_LANTERN = block("candy_lantern",
            () -> new Block(props(MapColor.COLOR_PINK).strength(0.3F).lightLevel(state -> 15).sound(SoundType.GLASS)));

    private static RegistryObject<Block> stairs(String name, RegistryObject<Block> base) {
        return block(name, () -> base.get() instanceof DreamWood.Planks
                ? new DreamWood.Stairs(() -> base.get().defaultBlockState(), BlockBehaviour.Properties.copy(base.get()))
                : new StairBlock(() -> base.get().defaultBlockState(), BlockBehaviour.Properties.copy(base.get())));
    }

    private static RegistryObject<Block> slab(String name, RegistryObject<Block> base) {
        return block(name, () -> base.get() instanceof DreamWood.Planks
                ? new DreamWood.Slab(BlockBehaviour.Properties.copy(base.get()))
                : new SlabBlock(BlockBehaviour.Properties.copy(base.get())));
    }

    private static RegistryObject<Block> wall(String name, RegistryObject<Block> base) {
        return block(name, () -> new WallBlock(BlockBehaviour.Properties.copy(base.get()).forceSolidOn()));
    }

    public static final RegistryObject<Block> WAFER_BRICK_STAIRS = stairs("wafer_brick_stairs", WAFER_BRICKS);
    public static final RegistryObject<Block> WAFER_BRICK_SLAB = slab("wafer_brick_slab", WAFER_BRICKS);
    public static final RegistryObject<Block> WAFER_BRICK_WALL = wall("wafer_brick_wall", WAFER_BRICKS);
    public static final RegistryObject<Block> CHOCOLATE_BRICK_STAIRS = stairs("chocolate_brick_stairs", CHOCOLATE_BRICKS);
    public static final RegistryObject<Block> CHOCOLATE_BRICK_SLAB = slab("chocolate_brick_slab", CHOCOLATE_BRICKS);
    public static final RegistryObject<Block> CHOCOLATE_BRICK_WALL = wall("chocolate_brick_wall", CHOCOLATE_BRICKS);

    public static final RegistryObject<Block> BITTER_BRICK_STAIRS = stairs("bitter_brick_stairs", BITTER_BRICKS);
    public static final RegistryObject<Block> BITTER_BRICK_SLAB = slab("bitter_brick_slab", BITTER_BRICKS);
    public static final RegistryObject<Block> BITTER_BRICK_WALL = wall("bitter_brick_wall", BITTER_BRICKS);

    // ---------- Plants ----------
    public static final RegistryObject<Block> CREAM_MUSHROOM = block("cream_mushroom",
            () -> new CreamMushroomBlock(props(MapColor.SNOW).noCollission().instabreak().lightLevel(state -> 9)
                    .sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> SUGAR_FLOWER = block("sugar_flower",
            () -> new DreamPlantBlock(props(MapColor.PLANT).noCollission().instabreak().sound(SoundType.GRASS)
                    .pushReaction(PushReaction.DESTROY)));

    // ---------- Trees (biscuit, chocolate, candy) ----------
    private static RegistryObject<Block> log(String name, MapColor color) {
        return block(name, () -> new DreamWood.Log(props(color).strength(2.0F).sound(SoundType.WOOD)));
    }

    private static RegistryObject<Block> planks(String name, MapColor color) {
        return block(name, () -> new DreamWood.Planks(props(color).strength(2.0F, 3.0F).sound(SoundType.WOOD)));
    }

    private static RegistryObject<Block> leaves(String name, MapColor color) {
        return block(name, () -> new DreamWood.Leaves(props(color).strength(0.2F).randomTicks().sound(SoundType.GRASS)
                .noOcclusion().isValidSpawn((s, g, p, e) -> false).isSuffocating((s, g, p) -> false)
                .isViewBlocking((s, g, p) -> false)));
    }

    private static RegistryObject<Block> sapling(String name, String treeFeature) {
        ResourceKey<ConfiguredFeature<?, ?>> key =
                ResourceKey.create(Registries.CONFIGURED_FEATURE, new ResourceLocation(GoralkiMod.MODID, treeFeature));
        return block(name, () -> new SaplingBlock(new DreamTreeGrower(key), props(MapColor.PLANT).noCollission()
                .randomTicks().instabreak().sound(SoundType.GRASS).pushReaction(PushReaction.DESTROY)));
    }

    public static final RegistryObject<Block> BISCUIT_LOG = log("biscuit_log", MapColor.SAND);
    public static final RegistryObject<Block> BISCUIT_PLANKS = planks("biscuit_planks", MapColor.SAND);
    public static final RegistryObject<Block> BISCUIT_STAIRS = stairs("biscuit_stairs", BISCUIT_PLANKS);
    public static final RegistryObject<Block> BISCUIT_SLAB = slab("biscuit_slab", BISCUIT_PLANKS);
    public static final RegistryObject<Block> BISCUIT_LEAVES = leaves("biscuit_leaves", MapColor.GOLD);
    public static final RegistryObject<Block> BISCUIT_SAPLING = sapling("biscuit_sapling", "biscuit_tree");

    public static final RegistryObject<Block> CHOCOLATE_LOG = log("chocolate_log", MapColor.COLOR_BROWN);
    public static final RegistryObject<Block> CHOCOLATE_PLANKS = planks("chocolate_planks", MapColor.COLOR_BROWN);
    public static final RegistryObject<Block> CHOCOLATE_STAIRS = stairs("chocolate_stairs", CHOCOLATE_PLANKS);
    public static final RegistryObject<Block> CHOCOLATE_SLAB = slab("chocolate_slab", CHOCOLATE_PLANKS);
    public static final RegistryObject<Block> CHOCOLATE_LEAVES = leaves("chocolate_leaves", MapColor.TERRACOTTA_BROWN);
    public static final RegistryObject<Block> CHOCOLATE_SAPLING = sapling("chocolate_sapling", "chocolate_tree");

    public static final RegistryObject<Block> CANDY_LOG = log("candy_log", MapColor.COLOR_PINK);
    public static final RegistryObject<Block> CANDY_PLANKS = planks("candy_planks", MapColor.COLOR_PINK);
    public static final RegistryObject<Block> CANDY_STAIRS = stairs("candy_stairs", CANDY_PLANKS);
    public static final RegistryObject<Block> CANDY_SLAB = slab("candy_slab", CANDY_PLANKS);
    public static final RegistryObject<Block> CANDY_LEAVES = leaves("candy_leaves", MapColor.COLOR_PINK);
    public static final RegistryObject<Block> CANDY_SAPLING = sapling("candy_sapling", "candy_tree");

    // cotton candy grows on candy logs
    public static final RegistryObject<Block> COTTON_CANDY_LEAVES = leaves("cotton_candy_leaves", MapColor.COLOR_PINK);
    public static final RegistryObject<Block> COTTON_CANDY_SAPLING = sapling("cotton_candy_sapling", "cotton_candy_tree");

    // ---------- 1.9.0: honey, ice cream, licorice and rock candy ----------
    private static RegistryObject<Block> ore(String name, MapColor color, SoundType sound, float hardness, int minXp, int maxXp) {
        return block(name, () -> new DropExperienceBlock(props(color).strength(hardness, 3.0F).requiresCorrectToolForDrops()
                .sound(sound), UniformInt.of(minXp, maxXp)));
    }

    public static final RegistryObject<Block> AMBER_ORE = ore("amber_ore", MapColor.SAND, SoundType.STONE, 3.0F, 2, 5);
    public static final RegistryObject<Block> FROSTMINT_ORE = ore("frostmint_ore", MapColor.SAND, SoundType.STONE, 3.0F, 2, 5);
    public static final RegistryObject<Block> NOUGATITE_ORE = ore("nougatite_ore", MapColor.DEEPSLATE, SoundType.DEEPSLATE, 8.0F, 6, 12);

    private static RegistryObject<Block> gemBlock(String name, MapColor color) {
        return block(name, () -> new Block(props(color).strength(5.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.AMETHYST)));
    }

    public static final RegistryObject<Block> AMBER_BLOCK = gemBlock("amber_block", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> FROSTMINT_BLOCK = gemBlock("frostmint_block", MapColor.COLOR_CYAN);
    public static final RegistryObject<Block> NOUGATITE_BLOCK = gemBlock("nougatite_block", MapColor.TERRACOTTA_WHITE);
    public static final RegistryObject<Block> AMBER_LAMP = block("amber_lamp",
            () -> new Block(props(MapColor.COLOR_ORANGE).strength(0.5F).lightLevel(state -> 15).sound(SoundType.GLASS)));

    public static final RegistryObject<Block> HONEYCOMB_STONE = block("honeycomb_stone",
            () -> new Block(props(MapColor.COLOR_YELLOW).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)));
    public static final RegistryObject<Block> SOFT_CARAMEL = block("soft_caramel",
            () -> new Block(props(MapColor.COLOR_ORANGE).strength(0.6F).speedFactor(0.6F).jumpFactor(0.7F).sound(SoundType.HONEY_BLOCK)));

    private static RegistryObject<Block> iceCream(String flavor, MapColor color) {
        return block(flavor + "_ice_cream", () -> new Block(props(color).strength(0.4F).sound(SoundType.SNOW)));
    }

    public static final RegistryObject<Block> VANILLA_ICE_CREAM = iceCream("vanilla", MapColor.SNOW);
    public static final RegistryObject<Block> STRAWBERRY_ICE_CREAM = iceCream("strawberry", MapColor.COLOR_PINK);
    public static final RegistryObject<Block> MINT_ICE_CREAM = iceCream("mint", MapColor.COLOR_LIGHT_GREEN);
    public static final RegistryObject<Block> WAFFLE_CONE = block("waffle_cone",
            () -> new Block(props(MapColor.SAND).strength(1.0F).sound(SoundType.WOOD)));

    public static final RegistryObject<Block> LICORICE_LOG = log("licorice_log", MapColor.COLOR_BLACK);
    public static final RegistryObject<Block> LICORICE_PLANKS = planks("licorice_planks", MapColor.COLOR_BLACK);
    public static final RegistryObject<Block> LICORICE_STAIRS = stairs("licorice_stairs", LICORICE_PLANKS);
    public static final RegistryObject<Block> LICORICE_SLAB = slab("licorice_slab", LICORICE_PLANKS);
    public static final RegistryObject<Block> LICORICE_LEAVES = leaves("licorice_leaves", MapColor.COLOR_PURPLE);
    public static final RegistryObject<Block> LICORICE_SAPLING = sapling("licorice_sapling", "licorice_tree");

    private static RegistryObject<Block> rockCandy(String color, MapColor map) {
        return block(color + "_rock_candy", () -> new Block(props(map).strength(1.5F).requiresCorrectToolForDrops()
                .lightLevel(state -> 8).sound(SoundType.AMETHYST)));
    }

    public static final RegistryObject<Block> BLUE_ROCK_CANDY = rockCandy("blue", MapColor.COLOR_LIGHT_BLUE);
    public static final RegistryObject<Block> PURPLE_ROCK_CANDY = rockCandy("purple", MapColor.COLOR_PURPLE);
    public static final RegistryObject<Block> ROCK_CANDY_CLUSTER = block("rock_candy_cluster",
            () -> new AmethystClusterBlock(7, 3, props(MapColor.COLOR_LIGHT_BLUE).strength(1.0F).noOcclusion().forceSolidOn()
                    .lightLevel(state -> 9).sound(SoundType.AMETHYST_CLUSTER).pushReaction(PushReaction.DESTROY)));
}
