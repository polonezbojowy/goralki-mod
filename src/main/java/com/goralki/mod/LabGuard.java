package com.goralki.mod;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/**
 * Elite security of the inhabited laboratory. Hits hard, throws glass at players who keep away, calls the other
 * guards, opens every door and patches himself up when nobody hurts him for a while. The captain is even stronger.
 */
public class LabGuard extends Monster {
    private static final int REST_TICKS = 160; // 8 seconds without damage
    private int lastHurt;
    private int nextThrow;

    public LabGuard(EntityType<? extends LabGuard> type, Level level) {
        super(type, level);
        xpReward = 20;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60.0D).add(Attributes.ARMOR, 14.0D)
                .add(Attributes.ARMOR_TOUGHNESS, 4.0D).add(Attributes.ATTACK_DAMAGE, 11.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.32D).add(Attributes.KNOCKBACK_RESISTANCE, 0.5D)
                .add(Attributes.FOLLOW_RANGE, 28.0D);
    }

    public static AttributeSupplier.Builder createCaptainAttributes() {
        return createAttributes().add(Attributes.MAX_HEALTH, 120.0D).add(Attributes.ARMOR, 18.0D)
                .add(Attributes.ATTACK_DAMAGE, 15.0D).add(Attributes.KNOCKBACK_RESISTANCE, 1.0D);
    }

    public boolean isCaptain() {
        return getType() == DreamMobs.LAB_CAPTAIN.get();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, LabGuard.class).setAlertOthers());
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new DoorNavigation(this, level);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && tickCount % 5 == 0) DoorNavigation.openDoors(this);
        if (tickCount - lastHurt > REST_TICKS && tickCount % 20 == 0 && getHealth() < getMaxHealth()) heal(2.0F);
        if (target != null && target.isAlive() && tickCount >= nextThrow && distanceToSqr(target) > 25 && hasLineOfSight(target)) {
            nextThrow = tickCount + (isCaptain() ? 30 : 50);
            SugarShard.shootAt(this, target, Items.GLASS_BOTTLE, isCaptain() ? 8.0F : 6.0F);
            playSound(SoundEvents.WITCH_THROW, 1.0F, 1.1F);
            swing(net.minecraft.world.InteractionHand.MAIN_HAND);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof LabGuard) return false; // no friendly fire
        lastHurt = tickCount;
        return super.hurt(source, amount);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(isCaptain() ? Items.NETHERITE_AXE : Items.IRON_SWORD));
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        // the weapon is only for the looks: the damage comes from the attributes
        getMainHandItem().addAttributeModifier(Attributes.LUCK, new net.minecraft.world.entity.ai.attributes.AttributeModifier(
                "lab guard", 0.0D, net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation.ADDITION), EquipmentSlot.MAINHAND);
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.VINDICATOR_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.VINDICATOR_DEATH;
    }
}
