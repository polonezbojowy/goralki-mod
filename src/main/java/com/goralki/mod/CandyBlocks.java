package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** 1.12.0: everything that used to be a vanilla block in the Dream, from the bedrock up to the furniture. */
public final class CandyBlocks {
    private CandyBlocks() {}

    public static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(ForgeRegistries.FLUIDS, GoralkiMod.MODID);

    public static void init() {}

    private static BlockBehaviour.Properties props(MapColor color) {
        return BlockBehaviour.Properties.of().mapColor(color);
    }

    private static <T extends Block> RegistryObject<Block> block(String name, Supplier<T> supplier) {
        RegistryObject<Block> b = GoralkiMod.BLOCKS.register(name, supplier);
        DreamBlocks.TAB_ITEMS.add(GoralkiMod.ITEMS.register(name, () -> new net.minecraft.world.item.BlockItem(b.get(), new Item.Properties())));
        return b;
    }

    private static boolean never(BlockState state, BlockGetter level, BlockPos pos) {
        return false;
    }

    // ---------- the milk of the Milk Sea: behaves exactly like water ----------
    public static final RegistryObject<FlowingFluid> MILK = FLUIDS.register("milk", () -> new ForgeFlowingFluid.Source(milk()));
    public static final RegistryObject<FlowingFluid> FLOWING_MILK = FLUIDS.register("flowing_milk", () -> new ForgeFlowingFluid.Flowing(milk()));
    public static final RegistryObject<LiquidBlock> MILK_BLOCK = GoralkiMod.BLOCKS.register("milk",
            () -> new LiquidBlock(MILK, BlockBehaviour.Properties.copy(Blocks.WATER).mapColor(MapColor.SNOW).noLootTable()));

    private static ForgeFlowingFluid.Properties milk() {
        // a bucket of it is a normal milk bucket
        return new ForgeFlowingFluid.Properties(ForgeMod.WATER_TYPE, MILK, FLOWING_MILK)
                .block(MILK_BLOCK).bucket(() -> Items.MILK_BUCKET).explosionResistance(100.0F);
    }

