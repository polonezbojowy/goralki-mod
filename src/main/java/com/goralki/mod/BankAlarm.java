package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Opening (or breaking) an unlooted Góralki Bank chest sets off the alarm and calls the guards. Once per chest. */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public class BankAlarm {
    private static final String BANK_LOOT = GoralkiMod.MODID + ":chests/bank";
    private static final int SIREN_TICKS = 200; // 10 seconds

    private record Siren(ServerLevel level, BlockPos pos, long end) {}
    private static final List<Siren> SIRENS = new ArrayList<>();

    @SubscribeEvent(priority = EventPriority.LOWEST) // after protection mods had a chance to cancel it
    public static void onOpen(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || player.isSpectator()) return;
        if (e.getUseBlock() == Event.Result.DENY) return;
        if (player.isSecondaryUseActive()
                && !(player.getMainHandItem().isEmpty() && player.getOffhandItem().isEmpty())) return; // places a block instead
        if (!isUnlootedBankChest(player.serverLevel(), e.getPos())) return;
        if (ChestBlock.isChestBlockedAt(player.serverLevel(), e.getPos())) return; // the lid cannot open
        trigger(player, e.getPos());
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onBreak(BlockEvent.BreakEvent e) {
        if (e.getPlayer() instanceof ServerPlayer player && isUnlootedBankChest(player.serverLevel(), e.getPos())) {
            trigger(player, e.getPos());
        }
    }

    static boolean isUnlootedBankChest(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        // the loot table is only stored until the chest is opened for the first time
        return be instanceof ChestBlockEntity && BANK_LOOT.equals(be.saveWithoutMetadata().getString("LootTable"));
    }

    static void trigger(ServerPlayer player, BlockPos chest) {
        if (!GoralkiConfig.BANK_ALARM.get()) return;
        callGuards(player, chest, "ALARM! The bank guards are coming for you!");
        Addiction.award(player, "bank_heist");
    }

    /** The siren and the guards, also when somebody hurts the dealer. */
    static void callGuards(ServerPlayer player, BlockPos from, String message) {
        if (!GoralkiConfig.BANK_ALARM.get()) return;
        ServerLevel level = player.serverLevel();
        SIRENS.add(new Siren(level, from.immutable(), level.getGameTime() + SIREN_TICKS));
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

        if (level.getDifficulty() == Difficulty.PEACEFUL || player.isCreative()) return;
        for (int i = 0; i < GoralkiConfig.BANK_GUARDS.get(); i++) spawnGuard(level, player);
    }

    private static void spawnGuard(ServerLevel level, ServerPlayer player) {
        BankGuard guard = GoralkiMod.BANK_GUARD.get().create(level);
        if (guard == null) return;
        RandomSource r = level.random;
        BlockPos fallback = null;
        BlockPos chosen = null;
        // every place around the robber in random order, so that a small room is never missed
        List<BlockPos> places = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-6, -3, -6),
                player.blockPosition().offset(6, 2, 6))) places.add(pos.immutable());
        Collections.shuffle(places, new java.util.Random(r.nextLong()));
        int paths = 0;
        for (BlockPos pos : places) {
            if (chosen != null || paths >= 40) break;
            if (pos.distSqr(player.blockPosition()) < 4) continue;
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) continue;
            guard.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, r.nextFloat() * 360F, 0F);
            if (!level.noCollision(guard)) continue;
            paths++;
            guard.setOnGround(true); // needed to be able to look for a path
            Path path = guard.getNavigation().createPath(player, 1);
            if (path != null && path.canReach()) chosen = pos;
            else fallback = pos;
        }
        if (chosen == null) chosen = fallback; // cut off from the robber
        if (chosen == null) return;
        guard.getNavigation().stop();
        guard.moveTo(chosen.getX() + 0.5, chosen.getY(), chosen.getZ() + 0.5, guard.getYRot(), 0F);
        guard.finalizeSpawn(level, level.getCurrentDifficultyAt(chosen), MobSpawnType.EVENT, null, null);
        guard.hunt(player);
        level.addFreshEntity(guard);
    }

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (SIRENS.isEmpty() || e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER) return;
        SIRENS.removeIf(s -> s.level() == e.level && e.level.getGameTime() >= s.end());
        for (Siren s : SIRENS) {
            if (s.level() != e.level || e.level.getGameTime() % 10 != 0) continue;
            float pitch = e.level.getGameTime() % 20 == 0 ? 1.6F : 1.1F;
            s.level().playSound((Player) null, s.pos(), SoundEvents.NOTE_BLOCK_BIT.value(), SoundSource.BLOCKS, 3.0F, pitch);
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent e) {
        SIRENS.clear();
    }
}
