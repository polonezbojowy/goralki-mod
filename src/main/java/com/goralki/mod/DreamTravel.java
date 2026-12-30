package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;

import java.util.Optional;

/** Travelling between the overworld and the Góralki Dream dimension. */
public final class DreamTravel {
    private DreamTravel() {}

    /** Remembers where the arrival altar stands, so that the platform is built only once. */
    private static class Arrival extends SavedData {
        private static final String NAME = "goralki_dream_arrival";
        private BlockPos altar;

        static Arrival load(CompoundTag tag) {
            Arrival a = new Arrival();
            if (tag.contains("Altar")) a.altar = BlockPos.of(tag.getLong("Altar"));
            return a;
        }

        @Override
        public CompoundTag save(CompoundTag tag) {
            if (altar != null) tag.putLong("Altar", altar.asLong());
            return tag;
        }
    }

    public static boolean isInDream(Player p) {
        return p.level().dimension().equals(GoralkiMod.DREAM);
    }

    private static final String PORTAL = "goralki_dream_portal";
    private static final String PORTAL_DIM = "goralki_dream_portal_dim";

    /** Like enter(), but the player will wake up in this portal again and not in bed. */
    public static boolean enterFromPortal(ServerPlayer p) {
        long pos = p.blockPosition().asLong();
        String dimension = p.level().dimension().location().toString();
        if (!enter(p)) return false;
        p.getPersistentData().putLong(PORTAL, pos);
        p.getPersistentData().putString(PORTAL_DIM, dimension);
        return true;
    }

