package com.goralki.mod;

import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** Hops around and splits like a slime, but drops jelly. */
public class JellyBlob extends Slime implements DreamMob {
    public JellyBlob(EntityType<? extends JellyBlob> type, Level level) {
        super(type, level);
    }

    @Override
    protected ParticleOptions getParticleType() {
        return new ItemParticleOption(ParticleTypes.ITEM, new ItemStack(DreamItems.JELLY.get()));
    }

    /** Slimes hurt by touching, with or without a target. The crown stops that too. */
    @Override
    public void playerTouch(Player player) {
        if (!BaronCrown.keepsAway(this, player)) super.playerTouch(player);
    }
}
