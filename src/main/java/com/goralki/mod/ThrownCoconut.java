package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.network.NetworkHooks;

/** A thrown coconut: 3 hearts of damage + Slowness III for 3 s, then it lands as a block. */
public class ThrownCoconut extends ThrowableItemProjectile {

    public ThrownCoconut(EntityType<? extends ThrownCoconut> type, Level level) {
        super(type, level);
    }

    public ThrownCoconut(Level level, LivingEntity owner) {
        super(GoralkiMod.THROWN_COCONUT.get(), owner, level);
    }

    @Override
    protected Item getDefaultItem() {
        return GoralkiMod.COCONUT_ITEM.get();
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        if (level().isClientSide) return;
        Entity target = result.getEntity();
        // servers without PvP: no damage, so no slowness and no advancement either
        if (target instanceof ServerPlayer victim && getOwner() instanceof ServerPlayer shooter && shooter != victim
                && !shooter.canHarmPlayer(victim)) return;
        boolean alive = target.isAlive();
        target.hurt(damageSources().thrown(this, getOwner()), 6.0F); // 3 hearts
        if (getOwner() instanceof ServerPlayer shooter) {
            Addiction.award(shooter, "coconut_strike");
            if (alive && target instanceof LivingEntity && !target.isAlive() && target != shooter) {
                Addiction.award(shooter, "coconut_kill");
            }
        }
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3 * 20, 2)); // Slowness III, 3 s
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!level().isClientSide) {
            land(result);
            discard();
        }
    }

    /** The coconut falls to the ground and is placed as a block (or dropped if there is no room). */
    private void land(HitResult hit) {
        Level level = level();

        BlockPos pos;
        if (hit instanceof BlockHitResult b) pos = b.getBlockPos().relative(b.getDirection());
        else if (hit instanceof EntityHitResult e) pos = e.getEntity().blockPosition();
        else pos = blockPosition();

        BlockState coconut = GoralkiMod.COCONUT_BLOCK.get().defaultBlockState();
        for (int i = 0; i < 10; i++) {
            BlockState here = level.getBlockState(pos);
            boolean free = (here.isAir() || here.canBeReplaced()) && here.getFluidState().isEmpty();
            if (!free) break;
            if (coconut.canSurvive(level, pos)) {
                level.setBlock(pos, coconut, 3);
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
                return;
            }
            pos = pos.below();
        }
        spawnAtLocation(new ItemStack(GoralkiMod.COCONUT_ITEM.get()));
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
