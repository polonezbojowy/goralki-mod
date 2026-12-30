package com.goralki.mod;

import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.CropBlock;

/** Hazelnut crop: grows exactly like wheat (8 stages) and yields 4 hazelnuts. */
public class HazelnutCropBlock extends CropBlock {
    public HazelnutCropBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemLike getBaseSeedId() {
        return GoralkiMod.HAZELNUT.get();
    }
}
