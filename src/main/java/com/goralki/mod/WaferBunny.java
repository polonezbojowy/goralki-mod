package com.goralki.mod;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Rabbit;
import net.minecraft.world.level.Level;

/** A shy rabbit made of wafers. */
public class WaferBunny extends Rabbit {
    public WaferBunny(EntityType<? extends WaferBunny> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Rabbit.createAttributes().add(Attributes.MAX_HEALTH, 6.0D);
    }

    @Override
    public Rabbit getBreedOffspring(ServerLevel level, AgeableMob other) {
        return DreamMobs.WAFER_BUNNY.get().create(level);
    }
}
