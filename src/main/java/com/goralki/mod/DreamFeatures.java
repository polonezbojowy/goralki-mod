package com.goralki.mod;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import java.util.Map;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.function.Function;

/** World decorations of the Dream that vanilla features cannot make. */
public final class DreamFeatures {
    private DreamFeatures() {}

    public static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, GoralkiMod.MODID);

    private static RegistryObject<Feature<?>> feature(String name, Function<FeaturePlaceContext<NoneFeatureConfiguration>, Boolean> placer) {
        return FEATURES.register(name, () -> new Simple(NoneFeatureConfiguration.CODEC, placer));
    }

    public static final RegistryObject<Feature<?>> LOLLIPOP = feature("giant_lollipop", DreamFeatures::lollipop);
    public static final RegistryObject<Feature<?>> JELLY_MOUND = feature("jelly_mound", DreamFeatures::jellyMound);
    public static final RegistryObject<Feature<?>> CRYSTALS = feature("sugar_crystals",
            ctx -> crystals(ctx, DreamBlocks.SUGAR_CRYSTAL.get()));
    public static final RegistryObject<Feature<?>> ROCK_CANDY = feature("rock_candy_clusters",
            ctx -> crystals(ctx, DreamBlocks.ROCK_CANDY_CLUSTER.get()));
    public static final RegistryObject<Feature<?>> ROCK_CANDY_SPIKE = feature("rock_candy_spike", DreamFeatures::rockCandySpike);
    public static final RegistryObject<Feature<?>> ICE_CREAM_CONE = feature("ice_cream_cone", DreamFeatures::iceCreamCone);
    public static final RegistryObject<Feature<?>> HONEY_SPIRE = feature("honey_spire", DreamFeatures::honeySpire);
    public static final RegistryObject<Feature<?>> CARAMEL_PUDDLE = feature("caramel_puddle", DreamFeatures::caramelPuddle);

    /** Runs last in every biome: nothing vanilla stays in the terrain (e.g. the deep lava, which the game always adds). */
    public static final RegistryObject<Feature<?>> SWEETEN = feature("sweeten", DreamFeatures::sweeten);

    private static Map<Block, BlockState> sweet;

    private static Map<Block, BlockState> sweetBlocks() {
        if (sweet != null) return sweet;
        Map<Block, BlockState> m = new java.util.IdentityHashMap<>();
        BlockState wafer = DreamBlocks.WAFER_STONE.get().defaultBlockState(), dark = CandyBlocks.DARK_CHOCOLATE.get().defaultBlockState();
        m.put(Blocks.LAVA, CandyBlocks.MOLTEN_CARAMEL.get().defaultBlockState());
        m.put(Blocks.WATER, CandyBlocks.MILK_BLOCK.get().defaultBlockState());
        m.put(Blocks.BEDROCK, CandyBlocks.JAWBREAKER.get().defaultBlockState());
        m.put(Blocks.GRASS_BLOCK, CandyBlocks.SUGAR_GRASS_BLOCK.get().defaultBlockState());
        m.put(Blocks.DIRT, DreamBlocks.CHOCOLATE_DIRT.get().defaultBlockState());
        m.put(Blocks.GRASS, CandyBlocks.SUGAR_GRASS.get().defaultBlockState());
        m.put(Blocks.SAND, DreamBlocks.SUGAR_SAND.get().defaultBlockState());
        for (Block b : new Block[]{Blocks.STONE, Blocks.GRANITE, Blocks.DIORITE, Blocks.ANDESITE, Blocks.GRAVEL}) m.put(b, wafer);
        for (Block b : new Block[]{Blocks.DEEPSLATE, Blocks.TUFF}) m.put(b, dark);
        return sweet = m;
    }

    private static boolean sweeten(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        ChunkAccess chunk = ctx.level().getChunk(ctx.origin());
        Map<Block, BlockState> blocks = sweetBlocks();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            LevelChunkSection section = chunk.getSection(i);
            if (section.hasOnlyAir() || !section.maybeHas(state -> blocks.containsKey(state.getBlock()))) continue;
            int bottom = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int y = 0; y < 16; y++) {
                for (int z = 0; z < 16; z++) {
                    for (int x = 0; x < 16; x++) {
                        BlockState old = section.getBlockState(x, y, z);
                        BlockState next = blocks.get(old.getBlock());
                        if (next == null) continue;
                        if (old.is(Blocks.WATER)) next = next.setValue(LiquidBlock.LEVEL, old.getValue(LiquidBlock.LEVEL));
                        pos.set(chunk.getPos().getMinBlockX() + x, bottom + y, chunk.getPos().getMinBlockZ() + z);
                        ctx.level().setBlock(pos, next, 2);
                    }
                }
            }
        }
        return true;
    }

    private static class Simple extends Feature<NoneFeatureConfiguration> {
        private final Function<FeaturePlaceContext<NoneFeatureConfiguration>, Boolean> placer;

        Simple(Codec<NoneFeatureConfiguration> codec, Function<FeaturePlaceContext<NoneFeatureConfiguration>, Boolean> placer) {
            super(codec);
            this.placer = placer;
        }

        @Override
        public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
            return placer.apply(ctx);
        }
    }

    private static boolean free(WorldGenLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || (state.canBeReplaced() && state.getFluidState().isEmpty());
    }

    /** Decorations of caves must not grow in mines, vaults and other buildings (they are made of similar blocks). */
    private static boolean inBuilding(WorldGenLevel level, BlockPos pos) {
        if (!(level instanceof WorldGenRegion region)) return false;
        StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
        for (Structure structure : structures.getAllStructuresAt(pos).keySet()) {
            if (structures.getStructureWithPieceAt(pos, structure).isValid()) return true;
        }
        return false;
    }

    private static boolean isCaveStone(BlockState state) {
        return state.is(DreamBlocks.WAFER_STONE.get()) || state.is(DreamBlocks.CREAM_BLOCK.get())
                || state.is(DreamBlocks.CARAMEL_STONE.get()) || state.is(DreamBlocks.BITTER_STONE.get()) || state.is(CandyBlocks.DARK_CHOCOLATE.get());
    }

    private static boolean lollipop(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos base = ctx.origin();
        if (!Feature.isDirt(level.getBlockState(base.below())) || !free(level, base)) return false;
        int height = 5 + random.nextInt(5);
        int radius = 2 + random.nextInt(2);
        for (int y = 1; y <= height + radius * 2; y++) if (!free(level, base.above(y))) return false;

        Block candy = switch (random.nextInt(3)) {
            case 0 -> DreamBlocks.RED_LOLLIPOP.get();
            case 1 -> DreamBlocks.LIME_LOLLIPOP.get();
            default -> DreamBlocks.BLUE_LOLLIPOP.get();
        };
        BlockState stick = DreamBlocks.CANDY_STICK.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
        for (int y = 0; y < height; y++) level.setBlock(base.above(y), stick, 2);
        Direction side = random.nextBoolean() ? Direction.EAST : Direction.SOUTH;
        BlockPos middle = base.above(height + radius - 1);
        for (int a = -radius; a <= radius; a++) {
            for (int b = -radius; b <= radius; b++) {
                if (a * a + b * b > radius * radius + 1) continue;
                BlockPos pos = middle.relative(side, a).above(b);
                if (free(level, pos)) level.setBlock(pos, candy.defaultBlockState(), 2);
            }
        }
        return true;
    }

    private static boolean jellyMound(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos base = ctx.origin();
        if (!Feature.isDirt(level.getBlockState(base.below()))) return false;
        int radius = 2 + random.nextInt(3);
        BlockState jelly = DreamBlocks.JELLY_BLOCK.get().defaultBlockState();
        for (BlockPos pos : BlockPos.betweenClosed(base.offset(-radius, -2, -radius), base.offset(radius, radius, radius))) {
            double dy = (pos.getY() - base.getY()) * 1.4D;
            double d = Math.pow(pos.getX() - base.getX(), 2) + dy * dy + Math.pow(pos.getZ() - base.getZ(), 2);
            if (d <= radius * radius + 0.5D && (free(level, pos) || Feature.isDirt(level.getBlockState(pos)))) {
                level.setBlock(pos, jelly, 2);
            }
        }
        return true;
    }

    private static boolean crystals(FeaturePlaceContext<NoneFeatureConfiguration> ctx, Block block) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        int placed = 0;
        for (int i = 0; i < 48; i++) {
            BlockPos pos = ctx.origin().offset(random.nextInt(9) - 4, random.nextInt(9) - 4, random.nextInt(9) - 4);
            if (!level.isEmptyBlock(pos)) continue;
            Direction facing = Direction.getRandom(random);
            if (!isCaveStone(level.getBlockState(pos.relative(facing.getOpposite())))) continue; // not in buildings
            BlockState crystal = block.defaultBlockState()
                    .setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, facing);
            if (!crystal.canSurvive(level, pos) || inBuilding(level, pos)) continue;
            level.setBlock(pos, crystal, 2);
            placed++;
        }
        return placed > 0;
    }

    private static boolean isGround(BlockState state) {
        return Feature.isDirt(state) || state.is(DreamBlocks.VANILLA_ICE_CREAM.get()) || state.is(DreamBlocks.STRAWBERRY_ICE_CREAM.get())
                || state.is(DreamBlocks.MINT_ICE_CREAM.get()) || state.is(DreamBlocks.HONEYCOMB_STONE.get());
    }

    /** A cone stuck in the ground with one to three scoops. */
    private static boolean iceCreamCone(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos base = ctx.origin();
        if (!isGround(level.getBlockState(base.below()))) return false;
        int size = 2 + random.nextInt(2);
        int coneHeight = size * 2 + 1;
        int scoops = 1 + random.nextInt(3);
        for (int y = 1; y < coneHeight + scoops * size; y++) if (!free(level, base.above(y))) return false;
        for (int y = -1; y < coneHeight; y++) {
            disc(level, base.above(y), 0.6D + (size + 0.4D) * Math.max(0, y) / coneHeight, DreamBlocks.WAFFLE_CONE.get());
        }
        Block[] flavors = {DreamBlocks.VANILLA_ICE_CREAM.get(), DreamBlocks.STRAWBERRY_ICE_CREAM.get(), DreamBlocks.MINT_ICE_CREAM.get()};
        int first = random.nextInt(3);
        int y = coneHeight;
        for (int s = 0; s < scoops; s++) {
            double r = size + 0.6D - s * 0.7D;
            for (int dy = 0; dy <= Math.round(r * 1.5D); dy++) {
                double h = (dy - r * 0.5D) / r;
                disc(level, base.above(y + dy), r * Math.sqrt(Math.max(0, 1 - h * h)), flavors[(first + s) % 3]);
            }
            y += (int) Math.round(r * 1.2D);
        }
        return true;
    }

    private static void disc(WorldGenLevel level, BlockPos middle, double radius, Block block) {
        int r = (int) Math.ceil(radius);
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (x * x + z * z > radius * radius + 0.3D) continue;
                BlockPos pos = middle.offset(x, 0, z);
                if (free(level, pos) || isGround(level.getBlockState(pos))) level.setBlock(pos, block.defaultBlockState(), 2);
            }
        }
    }

    /** A crooked pillar of honeycomb with a bit of amber inside. */
    private static boolean honeySpire(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos base = ctx.origin();
        if (!isGround(level.getBlockState(base.below()))) return false;
        int height = 6 + random.nextInt(9);
        double radius = 1.6D + random.nextDouble() * 1.4D;
        BlockPos middle = base.below(3);
        for (int y = 0; y < height + 3; y++) {
            if (y > 3 && random.nextInt(4) == 0) middle = middle.relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
            disc(level, middle.above(y), radius * (1.0D - 0.75D * y / (height + 3)), DreamBlocks.HONEYCOMB_STONE.get());
            if (y > 1 && random.nextInt(4) == 0) {
                BlockPos ore = middle.above(y).relative(Direction.Plane.HORIZONTAL.getRandomDirection(random));
                if (level.getBlockState(ore).is(DreamBlocks.HONEYCOMB_STONE.get())) {
                    level.setBlock(ore, DreamBlocks.AMBER_ORE.get().defaultBlockState(), 2);
                }
            }
        }
        BlockPos top = middle.above(height + 3);
        if (free(level, top)) level.setBlock(top, DreamBlocks.AMBER_BLOCK.get().defaultBlockState(), 2);
        return true;
    }

    /** A slanted glowing spike on the floor or on the ceiling of a cave. */
    private static boolean rockCandySpike(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos pos = ctx.origin();
        if (!level.isEmptyBlock(pos)) return false;
        Direction grow = random.nextBoolean() ? Direction.UP : Direction.DOWN;
        for (int i = 0; i < 12 && level.isEmptyBlock(pos.relative(grow.getOpposite())); i++) pos = pos.relative(grow.getOpposite());
        if (!isCaveStone(level.getBlockState(pos.relative(grow.getOpposite()))) || inBuilding(level, pos)) return false;
        Block candy = random.nextBoolean() ? DreamBlocks.BLUE_ROCK_CANDY.get() : DreamBlocks.PURPLE_ROCK_CANDY.get();
        int length = 4 + random.nextInt(7);
        double dx = (random.nextDouble() - 0.5D) * 0.9D, dz = (random.nextDouble() - 0.5D) * 0.9D;
        for (int i = -1; i < length; i++) {
            BlockPos middle = pos.offset((int) Math.round(dx * i), grow.getStepY() * i, (int) Math.round(dz * i));
            double r = 1.5D * (1.0D - (double) i / length);
            for (int x = -1; x <= 1; x++) {
                for (int z = -1; z <= 1; z++) {
                    BlockPos p = middle.offset(x, 0, z);
                    if (x * x + z * z <= r * r && (level.isEmptyBlock(p) || isCaveStone(level.getBlockState(p))) && !inBuilding(level, p)) {
                        level.setBlock(p, candy.defaultBlockState(), 2);
                    }
                }
            }
        }
        return true;
    }

    /** A sticky puddle in the floor of a cave. */
    private static boolean caramelPuddle(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        BlockPos pos = ctx.origin();
        for (int i = 0; i < 12 && level.isEmptyBlock(pos.below()); i++) pos = pos.below();
        if (inBuilding(level, pos)) return false;
        int radius = 2 + random.nextInt(3);
        int placed = 0;
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-radius, -2, -radius), pos.offset(radius, 0, radius))) {
            int x = p.getX() - pos.getX(), z = p.getZ() - pos.getZ();
            if (x * x + z * z > radius * radius || !isCaveStone(level.getBlockState(p)) || !level.isEmptyBlock(p.above())) continue;
            level.setBlock(p.immutable(), DreamBlocks.SOFT_CARAMEL.get().defaultBlockState(), 2);
            placed++;
        }
        return placed > 0;
    }
}
