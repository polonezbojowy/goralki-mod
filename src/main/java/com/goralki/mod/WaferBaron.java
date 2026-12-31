package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** The Wafer Baron, the boss of the Cathedral. Three phases, see fight(). */
public class WaferBaron extends DreamBoss {
    private static final int SHIELD_TICKS = 200; // the shield falls after 10 s even if the servants still live

    private int shield;

    public WaferBaron(EntityType<? extends WaferBaron> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PINK);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 600.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.ATTACK_DAMAGE, 14.0D).add(Attributes.ARMOR, 14.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected double baseHealth() {
        return GoralkiConfig.BOSS_HEALTH.get();
    }

    @Override
    protected double baseDamage() {
        return 14.0D;
    }

    @Override
    protected float power() {
        return GoralkiConfig.BOSS_DAMAGE.get() / 100.0F;
    }

    @Override
    protected Item summonItem() {
        return DreamItems.GOLDEN_WRAPPER.get();
    }

    @Override
    protected String lastWords() {
        return "I DONT WANNA END THIS DREAM";
    }

    public boolean isShielded() {
        return shield > 0;
    }

    @Override
    protected void always(ServerLevel level) {
        tickShield(level);
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target, int phase) {
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(phase == 1 ? 0.27D : phase == 2 ? 0.33D : 0.37D);

        // every phase: throws wafers at players who keep away
        if (fightTicks % (phase == 3 ? 30 : 45) == 0 && distanceToSqr(target) > 16 && hasLineOfSight(target)) {
            for (int i = 0; i < phase; i++) SugarShard.shootAt(this, target, GoralkiMod.WAFER.get(), 6.0F * power());
            playSound(SoundEvents.WITCH_THROW, 1.5F, 0.6F);
        }
        if (phase == 1 && fightTicks % 200 == 140) quake(level);
        if (phase == 3 && fightTicks % 260 == 40) waferStorm(level);
        if (phase == 1 && fightTicks % 400 == 200) {
            summon(level, DreamMobs.JELLY_BLOB.get(), 2);
        }
        if (phase >= 2) {
            if (fightTicks % (phase == 3 ? 100 : 140) == 0) charge(target);
            if (fightTicks % 160 == 100) quake(level);
            if (fightTicks % 120 == 60) dropWafers(level, target);
        }
        if (phase == 3 && fightTicks % 300 == 150) {
            summon(level, DreamMobs.SUGAR_BOMBER.get(), 2);
            if (livingMinions(level) > 0) {
                shield = SHIELD_TICKS;
                setGlowingTag(true);
                playSound(SoundEvents.BEACON_ACTIVATE, 2.0F, 1.4F);
            }
        }
    }

    /** Whole wafers fly in every direction. Low enough to hit, slow enough to dodge. */
    private void waferStorm(ServerLevel level) {
        for (int i = 0; i < 20; i++) {
            double a = Math.PI * 2 * i / 20;
            SugarShard shard = new SugarShard(level, this, GoralkiMod.WAFER.get(), 7.0F * power());
            shard.setPos(getX(), getY() + 1.2D, getZ());
            shard.shoot(Math.cos(a), 0.06D, Math.sin(a), 0.9F, 0.0F);
            level.addFreshEntity(shard);
        }
        playSound(SoundEvents.EVOKER_CAST_SPELL, 2.0F, 0.7F);
    }

    private void tickShield(ServerLevel level) {
        if (shield <= 0) return;
        shield--;
        if (tickCount % 5 == 0) {
            level.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5D), getZ(), 6, 0.9, 1.3, 0.9, 0.01);
        }
        if (shield == 0 || livingMinions(level) == 0) {
            shield = 0;
            setGlowingTag(false);
            playSound(SoundEvents.BEACON_DEACTIVATE, 2.0F, 1.4F);
        }
    }

    /** Sugar rush: a leap towards the target. */
    private void charge(LivingEntity target) {
        Vec3 dir = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
        if (dir.lengthSqr() < 4 || !onGround()) return;
        dir = dir.normalize().scale(1.3D);
        setDeltaMovement(dir.x, 0.35D, dir.z);
        hasImpulse = true;
        playSound(SoundEvents.RAVAGER_ROAR, 1.5F, 1.4F);
    }

    /** Cream quake: hurts and slows everybody on the ground within 8 blocks. */
    private void quake(ServerLevel level) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(8.0D, 2.0D, 8.0D),
                e -> !(e instanceof DreamMob) && e.onGround() && distanceToSqr(e) <= 64.0D)) {
            e.hurt(damageSources().mobAttack(this), 8.0F * power());
            // also right after another hit, when the damage itself does not count
            if (e.canBeSeenAsEnemy()) e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 1), this);
        }
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, DreamBlocks.WAFER_BRICKS.get().defaultBlockState()),
                getX(), getY() + 0.2D, getZ(), 150, 4.0, 0.1, 4.0, 0.1);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 0.7F);
    }

    /** Wafer blocks fall around the target. They break when they land. */
    private void dropWafers(ServerLevel level, LivingEntity target) {
        for (int i = 0; i < 5; i++) {
            BlockPos ground = target.blockPosition().offset(i == 0 ? 0 : random.nextInt(7) - 3, 0,
                    i == 0 ? 0 : random.nextInt(7) - 3);
            BlockPos top = ground;
            while (top.getY() < ground.getY() + 9 && level.isEmptyBlock(top.above())) top = top.above();
            if (top.getY() < ground.getY() + 4 || !level.isEmptyBlock(top)) continue; // no room to fall
            FallingBlockEntity block = FallingBlockEntity.fall(level, top, DreamBlocks.WAFER_STONE.get().defaultBlockState());
            block.disableDrop(); // neither places a block nor drops an item
            block.setHurtsEntities(1.5F * power(), 10);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (isShielded() && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            if (!level().isClientSide) playSound(SoundEvents.SHIELD_BLOCK, 1.0F, 1.2F);
            return false;
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void awardWinner(ServerPlayer player, boolean deathless, boolean alone) {
        Addiction.award(player, "baron_down");
        if (deathless) Addiction.award(player, "baron_deathless");
        if (alone) Addiction.award(player, "baron_solo");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PIGLIN_BRUTE_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PIGLIN_BRUTE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WITHER_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Shield", shield);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        shield = tag.getInt("Shield");
    }
}
