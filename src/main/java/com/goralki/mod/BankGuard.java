package com.goralki.mod;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;


import java.util.UUID;

/** Bank security: hunts the player who set off the alarm, and leaves when the robber is dead, gone or time is up. */
public class BankGuard extends Monster {
    private static final int DUTY_TICKS = 3 * 60 * 20; // 3 minutes
    private UUID robber;
    private int duty;

    public BankGuard(EntityType<? extends BankGuard> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 24.0D)
                .add(Attributes.ARMOR, 6.0D)
                .add(Attributes.ATTACK_DAMAGE, 5.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.3D)
                .add(Attributes.FOLLOW_RANGE, 80.0D) /* the way around the counter is long: up to 60 blocks */;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // a guard placed with a spawn egg has no robber to look for: it attacks any player
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true) {
            @Override
            public boolean canUse() {
                return robber == null && super.canUse();
            }
        });
    }

    /** Closed doors do not stop the guards' path finding, see DoorNavigation. */
    @Override
    protected PathNavigation createNavigation(Level level) {
        DoorNavigation navigation = new DoorNavigation(this, level, true);
        navigation.setMaxVisitedNodesMultiplier(0.5F); // the long follow range must not make every search slow
        return navigation;
    }

    boolean isHunting(Player player) {
        return player.getUUID().equals(robber);
    }

    public void hunt(ServerPlayer player) {
        robber = player.getUUID();
        duty = DUTY_TICKS;
        setPersistenceRequired();
        setTarget(player);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK)); // truncheon
        setDropChance(EquipmentSlot.MAINHAND, 0.0F);
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (robber == null || tickCount % 5 != 0) return;
        duty -= 5;
        Player player = level().getPlayerByUUID(robber);
        if (duty <= 0 || player == null || !player.isAlive() || distanceToSqr(player) > 64 * 64) {
            leave();
            return;
        }
        if (getTarget() == null && canAttack(player) && player.canBeSeenAsEnemy()) setTarget(player);
    }

    private void leave() {
        if (getNavigation() instanceof DoorNavigation doors) doors.closeAll();
        if (level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.POOF, getX(), getY(0.5D), getZ(), 12, 0.3, 0.5, 0.3, 0.02);
        }
        discard();
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (robber != null) tag.putUUID("Robber", robber);
        tag.putInt("Duty", duty);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Robber")) robber = tag.getUUID("Robber");
        duty = tag.getInt("Duty");
    }
}
