package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Squid;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Spider;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

import java.util.List;

/** The candy cousins of the animals and monsters of the overworld. */
public final class CandyCreatures {
    private CandyCreatures() {}

    // ================= monsters
    /** A zombie of marzipan. Does not burn, it only gets a bit soft. */
    public static class MarzipanZombie extends Zombie implements DreamMob {
        public MarzipanZombie(EntityType<? extends MarzipanZombie> type, Level level) {
            super(type, level);
        }

        @Override
        protected boolean isSunSensitive() {
            return false;
        }

        @Override
        protected boolean convertsInWater() {
            return false;
        }

        @Override
        protected ItemStack getSkull() {
            return ItemStack.EMPTY;
        }
    }

    /** A skeleton of candy canes. Shoots sugar instead of arrows. */
    public static class CandySkeleton extends AbstractSkeleton implements DreamMob {
        public CandySkeleton(EntityType<? extends CandySkeleton> type, Level level) {
            super(type, level);
        }

        @Override
        protected boolean isSunBurnTick() {
            return false;
        }

        @Override
        public void performRangedAttack(LivingEntity target, float power) {
            SugarShard.shootAt(this, target, DreamItems.LOLLIPOP.get(), 4.0F);
            playSound(SoundEvents.SKELETON_SHOOT, 1.0F, 1.3F);
        }

        @Override
        protected SoundEvent getStepSound() {
            return SoundEvents.SKELETON_STEP;
        }

        @Override
        protected SoundEvent getAmbientSound() {
            return SoundEvents.SKELETON_AMBIENT;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return SoundEvents.SKELETON_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.SKELETON_DEATH;
        }
    }

    /** Bursts into an ice-cold cloud. */
    public static class MintBomber extends SugarBomber {
        public MintBomber(EntityType<? extends MintBomber> type, Level level) {
            super(type, level);
        }

