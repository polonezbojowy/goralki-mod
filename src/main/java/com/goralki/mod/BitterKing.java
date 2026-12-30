package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.projectile.EvokerFangs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The Bitter King, the boss of the Bitter Vault. The burning hearts of the vault protect him, so the players
 * have to put them out first. They light up again in every phase.
 */
public class BitterKing extends DreamBoss {
    private static final int HEART_RANGE = 22;
    private static final float HEART_ARMOR = 0.2F; // part of the damage that gets through while a heart burns
    private static final int BURROW_TICKS = 30;

    private BlockPos home;
    private List<BlockPos> hearts;   // looked up once after loading
    private int burningHearts;
    private int lastPhase = 1;
    private int burrow;              // > 0: under the floor
    private Vec3 exit = Vec3.ZERO;   // where he comes back up

    public BitterKing(EntityType<? extends BitterKing> type, Level level) {
        super(type, level, BossEvent.BossBarColor.RED);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 450.0D).add(Attributes.MOVEMENT_SPEED, 0.24D)
                .add(Attributes.ATTACK_DAMAGE, 12.0D).add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.FOLLOW_RANGE, 40.0D);
    }

    @Override
    protected double baseHealth() {
        return GoralkiConfig.KING_HEALTH.get();
    }

    @Override
    protected double baseDamage() {
        return 12.0D;
    }

    @Override
    protected float power() {
        return GoralkiConfig.KING_DAMAGE.get() / 100.0F;
    }

    @Override
    protected Item summonItem() {
        return DreamItems.BITTER_KEY.get();
    }

    @Override
    protected String lastWords() {
        return "ALL SWEETNESS ENDS";
    }

    @Override
    public void startFight(ServerLevel level, BlockPos altar) {
        super.startFight(level, altar);
        home = altar.immutable();
        lightHearts(level);
    }

    public int burningHearts() {
        return burningHearts;
    }

    public boolean isBurrowed() {
        return burrow > 0;
    }

    // ---------- the hearts ----------

    private void findHearts(ServerLevel level) {
        hearts = new ArrayList<>();
        BlockPos middle = home != null ? home : blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-HEART_RANGE, -4, -HEART_RANGE),
                middle.offset(HEART_RANGE, 14, HEART_RANGE))) {
            if (level.getBlockState(pos).getBlock() instanceof BitterHeartBlock) hearts.add(pos.immutable());
        }
    }

    private void lightHearts(ServerLevel level) {
        if (hearts == null) findHearts(level);
        for (BlockPos pos : hearts) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof BitterHeartBlock) {
                level.setBlock(pos, state.setValue(BitterHeartBlock.LIT, true), 3);
            }
        }
        countHearts(level);
        if (burningHearts == 0) return;
        playSound(SoundEvents.BLAZE_SHOOT, 2.0F, 0.6F);
        for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(ARENA))) {
            p.displayClientMessage(Component.literal("The Bitter Hearts protect him. Put them out!"), true);
        }
    }

    private void countHearts(ServerLevel level) {
        if (hearts == null) findHearts(level);
        burningHearts = 0;
        for (BlockPos pos : hearts) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof BitterHeartBlock) || !state.getValue(BitterHeartBlock.LIT)) continue;
            burningHearts++;
            // a dotted line from the heart to the king
            Vec3 from = Vec3.atCenterOf(pos);
            Vec3 step = position().add(0, 1.8D, 0).subtract(from).scale(1.0D / 12);
            for (int i = 1; i < 12; i++) {
                level.sendParticles(ParticleTypes.FLAME, from.x + step.x * i, from.y + step.y * i, from.z + step.z * i, 1, 0, 0, 0, 0);
            }
        }
    }

    // ---------- the fight ----------

    @Override
    protected void always(ServerLevel level) {
        if (tickCount % 10 == 0) countHearts(level);
        if (burrow > 0) tickBurrow(level);
        if (phase() > lastPhase) {
            lastPhase = phase();
            lightHearts(level);
        }
    }

    @Override
    protected void fight(ServerLevel level, LivingEntity target, int phase) {
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(phase == 1 ? 0.24D : phase == 2 ? 0.28D : 0.32D);
        if (burrow > 0) return;

        // every phase: spikes out of the floor
        if (fightTicks % (phase == 3 ? 60 : 90) == 0) {
            if (distanceToSqr(target) < 16) spikeRing(level);
            else spikeLine(level, target);
        }
        if (fightTicks % 400 == 150) {
            summon(level, phase == 1 ? DreamMobs.COCOA_CRAWLER.get() : DreamMobs.BITTER_KNIGHT.get(), 2);
        }
        if (phase >= 2 && fightTicks % 220 == 200) startBurrow(level, target);
        if (phase == 3 && fightTicks % 300 == 100) {
            for (ServerPlayer p : level.getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(ARENA))) {
                p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 120, 0), this);
            }
            playSound(SoundEvents.WARDEN_ROAR, 1.5F, 1.3F);
        }
    }

    private void spike(ServerLevel level, double x, double z, float angle, int delay) {
        BlockPos pos = BlockPos.containing(x, getY() + 1, z);
        for (int i = 0; i < 4; i++, pos = pos.below()) {
            if (level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()
                    && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) {
                level.addFreshEntity(new EvokerFangs(level, x, pos.getY(), z, angle, delay, this));
                return;
            }
        }
    }

    private void spikeLine(ServerLevel level, LivingEntity target) {
        float angle = (float) Math.atan2(target.getZ() - getZ(), target.getX() - getX());
        for (int row = -1; row <= 1; row++) {
            float a = angle + row * 0.18F;
            for (int i = 1; i <= 14; i++) {
                spike(level, getX() + Math.cos(a) * 1.4D * i, getZ() + Math.sin(a) * 1.4D * i, a, 6 + i);
            }
        }
    }

    private void spikeRing(ServerLevel level) {
        for (int ring = 0; ring < 3; ring++) {
            int count = 7 + ring * 5;
            for (int i = 0; i < count; i++) {
                float a = i * ((float) Math.PI * 2 / count) + ring * 0.3F;
                double r = 2.0D + ring * 1.5D;
                spike(level, getX() + Math.cos(a) * r, getZ() + Math.sin(a) * r, a, 8 + ring * 6);
            }
        }
    }

    /** Sinks into the floor and comes up under the place where the target stood. */
    private void startBurrow(ServerLevel level, LivingEntity target) {
        Vec3 spot = new Vec3(target.getX(), getY(), target.getZ());
        if (!onGround() || !level.noCollision(this, getDimensions(getPose()).makeBoundingBox(spot).deflate(0.05D))
                || !level.getBlockState(BlockPos.containing(spot).below()).isFaceSturdy(level,
                BlockPos.containing(spot).below(), net.minecraft.core.Direction.UP)) return;
        exit = spot;
        burrow = BURROW_TICKS;
        setInvisible(true);
        dust(level, position());
        playSound(SoundEvents.WARDEN_DIG, 2.0F, 1.0F);
    }

    private void tickBurrow(ServerLevel level) {
        getNavigation().stop();
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (burrow % 5 == 0) dust(level, exit); // shows where to get away from
        if (--burrow > 0) return;
        teleportTo(exit.x, exit.y, exit.z);
        setInvisible(false);
        dust(level, exit);
        playSound(SoundEvents.GENERIC_EXPLODE, 1.5F, 0.6F);
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.0D, 1.0D, 3.0D),
                e -> !(e instanceof DreamMob))) {
            if (e.hurt(damageSources().mobAttack(this), 14.0F * power())) {
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.7D, 0));
                e.hurtMarked = true;
            }
        }
    }

    private static void dust(ServerLevel level, Vec3 at) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, DreamBlocks.BITTER_STONE.get().defaultBlockState()),
                at.x, at.y + 0.2D, at.z, 60, 1.2, 0.2, 1.2, 0.1);
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return burrow <= 0 && super.doHurtTarget(target);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount);
        if (burrow > 0) return false;
        if (burningHearts > 0) {
            if (!level().isClientSide) playSound(SoundEvents.ANVIL_LAND, 0.4F, 1.6F);
            return super.hurt(source, Math.min(amount, 25.0F) * HEART_ARMOR);
        }
        return super.hurt(source, amount);
    }

    @Override
    protected void awardWinner(ServerPlayer player, boolean deathless, boolean alone) {
        Addiction.award(player, "king_down");
        if (deathless) Addiction.award(player, "king_deathless");
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.RAVAGER_AMBIENT;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RAVAGER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WARDEN_DEATH;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (home != null) tag.putLong("Home", home.asLong());
        tag.putInt("LastPhase", lastPhase);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        home = tag.contains("Home") ? BlockPos.of(tag.getLong("Home")) : null;
        hearts = null;
        lastPhase = Math.max(1, tag.getInt("LastPhase"));
        burrow = 0; // saved under the floor: he is simply back
        setInvisible(false);
    }
}
