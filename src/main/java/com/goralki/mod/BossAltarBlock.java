package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.function.Supplier;

/** Right-click with the right item to call a boss. One boss at a time. */
public class BossAltarBlock extends Block {
    private final Supplier<Item> key;
    private final Supplier<? extends EntityType<? extends DreamBoss>> boss;
    private final String hint;
    private final String wakeUp;
    private final String advancement;

    public BossAltarBlock(Properties properties, Supplier<Item> key, Supplier<? extends EntityType<? extends DreamBoss>> boss,
                          String hint, String wakeUp, String advancement) {
        super(properties);
        this.key = key;
        this.boss = boss;
        this.hint = hint;
        this.wakeUp = wakeUp;
        this.advancement = advancement;
    }

    Item key() {
        return key.get();
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) return InteractionResult.SUCCESS;
        if (!(player instanceof ServerPlayer sp) || !(level instanceof ServerLevel server)) return InteractionResult.PASS;

        ItemStack held = player.getItemInHand(hand);
        if (!held.is(key.get())) return refuse(sp, hint);
        if (level.getDifficulty() == Difficulty.PEACEFUL) return refuse(sp, "Nobody wakes up here in Peaceful.");
        if (!level.getEntitiesOfClass(DreamBoss.class, new AABB(pos).inflate(64)).isEmpty()) {
            return refuse(sp, "The fight has already begun!");
        }
        // mushrooms and candy may have grown on the altar
        for (BlockPos above : BlockPos.betweenClosed(pos.offset(-1, 1, -1), pos.offset(1, 4, 1))) {
            BlockState grown = level.getBlockState(above);
            if (grown.is(DreamBlocks.CREAM_MUSHROOM.get()) || grown.is(DreamBlocks.ROCK_CANDY_CLUSTER.get()) || grown.is(DreamBlocks.SUGAR_CRYSTAL.get())
                    || grown.is(DreamBlocks.BLUE_ROCK_CANDY.get()) || grown.is(DreamBlocks.PURPLE_ROCK_CANDY.get())) {
                level.destroyBlock(above, false);
            }
        }
        DreamBoss mob = boss.get().create(server);
        if (mob == null) return InteractionResult.PASS;
        mob.moveTo(pos.getX() + 0.5, pos.getY() + 1, pos.getZ() + 0.5, player.getYRot() + 180F, 0F);
        if (!level.noCollision(mob)) return refuse(sp, "There is not enough space above the altar.");

        if (!player.getAbilities().instabuild) held.shrink(1);
        mob.finalizeSpawn(server, server.getCurrentDifficultyAt(pos), MobSpawnType.TRIGGERED, null, null);
        mob.startFight(server, pos);
        server.addFreshEntity(mob);
        DreamSealBlock.close(server, pos);
        level.playSound(null, pos, SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5F, 1.3F);
        for (ServerPlayer near : server.getEntitiesOfClass(ServerPlayer.class, new AABB(pos).inflate(DreamBoss.ARENA))) {
            near.sendSystemMessage(Component.literal(wakeUp)
                    .withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.BOLD));
        }
        Addiction.award(sp, advancement);
        return InteractionResult.CONSUME;
    }

    private static InteractionResult refuse(ServerPlayer player, String why) {
        player.displayClientMessage(Component.literal(why), true);
        return InteractionResult.CONSUME;
    }
}
