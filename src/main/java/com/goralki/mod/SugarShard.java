package com.goralki.mod;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/** What the Candy Guards shoot and what the Baron throws (he uses whole wafers). */
public class SugarShard extends ThrowableItemProjectile {
    private float damage = 6.0F;

    public SugarShard(EntityType<? extends SugarShard> type, Level level) {
        super(type, level);
    }

    public SugarShard(Level level, LivingEntity shooter, Item look, float damage) {
        super(DreamMobs.SUGAR_SHARD.get(), shooter, level);
        setItem(new ItemStack(look));
        this.damage = damage;
    }

    /** Aims like a skeleton: a bit higher when the target is far away. */
    public static void shootAt(LivingEntity shooter, LivingEntity target, Item look, float damage) {
        SugarShard shard = new SugarShard(shooter.level(), shooter, look, damage);
        double dx = target.getX() - shooter.getX();
        double dy = target.getY(0.5D) - shard.getY();
        double dz = target.getZ() - shooter.getZ();
        shard.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.08D, dz, 1.5F, 4.0F);
        shooter.level().addFreshEntity(shard);
    }

    @Override
    protected Item getDefaultItem() {
        return DreamBlocks.SUGARITE.get();
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        // the Baron and his servants do not shoot each other
        return super.canHitEntity(entity) && !(getOwner() instanceof DreamMob && entity instanceof DreamMob);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        super.onHitEntity(hit);
        hit.getEntity().hurt(damageSources().thrown(this, getOwner()), damage);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide) {
            level().broadcastEntityEvent(this, (byte) 3);
            discard();
        }
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 3) {
            for (int i = 0; i < 8; i++) {
                level().addParticle(new ItemParticleOption(ParticleTypes.ITEM, getItem()), getX(), getY(), getZ(),
                        random.nextGaussian() * 0.08, random.nextDouble() * 0.15, random.nextGaussian() * 0.08);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putFloat("Damage", damage);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("Damage")) damage = tag.getFloat("Damage");
    }
}
