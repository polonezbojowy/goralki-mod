package com.goralki.mod;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import net.minecraftforge.registries.RegistryObject;

import java.util.Optional;

/**
 * One building from a template pool deep under the ground, with its middle in the middle of the chunk. The jigsaw
 * structures of the game start at a corner, so that the building reaches far to one side and can touch others.
 */
public class DeepStructure extends Structure {
    public static final Codec<DeepStructure> CODEC = RecordCodecBuilder.create(i -> i.group(
            settingsCodec(i),
            StructureTemplatePool.CODEC.fieldOf("start_pool").forGetter(s -> s.pool),
            Codec.INT.fieldOf("min_y").forGetter(s -> s.minY),
            Codec.INT.fieldOf("max_y").forGetter(s -> s.maxY)
    ).apply(i, DeepStructure::new));
    public static final RegistryObject<StructureType<DeepStructure>> TYPE = FlatStructure.TYPES.register("deep", () -> () -> CODEC);

    private final Holder<StructureTemplatePool> pool;
    private final int minY;
    private final int maxY;

    /** Registers the type in time. */
    static void init() {}

    public DeepStructure(StructureSettings settings, Holder<StructureTemplatePool> pool, int minY, int maxY) {
        super(settings);
        this.pool = pool;
        this.minY = minY;
        this.maxY = maxY;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        int x = ctx.chunkPos().getMiddleBlockX();
        int z = ctx.chunkPos().getMiddleBlockZ();
        int y = ctx.random().nextIntBetweenInclusive(minY, maxY);
        return FlatStructure.place(ctx, pool, new BlockPos(x, y, z), Optional.empty()).flatMap(first -> FlatStructure.place(ctx, pool,
                new BlockPos(2 * x - first.position().getX(), y, 2 * z - first.position().getZ()), Optional.empty()));
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }
}
