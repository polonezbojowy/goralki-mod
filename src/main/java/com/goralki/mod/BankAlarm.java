package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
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
import java.util.Comparator;
import java.util.List;

/**
 * What sets off the alarm of a Góralki Bank and calls the guards: entering the vault, opening or breaking the unlooted
 * chest, opening or breaking a Góralki box that stands in the bank, and hurting the dealer.
 */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public class BankAlarm {
    private static final String BANK_LOOT = GoralkiMod.MODID + ":chests/bank";
    private static final TagKey<Structure> BANK = TagKey.create(Registries.STRUCTURE, new ResourceLocation(GoralkiMod.MODID, "bank"));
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
        if (!(e.getPlayer() instanceof ServerPlayer player)) return;
        if (isUnlootedBankChest(player.serverLevel(), e.getPos())) trigger(player, e.getPos());
        else if (e.getState().getBlock() instanceof GoralkiBoxBlock) boxTaken(player, e.getPos());
    }

    private static final String IN_VAULT = "goralki_in_vault";
    // the inside of the vault in the building plan (bank.nbt); the height does not matter
    private static final BlockPos VAULT_FROM = new BlockPos(1, 0, 1);
    private static final BlockPos VAULT_TO = new BlockPos(3, 0, 4);

    /** The bank at this place, or null. */
    private static StructurePiece bankAt(ServerLevel level, BlockPos pos) {
        if (!level.structureManager().hasAnyStructureAt(pos)) return null;
        StructureStart start = level.structureManager().getStructureWithPieceAt(pos, BANK);
        if (!start.isValid()) return null;
        return start.getPieces().stream().filter(piece -> piece.getBoundingBox().isInside(pos)).findFirst().orElse(null);
    }

    static boolean isInVault(ServerLevel level, BlockPos pos) {
        if (!(bankAt(level, pos) instanceof PoolElementStructurePiece bank) || level.canSeeSky(pos)) return false; // not on the roof
        BlockPos a = StructureTemplate.transform(VAULT_FROM, Mirror.NONE, bank.getRotation(), BlockPos.ZERO).offset(bank.getPosition());
        BlockPos b = StructureTemplate.transform(VAULT_TO, Mirror.NONE, bank.getRotation(), BlockPos.ZERO).offset(bank.getPosition());
        return pos.getX() >= Math.min(a.getX(), b.getX()) && pos.getX() <= Math.max(a.getX(), b.getX())
                && pos.getZ() >= Math.min(a.getZ(), b.getZ()) && pos.getZ() <= Math.max(a.getZ(), b.getZ());
    }

    /** Called every 10 ticks for every player: one alarm every time somebody enters the vault. */
    static void tick(ServerPlayer player) {
        boolean inside = isInVault(player.serverLevel(), player.blockPosition());
        boolean before = player.getPersistentData().getBoolean(IN_VAULT);
        if (inside == before) return;
        if (!inside) {
            player.getPersistentData().remove(IN_VAULT);
            return;
        }
        player.getPersistentData().putBoolean(IN_VAULT, true);
        callUnlessHunted(player, player.blockPosition(), "ALARM! Somebody is in the vault!");
    }

    /** A box was opened or broken. Only the ones in a bank have an alarm. */
    static void boxTaken(ServerPlayer player, BlockPos pos) {
        if (bankAt(player.serverLevel(), pos) != null) callUnlessHunted(player, pos, "ALARM! Hands off our Góralki!");
    }

    /** No new guards as long as others are still after this player. */
    private static void callUnlessHunted(ServerPlayer player, BlockPos from, String message) {
        boolean hunted = !player.serverLevel().getEntitiesOfClass(BankGuard.class, player.getBoundingBox().inflate(48.0D),
                guard -> guard.isAlive() && guard.isHunting(player)).isEmpty();
        if (!hunted) callGuards(player, from, message);
    }

    static boolean isUnlootedBankChest(ServerLevel level, BlockPos pos) {
        BlockEntity be = level.getBlockEntity(pos);
        // the loot table is only stored until the chest is opened for the first time
        return be instanceof ChestBlockEntity && BANK_LOOT.equals(be.saveWithoutMetadata().getString("LootTable"));
    }

    static void trigger(ServerPlayer player, BlockPos chest) {
        if (!GoralkiConfig.BANK_ALARM.get()) return;
        callUnlessHunted(player, chest, "ALARM! The bank guards are coming for you!");
        Addiction.award(player, "bank_heist");
    }

    /** The siren and the guards, also when somebody hurts the dealer. */
    static void callGuards(ServerPlayer player, BlockPos from, String message) {
        if (!GoralkiConfig.BANK_ALARM.get()) return;
        ServerLevel level = player.serverLevel();
        SIRENS.add(new Siren(level, from.immutable(), level.getGameTime() + SIREN_TICKS));
        player.sendSystemMessage(Component.literal(message).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));

        if (level.getDifficulty() == Difficulty.PEACEFUL) return;
        for (int i = 0; i < GoralkiConfig.BANK_GUARDS.get(); i++) spawnGuard(level, player);
    }

    /** Nothing solid between the head of a guard on this place and the head of the robber. */
    private static boolean sees(ServerLevel level, BankGuard guard, BlockPos pos, ServerPlayer player) {
        return level.clip(new ClipContext(Vec3.atBottomCenterOf(pos).add(0, guard.getEyeHeight(), 0), player.getEyePosition(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, guard)).getType() == HitResult.Type.MISS;
    }

    private static void spawnGuard(ServerLevel level, ServerPlayer player) {
        BankGuard guard = GoralkiMod.BANK_GUARD.get().create(level);
        if (guard == null) return;
        // every free place around the robber in random order, so that a small room is never missed
        List<BlockPos> places = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(player.blockPosition().offset(-6, -3, -6),
                player.blockPosition().offset(6, 2, 6))) {
            if (pos.distSqr(player.blockPosition()) < 4) continue;
            if (!level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), net.minecraft.core.Direction.UP)) continue;
            if (level.noCollision(guard.getDimensions(guard.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)))) places.add(pos.immutable());
        }
        Collections.shuffle(places, new java.util.Random(level.random.nextLong()));
        BlockPos chosen = null;
        double best = Double.MAX_VALUE;
        for (int i = 0; i < Math.min(places.size(), 20); i++) { // looking for paths takes time
            if (i == 2) { // hard to reach, e.g. on a shelf: go on with the places that see the robber
                places.subList(i, places.size()).sort(Comparator.comparing(pos -> !sees(level, guard, pos, player)));
            }
            BlockPos pos = places.get(i);
            guard.moveTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, level.random.nextFloat() * 360F, 0F);
            guard.setOnGround(true); // needed to be able to look for a path
            Path path = guard.getNavigation().createPath(player, 1);
            if (path != null && path.canReach()) {
                chosen = pos;
                break;
            }
            // as close as possible, and not behind a wall
            BlockPos end = path == null || path.getEndNode() == null ? pos : path.getEndNode().asBlockPos();
            double score = end.distSqr(player.blockPosition()) + (sees(level, guard, end, player) ? 0.0D : 1000.0D);
            if (score < best) {
                best = score;
                chosen = pos;
            }
            if (i >= 2 && best < 12.0D) break; // next to the robber: good enough
        }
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