    /** Falls asleep into the Dream. Returns false if the player stays where they are. */
    public static boolean enter(ServerPlayer p) {
        if (isInDream(p)) {
            p.sendSystemMessage(Component.literal("You are already dreaming."));
            return false;
        }
        ServerLevel dream = p.server.getLevel(GoralkiMod.DREAM);
        if (dream == null || !GoralkiConfig.DREAM_ENABLED.get()) {
            p.sendSystemMessage(Component.literal("The Dream is not available in this world."));
            return false;
        }
        p.getPersistentData().remove(PORTAL);
        Vec3 spot = arrivalSpot(dream, p);
        java.util.List<WaferGolem> golems = WaferGolem.followers(p);
        p.teleportTo(dream, spot.x, spot.y, spot.z, p.getYRot(), p.getXRot());
        WaferGolem.bringAlong(p, golems);
        p.fallDistance = 0;
        p.displayClientMessage(Component.literal("You drift into the Dream..."), true);
        BlockPos altar = arrivalAltar(dream);
        if (altar != null) {
            p.sendSystemMessage(Component.literal("The altar that wakes you up stands at "
                    + altar.getX() + " " + altar.getY() + " " + altar.getZ() + ". You can also craft another one here.")
                    .withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE));
        }
        Addiction.award(p, "enter_dream");
        return true;
    }

    /** Where the way back is, or null if nobody has been in the Dream yet. */
    static BlockPos arrivalAltar(ServerLevel dream) {
        return dream.getDataStorage().computeIfAbsent(Arrival::load, Arrival::new, Arrival.NAME).altar;
    }

    private static Vec3 arrivalSpot(ServerLevel dream, ServerPlayer p) {
        Arrival data = dream.getDataStorage().computeIfAbsent(Arrival::load, Arrival::new, Arrival.NAME);
        if (data.altar == null) {
            data.altar = findArrivalPlace(dream);
            data.setDirty();
            buildPlatform(dream, data.altar);
        }
        BlockPos altar = data.altar;
        // somebody took the altar away: put it back, or nobody could wake up
        if (!dream.getBlockState(altar).is(DreamBlocks.DREAM_ALTAR.get())) {
            dream.setBlock(altar, DreamBlocks.DREAM_ALTAR.get().defaultBlockState(), 3);
        }
        Vec3 spot = freeSpot(dream, altar, p);
        if (spot == null) { // the place is completely built over
            buildPlatform(dream, altar);
            spot = new Vec3(altar.getX() + 0.5, altar.getY(), altar.getZ() + 2.5);
        }
        return spot;
    }

    /** Close to the middle of the world, on dry land and away from structures (the platform must not cut into them). */
    private static BlockPos findArrivalPlace(ServerLevel dream) {
        BlockPos fallback = null;
        for (int i = 0; i < 24; i++) {
            int x = 8 + (i % 5) * 48, z = 8 + (i / 5) * 48;
            dream.getChunk(x >> 4, z >> 4); // the height is only known once the chunk is generated
            int ground = dream.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos pos = new BlockPos(x, Math.max(ground, dream.getSeaLevel() + 1), z);
            boolean structure = false;
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    structure |= !dream.structureManager().startsForStructure(
                            new ChunkPos((x >> 4) + dx, (z >> 4) + dz), s -> true).isEmpty();
                }
            }
            if (structure) continue;
            if (dream.getFluidState(pos.below()).isEmpty()) return pos;
            if (fallback == null) fallback = pos;
        }
        return fallback != null ? fallback : new BlockPos(8, dream.getMaxBuildHeight() - 40, 8);
    }

    private static Vec3 freeSpot(ServerLevel level, BlockPos altar, ServerPlayer p) {
        for (int r = 2; r >= 1; r--) {
            for (BlockPos pos : BlockPos.betweenClosed(altar.offset(-r, 0, -r), altar.offset(r, 0, r))) {
                if (Math.max(Math.abs(pos.getX() - altar.getX()), Math.abs(pos.getZ() - altar.getZ())) != r) continue;
                if (isFree(level, pos, p)) return Vec3.atBottomCenterOf(pos);
            }
        }
        return isFree(level, altar.above(), p) ? Vec3.atBottomCenterOf(altar.above()) : null;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos, ServerPlayer p) {
        BlockPos below = pos.below();
        return level.getBlockState(below).isFaceSturdy(level, below, net.minecraft.core.Direction.UP)
                && level.getFluidState(pos).isEmpty()
                && level.noCollision(p.getDimensions(p.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(pos)));
    }

    /** 5x5 platform, 4 blocks of free space above it, return altar in the middle. */
    private static void buildPlatform(ServerLevel dream, BlockPos center) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                dream.setBlock(center.offset(dx, -1, dz), DreamBlocks.WAFER_BRICKS.get().defaultBlockState(), 3);
                for (int dy = 0; dy <= 3; dy++) {
                    dream.setBlock(center.offset(dx, dy, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        dream.setBlock(center, DreamBlocks.DREAM_ALTAR.get().defaultBlockState(), 3);
    }

    /** Wakes up in the portal the player came through. Returns false if there is none or it is gone. */
    private static boolean leaveThroughPortal(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (!data.contains(PORTAL)) return false;
        BlockPos pos = BlockPos.of(data.getLong(PORTAL));
        ResourceLocation dimension = ResourceLocation.tryParse(data.getString(PORTAL_DIM));
        data.remove(PORTAL);
        data.remove(PORTAL_DIM);
        ServerLevel level = dimension == null ? null : p.server.getLevel(ResourceKey.create(Registries.DIMENSION, dimension));
        if (level == null || !(level.getBlockState(pos).getBlock() instanceof DreamPortalBlock)) return false;
        p.setPortalCooldown(); // stands in the portal: do not go back at once
        p.teleportTo(level, pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, p.getYRot(), p.getXRot());
        p.setPortalCooldown();
        p.fallDistance = 0;
        p.displayClientMessage(Component.literal("You wake up."), true);
        return true;
    }

    /** Wakes up in the portal the player came through, in bed, or at the world spawn if there is neither. */
    public static void leave(ServerPlayer p) {
        if (!isInDream(p)) {
            p.sendSystemMessage(Component.literal("You are not dreaming."));
            return;
        }
        java.util.List<WaferGolem> golems = WaferGolem.followers(p);
        wakeUp(p);
        WaferGolem.bringAlong(p, golems);
    }

    private static void wakeUp(ServerPlayer p) {
        if (leaveThroughPortal(p)) return;
        ServerLevel level = p.server.getLevel(p.getRespawnDimension());
        Vec3 spot = null;
        if (level != null && p.getRespawnPosition() != null) {
            Optional<Vec3> bed = Player.findRespawnPositionAndUseSpawnBlock(level, p.getRespawnPosition(),
                    p.getRespawnAngle(), p.isRespawnForced(), true); // true: does not use up a respawn anchor charge
            spot = bed.orElse(null);
        }
        if (spot == null) {
            level = p.server.overworld();
            BlockPos spawn = level.getSharedSpawnPos();
            level.getChunk(spawn); // the height is only known in a loaded chunk
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, spawn.getX(), spawn.getZ());
            spot = new Vec3(spawn.getX() + 0.5, y, spawn.getZ() + 0.5);
            // there may be leaves above the ground: up to the first place with enough room
            while (spot.y < level.getMaxBuildHeight()
                    && !level.noCollision(p.getDimensions(p.getPose()).makeBoundingBox(spot))) spot = spot.add(0, 1, 0);
        }
        p.teleportTo(level, spot.x, spot.y, spot.z, p.getYRot(), p.getXRot());
        p.fallDistance = 0;
        p.displayClientMessage(Component.literal("You wake up."), true);
    }
}
