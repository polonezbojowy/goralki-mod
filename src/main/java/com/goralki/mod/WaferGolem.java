package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.ResetUniversalAngerTargetGoal;
import net.minecraft.world.entity.animal.IronGolem;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.UUID;

/**
 * Slow and very tough. Leaves everybody alone until somebody hits it. A wafer repairs it.
 * A Góralek (one in three) makes it a friend: it follows its owner, or guards a place and the shops of its owner.
 */
public class WaferGolem extends IronGolem {
    private static final int GUARD_RANGE = 16;
    private UUID owner;
    private BlockPos guarding; // null: follows the owner

    public WaferGolem(EntityType<? extends WaferGolem> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80.0D).add(Attributes.MOVEMENT_SPEED, 0.25D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0D).add(Attributes.ATTACK_DAMAGE, 10.0D);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(2, new FollowGoal());
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 0.9D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.7D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 6.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::isAngryAt));
        // only tame golems look for trouble (creepers would blow up what they guard)
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, Mob.class, 10, true, false,
                e -> isTame() && e instanceof Enemy && !(e instanceof Creeper)));
        targetSelector.addGoal(4, new ResetUniversalAngerTargetGoal<>(this, false));
    }

    // ---------- the owner ----------

    public boolean isTame() {
        return owner != null;
    }

    public boolean isOwnedBy(LivingEntity entity) {
        return owner != null && owner.equals(entity.getUUID());
    }

    UUID ownerId() {
        return owner;
    }

    boolean isGuarding() {
        return guarding != null;
    }

    public boolean isFollowing(LivingEntity entity) {
        return isOwnedBy(entity) && guarding == null;
    }

    private Player owner() {
        return owner == null ? null : level().getPlayerByUUID(owner);
    }

    void tame(Player player) {
        owner = player.getUUID();
        guarding = null;
        clearRestriction();
        stopBeingAngry();
        setTarget(null);
        setPersistenceRequired();
        if (player instanceof ServerPlayer sp) Addiction.award(sp, "tame_golem");
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        if (isOwnedBy(target)) return false;
        if (owner != null && target instanceof WaferGolem other && owner.equals(other.owner)) return false;
        return super.canAttack(target);
    }

    @Override
    public void setTarget(LivingEntity target) {
        super.setTarget(target != null && !canAttack(target) ? null : target);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount % 10 != 0 || getTarget() != null) return;
        Player player = owner();
        if (player == null || distanceToSqr(player) > 24 * 24) return;
        // helps the owner: whoever hurt them, or whom they hit, in the last 5 seconds
        LivingEntity enemy = player.getLastHurtByMob();
        if (enemy == null || player.tickCount - player.getLastHurtByMobTimestamp() > 100) {
            enemy = player.tickCount - player.getLastHurtMobTimestamp() <= 100 ? player.getLastHurtMob() : null;
        }
        if (enemy != null && enemy != this && enemy.isAlive() && canAttack(enemy)) setTarget(enemy);
    }

    /** Somebody tries to break a shop: the golems of the shop owner around it get angry. */
    public static void defendShop(ServerPlayer thief, BlockPos shop, UUID shopOwner) {
        if (thief.isCreative() || shopOwner == null) return;
        for (WaferGolem golem : thief.serverLevel().getEntitiesOfClass(WaferGolem.class, new AABB(shop).inflate(24.0D))) {
            if (shopOwner.equals(golem.owner) && golem.canAttack(thief)) golem.setTarget(thief);
        }
    }

    @Override
    protected InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        boolean client = level().isClientSide;
        if (stack.is(GoralkiMod.WAFER.get()) && getHealth() < getMaxHealth()) {
            heal(20.0F);
            playSound(SoundEvents.IRON_GOLEM_REPAIR, 1.0F, 1.2F);
            if (!player.getAbilities().instabuild) stack.shrink(1);
            return InteractionResult.sidedSuccess(client);
        }
        if (stack.getItem() instanceof GoralkiItem && !(stack.getItem() instanceof ExplosiveGoralkiItem)) {
            if (client) return InteractionResult.CONSUME;
            if (isTame()) {
                tell(player, isOwnedBy(player) ? "It is already your friend." : "It already has a friend.");
                return InteractionResult.CONSUME;
            }
            if (!player.getAbilities().instabuild) stack.shrink(1);
            playSound(SoundEvents.GENERIC_EAT, 1.0F, 0.6F);
            boolean friend = random.nextInt(3) == 0;
            if (friend) {
                tame(player);
                tell(player, "The golem is your friend now. Right-click it with an empty hand to make it guard a place.");
            }
            ((ServerLevel) level()).sendParticles(friend ? ParticleTypes.HEART : ParticleTypes.SMOKE,
                    getX(), getY(0.9D), getZ(), 10, 0.6, 0.4, 0.6, 0.02);
            return InteractionResult.CONSUME;
        }
        if (stack.isEmpty() && hand == InteractionHand.MAIN_HAND && isTame()) {
            if (client) return InteractionResult.SUCCESS;
            if (!isOwnedBy(player)) return InteractionResult.PASS;
            if (guarding == null) {
                guard(blockPosition());
                tell(player, "The golem guards this place.");
            } else {
                guarding = null;
                clearRestriction();
                tell(player, "The golem follows you.");
            }
            setTarget(null);
            getNavigation().stop();
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    private void guard(BlockPos pos) {
        guarding = pos.immutable();
        restrictTo(guarding, GUARD_RANGE);
    }

    private static void tell(Player player, String text) {
        player.displayClientMessage(Component.literal(text), true);
    }

    /** Moves the golems that follow the player to the place where the player has just arrived. */
    static void bringAlong(ServerPlayer player, java.util.List<WaferGolem> golems) {
        for (WaferGolem golem : golems) {
            Vec3 spot = golem.freeSpotNear(player);
            golem.teleportTo(player.serverLevel(), spot.x, spot.y, spot.z, java.util.Set.of(), golem.getYRot(), golem.getXRot());
        }
    }

    static java.util.List<WaferGolem> followers(ServerPlayer player) {
        return player.serverLevel().getEntitiesOfClass(WaferGolem.class, player.getBoundingBox().inflate(12.0D),
                g -> g.isAlive() && g.isFollowing(player));
    }

    private Vec3 freeSpotNear(Player player) {
        BlockPos middle = player.blockPosition();
        for (int r = 1; r <= 5; r++) {
            for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-r, -1, -r), middle.offset(r, 1, r))) {
                Vec3 spot = Vec3.atBottomCenterOf(pos);
                BlockPos below = pos.below();
                if (player.level().getBlockState(below).isFaceSturdy(player.level(), below, Direction.UP)
                        && player.level().getFluidState(pos).isEmpty()
                        && player.level().noCollision(getDimensions(getPose()).makeBoundingBox(spot))) return spot;
            }
        }
        return player.position();
    }

    private class FollowGoal extends Goal {
        private int repath;

        FollowGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            Player player = guarding == null ? owner() : null;
            return player != null && !player.isSpectator() && distanceToSqr(player) > 36;
        }

        @Override
        public boolean canContinueToUse() {
            Player player = guarding == null ? owner() : null;
            return player != null && !player.isSpectator() && distanceToSqr(player) > 12;
        }

        @Override
        public void start() {
            repath = 0;
        }

        @Override
        public void stop() {
            getNavigation().stop();
        }

        @Override
        public void tick() {
            Player player = owner();
            if (player == null) return;
            getLookControl().setLookAt(player, 10.0F, getMaxHeadXRot());
            if (--repath > 0) return;
            repath = adjustedTickDelay(10);
            if (distanceToSqr(player) > 20 * 20 && player.onGround()) {
                Vec3 spot = freeSpotNear(player);
                moveTo(spot.x, spot.y, spot.z, getYRot(), getXRot());
                getNavigation().stop();
            } else {
                getNavigation().moveTo(player, 1.2D);
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (owner != null) tag.putUUID("Owner", owner);
        if (guarding != null) tag.putLong("Guarding", guarding.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        guarding = null;
        if (tag.contains("Guarding")) guard(BlockPos.of(tag.getLong("Guarding")));
    }
}
