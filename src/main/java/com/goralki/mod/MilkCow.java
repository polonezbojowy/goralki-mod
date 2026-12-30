package com.goralki.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.level.Level;

/** The cow behind every milk Góralek. */
public class MilkCow extends Cow {
    public MilkCow(EntityType<? extends MilkCow> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Cow.createAttributes().add(Attributes.MAX_HEALTH, 12.0D);
    }

    @Override
    public Cow getBreedOffspring(ServerLevel level, AgeableMob other) {
        return DreamMobs.MILK_COW.get().create(level);
    }
}
