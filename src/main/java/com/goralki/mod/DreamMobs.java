package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.RegistryObject;

/** The creatures of the Dream: types, eggs, attributes and spawn rules. */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class DreamMobs {
    private DreamMobs() {}

    public static void init() {}

    private static <T extends Mob> RegistryObject<EntityType<T>> mob(String name, EntityType.EntityFactory<T> factory,
                                                                     MobCategory category, float width, float height,
                                                                     int range, int eggColor, int eggSpots) {
        RegistryObject<EntityType<T>> type = GoralkiMod.ENTITIES.register(name,
                () -> EntityType.Builder.of(factory, category).sized(width, height).clientTrackingRange(range).build(name));
        RegistryObject<Item> egg = GoralkiMod.ITEMS.register(name + "_spawn_egg",
                () -> new ForgeSpawnEggItem(type, eggColor, eggSpots, new Item.Properties()));
        DreamBlocks.TAB_ITEMS.add(egg);
        return type;
    }

    public static final RegistryObject<EntityType<WaferBunny>> WAFER_BUNNY = mob("wafer_bunny", WaferBunny::new,
            MobCategory.CREATURE, 0.4F, 0.5F, 8, 0xE8C27A, 0xA8733A);
    public static final RegistryObject<EntityType<MilkCow>> MILK_COW = mob("milk_cow", MilkCow::new,
            MobCategory.CREATURE, 0.9F, 1.4F, 10, 0xFFFFFF, 0x8FC4F0);
    public static final RegistryObject<EntityType<JellyBlob>> JELLY_BLOB = mob("jelly_blob", JellyBlob::new,
            MobCategory.MONSTER, 2.04F, 2.04F, 10, 0xE8407A, 0xFFB0D0);
    public static final RegistryObject<EntityType<WaferGolem>> WAFER_GOLEM = mob("wafer_golem", WaferGolem::new,
            MobCategory.CREATURE, 1.4F, 2.7F, 10, 0xD9A957, 0x6B4423);
    public static final RegistryObject<EntityType<SugarBomber>> SUGAR_BOMBER = mob("sugar_bomber", SugarBomber::new,
            MobCategory.MONSTER, 0.6F, 1.7F, 8, 0xF7F2F5, 0xF06CA0);
    public static final RegistryObject<EntityType<ChocolateMoth>> CHOCOLATE_MOTH = mob("chocolate_moth", ChocolateMoth::new,
            MobCategory.MONSTER, 0.9F, 0.5F, 8, 0x4A2A18, 0xD9A066);
    public static final RegistryObject<EntityType<CandyGuard>> CANDY_GUARD = mob("candy_guard", CandyGuard::new,
            MobCategory.MONSTER, 0.6F, 1.95F, 8, 0xFF7DB0, 0xFFFFFF);
    public static final RegistryObject<EntityType<MiniBaron>> MINI_BARON = mob("mini_baron", MiniBaron::new,
            MobCategory.MONSTER, 0.9F, 1.9F, 8, 0xC62828, 0xF2C230);
    public static final RegistryObject<EntityType<WaferBaron>> WAFER_BARON = mob("wafer_baron", WaferBaron::new,
            MobCategory.MONSTER, 1.5F, 3.1F, 10, 0xB01E1E, 0xFFF3D0);

    public static final RegistryObject<EntityType<CocoaCrawler>> COCOA_CRAWLER = mob("cocoa_crawler", CocoaCrawler::new,
            MobCategory.MONSTER, 1.4F, 0.9F, 8, 0x3A2012, 0xC81F3A);
    public static final RegistryObject<EntityType<BitterKnight>> BITTER_KNIGHT = mob("bitter_knight", BitterKnight::new,
            MobCategory.MONSTER, 0.6F, 1.95F, 8, 0x1E120C, 0x9A6B3A);
    public static final RegistryObject<EntityType<BitterKing>> BITTER_KING = mob("bitter_king", BitterKing::new,
            MobCategory.MONSTER, 1.6F, 3.1F, 10, 0x120A06, 0xE0302A);

    public static final RegistryObject<EntityType<LabGuard>> LAB_GUARD = mob("lab_guard", LabGuard::new,
            MobCategory.MONSTER, 0.6F, 1.95F, 8, 0xE8EEF2, 0x2E6FB0);
    public static final RegistryObject<EntityType<LabGuard>> LAB_CAPTAIN = mob("lab_captain", LabGuard::new,
            MobCategory.MONSTER, 0.7F, 2.1F, 8, 0x1C2430, 0xC62828);
    public static final RegistryObject<EntityType<JellyFolk>> JELLY_FOLK = mob("jelly_folk", JellyFolk::new,
            MobCategory.MISC, 0.5F, 1.5F, 10, 0xFF8FC0, 0x8FE0A0);

    public static final RegistryObject<EntityType<SugarShard>> SUGAR_SHARD = GoralkiMod.ENTITIES.register("sugar_shard",
            () -> EntityType.Builder.<SugarShard>of(SugarShard::new, MobCategory.MISC)
                    .sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10).build("sugar_shard"));

    @SubscribeEvent
    public static void attributes(EntityAttributeCreationEvent e) {
        e.put(WAFER_BUNNY.get(), WaferBunny.createAttributes().build());
        e.put(MILK_COW.get(), MilkCow.createAttributes().build());
        e.put(JELLY_BLOB.get(), Monster.createMonsterAttributes().build());
        e.put(WAFER_GOLEM.get(), WaferGolem.createAttributes().build());
        e.put(SUGAR_BOMBER.get(), Creeper.createAttributes().build());
        e.put(CHOCOLATE_MOTH.get(), ChocolateMoth.createAttributes().build());
        e.put(CANDY_GUARD.get(), CandyGuard.createAttributes().build());
        e.put(MINI_BARON.get(), MiniBaron.createAttributes().build());
        e.put(WAFER_BARON.get(), WaferBaron.createAttributes().build());
        e.put(COCOA_CRAWLER.get(), CocoaCrawler.createAttributes().build());
        e.put(BITTER_KNIGHT.get(), BitterKnight.createAttributes().build());
        e.put(BITTER_KING.get(), BitterKing.createAttributes().build());
        e.put(LAB_GUARD.get(), LabGuard.createAttributes().build());
        e.put(LAB_CAPTAIN.get(), LabGuard.createCaptainAttributes().build());
        e.put(JELLY_FOLK.get(), JellyFolk.createAttributes().build());
    }

    @SubscribeEvent
    public static void spawnRules(SpawnPlacementRegisterEvent e) {
        for (RegistryObject<? extends EntityType<? extends Mob>> t : java.util.List.of(WAFER_BUNNY, MILK_COW, WAFER_GOLEM)) {
            ground(e, t.get(), DreamMobs::peacefulSpawn);
        }
        for (RegistryObject<? extends EntityType<? extends Mob>> t
                : java.util.List.of(JELLY_BLOB, SUGAR_BOMBER, CANDY_GUARD, MINI_BARON, WAFER_BARON,
                COCOA_CRAWLER, BITTER_KNIGHT, BITTER_KING, LAB_GUARD, LAB_CAPTAIN)) {
            ground(e, t.get(), DreamMobs::hostileSpawn);
        }
        e.register(CHOCOLATE_MOTH.get(), SpawnPlacements.Type.NO_RESTRICTIONS, Heightmap.Types.MOTION_BLOCKING,
                (type, level, reason, pos, random) -> hostileSpawn(type, level, reason, pos, random)
                        && (reason == MobSpawnType.SPAWNER || level.canSeeSky(pos) && fewMoths(level, pos)),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    /** They can appear above water, where nothing else can: without a limit the night sky fills up with them. */
    private static boolean fewMoths(ServerLevelAccessor level, BlockPos pos) {
        return level.getEntitiesOfClass(ChocolateMoth.class, new AABB(pos).inflate(96.0D)).size() < 4;
    }

    private static <T extends Mob> void ground(SpawnPlacementRegisterEvent e, EntityType<T> type,
                                               SpawnPlacements.SpawnPredicate<Mob> rule) {
        e.register(type, SpawnPlacements.Type.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                (t, level, reason, pos, random) -> rule.test(null, level, reason, pos, random),
                SpawnPlacementRegisterEvent.Operation.REPLACE);
    }

    private static boolean peacefulSpawn(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason,
                                         BlockPos pos, RandomSource random) {
        BlockState below = level.getBlockState(pos.below());
        return (below.is(BlockTags.DIRT) || below.is(BlockTags.SAND) || below.is(DreamBlocks.CARAMEL_STONE.get())
                || below.is(DreamBlocks.VANILLA_ICE_CREAM.get()) || below.is(DreamBlocks.STRAWBERRY_ICE_CREAM.get())
                || below.is(DreamBlocks.MINT_ICE_CREAM.get()) || below.is(DreamBlocks.HONEYCOMB_STONE.get()))
                && level.getRawBrightness(pos, 0) > 8;
    }

    private static boolean hostileSpawn(EntityType<?> type, ServerLevelAccessor level, MobSpawnType reason,
                                        BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL
                && (reason == MobSpawnType.SPAWNER || Monster.isDarkEnoughToSpawn(level, pos, random));
    }
}
