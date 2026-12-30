package com.goralki.mod;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.level.Level;

/** Explodes into a cloud of sugar. It never breaks blocks, but the cloud slows down. */
public class SugarBomber extends Creeper implements DreamMob {
    public SugarBomber(EntityType<? extends SugarBomber> type, Level level) {
        super(type, level);
    }

    @Override
    public void tick() {
        // one tick before the normal creeper explosion, which would break blocks
        if (!level().isClientSide && isAlive() && getSwellDir() > 0 && getSwelling(1.0F) > 1.0F) {
            burst();
            return;
        }
        super.tick();
    }

    void burst() {
        dead = true;
        level().explode(this, getX(), getY(), getZ(), isPowered() ? 5.0F : 2.5F, Level.ExplosionInteraction.NONE);
        AreaEffectCloud cloud = new AreaEffectCloud(level(), getX(), getY(), getZ());
        cloud.setRadius(3.0F);
        cloud.setRadiusOnUse(-0.25F);
        cloud.setWaitTime(5);
        cloud.setDuration(120);
        cloud.setRadiusPerTick(-cloud.getRadius() / cloud.getDuration());
        cloud.setFixedColor(0xFFF4FA);
        cloud.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1));
        level().addFreshEntity(cloud);
        discard();
    }
}
