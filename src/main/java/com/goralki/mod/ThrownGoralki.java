package com.goralki.mod;

import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkHooks;

/**
 * A Góralki fired from the slingshot. A player it hits is forced to eat it,
 * unless they are crouching. Anything else it hits just drops the Góralki.
 * Explosive ones explode on contact instead.
 */
public class ThrownGoralki extends ThrowableItemProjectile {

    public ThrownGoralki(EntityType<? extends ThrownGoralki> type, Level level) {
        super(type, level);
    }

    public ThrownGoralki(Level level, LivingEntity owner, ItemStack goralki) {
        super(GoralkiMod.THROWN_GORALKI.get(), owner, level);
        setItem(goralki);
    }

    @Override
    protected Item getDefaultItem() {
        return GoralkiMod.MILK.get();
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (level().isClientSide) return;

        // servers without PvP: other players are safe, the Góralek just drops
        if (result instanceof EntityHitResult hit && hit.getEntity() instanceof ServerPlayer target
                && getOwner() instanceof ServerPlayer shooter && shooter != target && !shooter.canHarmPlayer(target)) {
            spawnAtLocation(getItem().copy());
            discard();
            return;
        }

        // Explosive Góralki explode on contact with anything
        if (getItem().getItem() instanceof ExplosiveGoralkiItem) {
            if (result instanceof EntityHitResult eh && eh.getEntity() instanceof ServerPlayer target
                    && getOwner() instanceof ServerPlayer shooter && shooter != target) {
                Addiction.award(shooter, "explosive_shot");
            }
            Vec3 at = result.getLocation();
            level().explode(getOwner(), at.x, at.y, at.z,
                    ExplosiveGoralkiItem.explosionPower(), ExplosiveGoralkiItem.explosionInteraction());
            discard();
            return;
        }

        boolean eaten = false;
        if (result instanceof EntityHitResult hit
                && hit.getEntity() instanceof ServerPlayer player
                && !player.isShiftKeyDown()) {            // crouching players are safe
            ItemStack copy = getItem().copy();
            copy.setCount(1);
            if (copy.getItem() instanceof GoralkiItem goralki) {
                goralki.finishUsingItem(copy, level(), player); // forced to eat it
                eaten = true;
                if (getOwner() instanceof ServerPlayer shooter && shooter != player) {
                    Addiction.award(shooter, "forced_feeding");
                }
            }
        }
        if (!eaten && result instanceof EntityHitResult dodge
                && dodge.getEntity() instanceof ServerPlayer dodger && dodger.isShiftKeyDown() && getOwner() != dodger) {
            Addiction.award(dodger, "sneak_dodge"); // crouching saved them
        }
        if (!eaten) {
            spawnAtLocation(getItem().copy());              // not eaten: the Góralki drops
        }
        discard();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