        @Override
        void burst() {
            for (LivingEntity e : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(4.0D),
                    e -> !(e instanceof DreamMob) && e.canFreeze())) {
                e.setTicksFrozen(Math.max(e.getTicksFrozen(), e.getTicksRequiredToFreeze() + 160));
            }
            super.burst();
        }
    }

    /** Its bite glues the victim to the ground. */
    public static class CaramelSpider extends Spider implements DreamMob {
        public CaramelSpider(EntityType<? extends CaramelSpider> type, Level level) {
            super(type, level);
        }

        @Override
        public boolean doHurtTarget(Entity target) {
            if (!super.doHurtTarget(target)) return false;
            if (target instanceof LivingEntity living) {
                living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 3), this);
            }
            return true;
        }
    }

    /** A tall stranger of licorice. Do not look into its eyes. */
    public static class LicoriceWanderer extends EnderMan implements DreamMob {
        public LicoriceWanderer(EntityType<? extends LicoriceWanderer> type, Level level) {
            super(type, level);
        }
    }

    // ================= animals
    /** Lays mint candies. */
    public static class MarshmallowChicken extends Chicken {
        private int candyTime = 6000 + random.nextInt(6000);

        public MarshmallowChicken(EntityType<? extends MarshmallowChicken> type, Level level) {
            super(type, level);
        }

        @Override
        public void aiStep() {
            eggTime = 6000; // no eggs
            super.aiStep();
            if (level().isClientSide || !isAlive() || isBaby() || isChickenJockey() || --candyTime > 0) return;
            candyTime = 6000 + random.nextInt(6000);
            playSound(SoundEvents.CHICKEN_EGG, 1.0F, 1.0F);
            spawnAtLocation(DreamItems.MINT_CANDY.get());
        }

        @Override
        public void addAdditionalSaveData(CompoundTag tag) {
            super.addAdditionalSaveData(tag);
            tag.putInt("CandyTime", candyTime);
        }

        @Override
        public void readAdditionalSaveData(CompoundTag tag) {
            super.readAdditionalSaveData(tag);
            if (tag.contains("CandyTime")) candyTime = tag.getInt("CandyTime");
        }

        @Override
        public Chicken getBreedOffspring(ServerLevel level, AgeableMob other) {
            return DreamMobs.MARSHMALLOW_CHICKEN.get().create(level);
        }
    }

    public static class GingerbreadPig extends Pig {
        public GingerbreadPig(EntityType<? extends GingerbreadPig> type, Level level) {
            super(type, level);
        }

        @Override
        public boolean isFood(ItemStack stack) {
            return super.isFood(stack) || stack.is(DreamItems.BISCUIT.get());
        }

        @Override
        public void thunderHit(ServerLevel level, net.minecraft.world.entity.LightningBolt bolt) { // no zombified piglin here
            hurt(damageSources().lightningBolt(), 5.0F);
        }

        @Override
        public Pig getBreedOffspring(ServerLevel level, AgeableMob other) {
            return DreamMobs.GINGERBREAD_PIG.get().create(level);
        }
    }

    /** Shears give marshmallow. The cotton candy grows back by itself. */
    public static class CottonSheep extends Sheep {
        private int regrow;

        public CottonSheep(EntityType<? extends CottonSheep> type, Level level) {
            super(type, level);
        }

        private ItemStack fluff() {
            return new ItemStack(CandyBlocks.get("pink_marshmallow"), 1 + random.nextInt(3));
        }

        @Override
        public List<ItemStack> onSheared(Player player, ItemStack shears, Level level, BlockPos pos, int fortune) {
            level.playSound(null, this, SoundEvents.SHEEP_SHEAR, player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS, 1.0F, 1.0F);
            if (level.isClientSide) return List.of();
            setSheared(true);
            return List.of(fluff());
        }

        @Override
        public void shear(SoundSource source) {
            level().playSound(null, this, SoundEvents.SHEEP_SHEAR, source, 1.0F, 1.0F);
            setSheared(true);
            ItemEntity drop = spawnAtLocation(fluff(), 1.0F);
            if (drop != null) drop.setDeltaMovement(drop.getDeltaMovement().add(0, 0.1D, 0));
        }

        @Override
        protected void customServerAiStep() {
            super.customServerAiStep();
            if (!isSheared()) regrow = 0;
            else if (++regrow > 6000) setSheared(false);
        }

        @Override
        public net.minecraft.resources.ResourceLocation getDefaultLootTable() {
            return getType().getDefaultLootTable(); // no wool by color
        }

        @Override
        public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                            SpawnGroupData data, CompoundTag tag) {
            SpawnGroupData result = super.finalizeSpawn(level, difficulty, reason, data, tag);
            setColor(DyeColor.PINK);
            return result;
        }

        @Override
        public Sheep getBreedOffspring(ServerLevel level, AgeableMob other) {
            CottonSheep lamb = DreamMobs.COTTON_SHEEP.get().create(level);
            if (lamb != null) lamb.setColor(DyeColor.PINK);
            return lamb;
        }
    }

    public static class CaramelBee extends Bee {
        public CaramelBee(EntityType<? extends CaramelBee> type, Level level) {
            super(type, level);
        }

        @Override
        public Bee getBreedOffspring(ServerLevel level, AgeableMob other) {
            return DreamMobs.CARAMEL_BEE.get().create(level);
        }
    }

    // ================= in the milk
    public static class JellySquid extends Squid {
        public JellySquid(EntityType<? extends JellySquid> type, Level level) {
            super(type, level);
        }
    }

    public static class GummyFish extends AbstractSchoolingFish {
        public GummyFish(EntityType<? extends GummyFish> type, Level level) {
            super(type, level);
        }

        @Override
        protected InteractionResult mobInteract(Player player, InteractionHand hand) {
            return InteractionResult.PASS; // does not fit into a bucket
        }

        @Override
        public ItemStack getBucketItemStack() {
            return ItemStack.EMPTY;
        }

        @Override
        protected SoundEvent getFlopSound() {
            return SoundEvents.COD_FLOP;
        }

        @Override
        protected SoundEvent getHurtSound(DamageSource source) {
            return SoundEvents.COD_HURT;
        }

        @Override
        protected SoundEvent getDeathSound() {
            return SoundEvents.COD_DEATH;
        }
    }
}