    // ---------- terrain ----------
    public static final RegistryObject<Block> JAWBREAKER = block("jawbreaker",
            () -> new Block(props(MapColor.COLOR_PURPLE).strength(-1.0F, 3600000.0F).noLootTable().isValidSpawn((s, g, p, e) -> false)
                    .sound(SoundType.GLASS)));
    public static final RegistryObject<Block> SUGAR_GRASS_BLOCK = block("sugar_grass_block",
            () -> new SugarGrassBlock(props(MapColor.GRASS).randomTicks().strength(0.6F).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> DARK_CHOCOLATE = block("dark_chocolate",
            () -> new Block(props(MapColor.TERRACOTTA_BLACK).strength(3.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE)));
    public static final RegistryObject<Block> MOLTEN_CARAMEL = block("molten_caramel",
            () -> new MoltenCaramelBlock(props(MapColor.COLOR_ORANGE).strength(0.5F).requiresCorrectToolForDrops().lightLevel(s -> 13)
                    .isValidSpawn((s, g, p, e) -> false).hasPostProcess((s, g, p) -> true).emissiveRendering((s, g, p) -> true)
                    .sound(SoundType.HONEY_BLOCK)));
    public static final RegistryObject<Block> SUGAR_GRASS = block("sugar_grass",
            () -> new DreamPlantBlock(props(MapColor.PLANT).noCollission().instabreak().replaceable().sound(SoundType.GRASS)
                    .offsetType(BlockBehaviour.OffsetType.XYZ).pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> CANDY_CANE = block("candy_cane",
            () -> new SugarCaneBlock(props(MapColor.COLOR_RED).noCollission().randomTicks().instabreak().sound(SoundType.BONE_BLOCK)
                    .pushReaction(PushReaction.DESTROY)));

    // ---------- the ores of the overworld, in wafer and in dark chocolate ----------
    static final String[] ORES = {"coal", "iron", "gold", "redstone", "lapis", "diamond"};
    public static final List<RegistryObject<Block>> ALL_ORES = new ArrayList<>();
    static {
        int[][] xp = {{0, 2}, {0, 0}, {0, 0}, {1, 5}, {2, 5}, {3, 7}};
        for (int i = 0; i < ORES.length; i++) {
            UniformInt drop = UniformInt.of(xp[i][0], xp[i][1]);
            ALL_ORES.add(block("wafer_" + ORES[i] + "_ore", () -> new DropExperienceBlock(props(MapColor.SAND).strength(3.0F, 3.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.STONE), drop)));
            ALL_ORES.add(block("dark_" + ORES[i] + "_ore", () -> new DropExperienceBlock(props(MapColor.TERRACOTTA_BLACK).strength(4.5F, 3.0F)
                    .requiresCorrectToolForDrops().sound(SoundType.DEEPSLATE), drop)));
        }
    }

    // ---------- building ----------
    private static RegistryObject<Block> bricks(String name, MapColor color) {
        return block(name, () -> new Block(props(color).strength(2.0F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.NETHER_BRICKS)));
    }

    public static final RegistryObject<Block> CARAMEL_BRICKS = bricks("caramel_bricks", MapColor.COLOR_ORANGE);
    public static final RegistryObject<Block> NOUGAT_BRICKS = bricks("nougat_bricks", MapColor.TERRACOTTA_WHITE);
    public static final RegistryObject<Block> CRACKED_NOUGAT_BRICKS = bricks("cracked_nougat_bricks", MapColor.TERRACOTTA_WHITE);

    static final String[] GLASS_COLORS = {"white", "pink", "blue", "yellow", "lime", "purple"};
    static final String[] MARSHMALLOW_COLORS = {"white", "pink", "blue", "yellow", "lime", "red"};
    static final String[] CARPET_COLORS = {"white", "pink", "red"};
    static {
        for (String c : GLASS_COLORS) {
            block(c + "_sugar_glass", () -> new GlassBlock(props(MapColor.NONE).strength(0.3F).sound(SoundType.GLASS).noOcclusion()
                    .isValidSpawn((s, g, p, e) -> false).isRedstoneConductor(CandyBlocks::never).isSuffocating(CandyBlocks::never)
                    .isViewBlocking(CandyBlocks::never)));
        }
        for (String c : MARSHMALLOW_COLORS) {
            block(c + "_marshmallow", () -> new Block(props(MapColor.SNOW).strength(0.8F).sound(SoundType.WOOL)) {
                @Override
                public void fallOn(net.minecraft.world.level.Level level, BlockState state, BlockPos pos,
                                   net.minecraft.world.entity.Entity entity, float distance) {
                    super.fallOn(level, state, pos, entity, distance * 0.3F); // soft
                }
            });
        }
        for (String c : CARPET_COLORS) {
            block(c + "_marshmallow_carpet", () -> new CarpetBlock(props(MapColor.SNOW).strength(0.1F).sound(SoundType.WOOL)));
        }
    }

    public static final RegistryObject<Block> LICORICE_LADDER = block("licorice_ladder",
            () -> new LadderBlock(props(MapColor.COLOR_BLACK).forceSolidOff().strength(0.4F).sound(SoundType.LADDER).noOcclusion()
                    .pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> LICORICE_ROPE = block("licorice_rope",
            () -> new ChainBlock(props(MapColor.COLOR_BLACK).forceSolidOn().strength(1.0F).sound(SoundType.WOOL).noOcclusion()));
    public static final RegistryObject<Block> LICORICE_BARS = block("licorice_bars",
            () -> new IronBarsBlock(props(MapColor.COLOR_BLACK).strength(2.0F, 6.0F).sound(SoundType.BONE_BLOCK).noOcclusion()));
    public static final RegistryObject<Block> SPUN_SUGAR = block("spun_sugar",
            () -> new WebBlock(props(MapColor.SNOW).forceSolidOn().noCollission().strength(1.5F).sound(SoundType.WOOL)
                    .pushReaction(PushReaction.DESTROY)));
    public static final RegistryObject<Block> COOKBOOK_SHELF = block("cookbook_shelf",
            () -> new Block(props(MapColor.WOOD).strength(1.5F).sound(SoundType.WOOD)));

    private static RegistryObject<Block> door(String name, MapColor color, BlockSetType type) {
        RegistryObject<Block> b = GoralkiMod.BLOCKS.register(name, () -> new DoorBlock(props(color).strength(3.0F).noOcclusion()
                .pushReaction(PushReaction.DESTROY), type));
        DreamBlocks.TAB_ITEMS.add(GoralkiMod.ITEMS.register(name, () -> new DoubleHighBlockItem(b.get(), new Item.Properties())));
        return b;
    }

    public static final RegistryObject<Block> CANDY_DOOR = door("candy_door", MapColor.COLOR_PINK, BlockSetType.CHERRY);
    public static final RegistryObject<Block> LICORICE_DOOR = door("licorice_door", MapColor.COLOR_BLACK, BlockSetType.DARK_OAK);
    public static final RegistryObject<Block> BISCUIT_FENCE = block("biscuit_fence",
            () -> new DreamWood.Fence(props(MapColor.SAND).forceSolidOn().strength(2.0F, 3.0F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> CANDY_FENCE = block("candy_fence",
            () -> new DreamWood.Fence(props(MapColor.COLOR_PINK).forceSolidOn().strength(2.0F, 3.0F).sound(SoundType.WOOD)));

    // ---------- furniture that works ----------
    public static final RegistryObject<Block> CANDY_CHEST = block("candy_chest",
            () -> new CandyChestBlock(props(MapColor.COLOR_PINK).strength(2.0F).sound(SoundType.WOOD).noOcclusion()));
    public static final RegistryObject<BlockEntityType<CandyChestBlock.Chest>> CANDY_CHEST_BE = GoralkiMod.BLOCK_ENTITIES.register(
            "candy_chest", () -> BlockEntityType.Builder.of(CandyChestBlock.Chest::new, CANDY_CHEST.get()).build(null));
    public static final RegistryObject<Block> CANDY_WORKBENCH = block("candy_workbench",
            () -> new CandyWorkbenchBlock(props(MapColor.COLOR_PINK).strength(2.5F).sound(SoundType.WOOD)));
    public static final RegistryObject<Block> CARAMEL_OVEN = block("caramel_oven",
            () -> new CaramelOvenBlock(props(MapColor.COLOR_ORANGE).strength(3.5F).requiresCorrectToolForDrops()
                    .lightLevel(s -> s.getValue(AbstractFurnaceBlock.LIT) ? 13 : 0).sound(SoundType.NETHER_BRICKS)));
    public static final RegistryObject<BlockEntityType<CaramelOvenBlock.Oven>> CARAMEL_OVEN_BE = GoralkiMod.BLOCK_ENTITIES.register(
            "caramel_oven", () -> BlockEntityType.Builder.of(CaramelOvenBlock.Oven::new, CARAMEL_OVEN.get()).build(null));
    public static final RegistryObject<Block> CANDY_SPAWNER = block("candy_spawner",
            () -> new CandySpawnerBlock(props(MapColor.COLOR_PINK).strength(5.0F).requiresCorrectToolForDrops().noOcclusion()
                    .lightLevel(s -> 3).sound(SoundType.METAL)));
    public static final RegistryObject<BlockEntityType<CandySpawnerBlock.Spawner>> CANDY_SPAWNER_BE = GoralkiMod.BLOCK_ENTITIES.register(
            "candy_spawner", () -> BlockEntityType.Builder.of(CandySpawnerBlock.Spawner::new, CANDY_SPAWNER.get()).build(null));

    // ---------- laboratory ----------
    /** The floor of the test room. No creature spawns on it or walks onto it. */
    public static final RegistryObject<Block> CLEAN_TILE = block("clean_tile",
            () -> new Block(props(MapColor.QUARTZ).strength(1.5F, 6.0F).requiresCorrectToolForDrops().sound(SoundType.STONE)
                    .isValidSpawn((s, g, p, e) -> false)) {
                @Override
                public BlockPathTypes getBlockPathType(BlockState state, BlockGetter level, BlockPos pos, net.minecraft.world.entity.Mob mob) {
                    return BlockPathTypes.DAMAGE_OTHER; // mobs never choose a way over it
                }
            });

    static Block get(String name) {
        return ForgeRegistries.BLOCKS.getValue(new net.minecraft.resources.ResourceLocation(GoralkiMod.MODID, name));
    }
}
