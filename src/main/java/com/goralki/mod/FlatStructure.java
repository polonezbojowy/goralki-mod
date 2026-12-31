package com.goralki.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.JigsawPlacement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import java.util.Optional;

/** One building from a template pool, placed on the surface, but only where the ground is dry and flat enough. */
public class FlatStructure extends Structure {
    public static final DeferredRegister<StructureType<?>> TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, GoralkiMod.MODID);

    public static final Codec<FlatStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.pool),
            Codec.intRange(-64, 64).optionalFieldOf("start_y", 0).forGetter(s -> s.startY),
            Codec.intRange(1, 48).fieldOf("radius").forGetter(s -> s.radius),
            Codec.intRange(0, 64).fieldOf("max_height_difference").forGetter(s -> s.maxDifference),
            Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 1.0F).forGetter(s -> s.chance)
    ).apply(i, FlatStructure::new));

    public static final RegistryObject<StructureType<FlatStructure>> TYPE = TYPES.register("flat", () -> () -> CODEC);

    private static final int SKY = 300;

    private final Holder<StructureTemplatePool> pool;
    private final int startY; // relative to the surface, for buildings with a basement
    private final int radius;
    private final int maxDifference;
    private final float chance; // part of the suitable places that really get the building

    public FlatStructure(StructureSettings settings, Holder<StructureTemplatePool> pool, int startY, int radius, int maxDifference, float chance) {
        super(settings);
        this.pool = pool;
        this.startY = startY;
        this.radius = radius;
        this.maxDifference = maxDifference;
        this.chance = chance;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        // the middle of the building (where the entrances are) goes to the middle of the chunk, which is the place
        // that /locate and the maps show ("locate_offset" in the structure sets)
        if (chance < 1.0F && ctx.random().nextFloat() >= chance) return Optional.empty();
        int x = ctx.chunkPos().getMiddleBlockX();
        int z = ctx.chunkPos().getMiddleBlockZ();
        // The cheapest check first: /locate looks at thousands of places, and most of them have the wrong biome.
        // High in the sky there are no cave biomes, so this is always the biome of the surface, and the height of
        // the ground (which is slow to find out) is not needed.
        var biome = ctx.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(SKY),
                QuartPos.fromBlock(z), ctx.randomState().sampler());
        if (!ctx.validBiome().test(biome) || !isFlat(ctx, new BlockPos(x, 0, z))) return Optional.empty();
        Optional<GenerationStub> first = place(ctx, new BlockPos(x, startY, z));
        if (first.isEmpty()) return first;
        BlockPos middle = first.get().position();
        return place(ctx, new BlockPos(2 * x - middle.getX(), startY, 2 * z - middle.getZ()))
                // the game checks the biome at this position: the one of the surface, not the cave below
                .map(stub -> new GenerationStub(new BlockPos(x, SKY, z), stub.generator()));
    }

    private Optional<GenerationStub> place(GenerationContext ctx, BlockPos corner) {
        // a new context has a fresh random, so that both calls rotate the building in the same way
        GenerationContext fresh = new GenerationContext(ctx.registryAccess(), ctx.chunkGenerator(), ctx.biomeSource(),
                ctx.randomState(), ctx.structureTemplateManager(), ctx.seed(), ctx.chunkPos(), ctx.heightAccessor(), ctx.validBiome());
        return JigsawPlacement.addPieces(fresh, pool, Optional.empty(), 1, corner, false,
                Optional.of(Heightmap.Types.WORLD_SURFACE_WG), 80);
    }

    /** Checks 25 points around the middle of the building. */
    private boolean isFlat(GenerationContext ctx, BlockPos center) {
        int middle = height(ctx, center.getX(), center.getZ());
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int h = height(ctx, center.getX() + dx * radius / 2, center.getZ() + dz * radius / 2);
                if (h <= ctx.chunkGenerator().getSeaLevel() || Math.abs(h - middle) > maxDifference) return false;
            }
        }
        return true;
    }

    private static int height(GenerationContext ctx, int x, int z) {
        return ctx.chunkGenerator().getFirstFreeHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG,
                ctx.heightAccessor(), ctx.randomState());
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
}
