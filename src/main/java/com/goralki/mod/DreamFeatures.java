package com.goralki.mod;

import com.mojang.serialization.Codec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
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
    public static final RegistryObject<Feature<?>> CRYSTALS = feature("sugar_crystals", DreamFeatures::crystals);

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

    private static boolean isCaveStone(BlockState state) {
        return state.is(DreamBlocks.WAFER_STONE.get()) || state.is(DreamBlocks.CREAM_BLOCK.get())
                || state.is(DreamBlocks.BITTER_STONE.get()) || state.is(net.minecraft.world.level.block.Blocks.DEEPSLATE);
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

    private static boolean crystals(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource random = ctx.random();
        int placed = 0;
        for (int i = 0; i < 48; i++) {
            BlockPos pos = ctx.origin().offset(random.nextInt(9) - 4, random.nextInt(9) - 4, random.nextInt(9) - 4);
            if (!level.isEmptyBlock(pos)) continue;
            Direction facing = Direction.getRandom(random);
            if (!isCaveStone(level.getBlockState(pos.relative(facing.getOpposite())))) continue; // not in buildings
            BlockState crystal = DreamBlocks.SUGAR_CRYSTAL.get().defaultBlockState()
                    .setValue(net.minecraft.world.level.block.AmethystClusterBlock.FACING, facing);
            if (!crystal.canSurvive(level, pos)) continue;
            level.setBlock(pos, crystal, 2);
            placed++;
        }
        return placed > 0;
    }
}
