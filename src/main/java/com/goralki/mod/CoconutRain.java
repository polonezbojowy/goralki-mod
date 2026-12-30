package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

/** During rain and thunderstorms new coconuts appear on beaches (never within 30 blocks of another coconut). */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public class CoconutRain {
    private static final int ATTEMPTS_PER_PLAYER = 6;

    @SubscribeEvent
    public static void onLevelTick(TickEvent.LevelTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER) return;
        if (!(e.level instanceof ServerLevel level)) return;
        if (level.dimension() != Level.OVERWORLD || !level.isRaining()) return; // raining = rain or thunderstorm
        if (!GoralkiConfig.RAIN_SPAWN.get() || level.getGameTime() % 200L != 0L) return;

        for (ServerPlayer player : level.players()) {
            for (int i = 0; i < ATTEMPTS_PER_PLAYER; i++) {
                trySpawn(level, player);
            }
        }
    }

    private static void trySpawn(ServerLevel level, ServerPlayer player) {
        RandomSource r = level.random;
        int dx = r.nextInt(129) - 64;
        int dz = r.nextInt(129) - 64;
        if (dx * dx + dz * dz < 16 * 16) return; // not right in front of the player
        int x = player.getBlockX() + dx;
        int z = player.getBlockZ() + dz;
        if (!level.hasChunkAt(new BlockPos(x, 64, z))) return;

        // cheap checks first
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        BlockPos pos = new BlockPos(x, y, z);
        if (!level.getBlockState(pos).isAir()) return;
        if (!level.getBlockState(pos.below()).is(BlockTags.SAND)) return;
        if (!level.getBiome(pos).is(BiomeTags.IS_BEACH)) return;
        if (!level.isRainingAt(pos)) return;

        BlockState coconut = GoralkiMod.COCONUT_BLOCK.get().defaultBlockState();
        if (!coconut.canSurvive(level, pos)) return;

        // expensive check last: no other coconut within the spacing radius
        if (coconutNearby(level, pos)) return;

        level.setBlock(pos, coconut, 3);
    }

    private static boolean coconutNearby(ServerLevel level, BlockPos center) {
        int radius = GoralkiConfig.COCONUT_SPACING.get();
        Block coconut = GoralkiMod.COCONUT_BLOCK.get();
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                if (x * x + z * z > radius * radius) continue;
                m.set(center.getX() + x, center.getY(), center.getZ() + z);
                if (!level.hasChunkAt(m)) continue;
                for (int y = -8; y <= 8; y++) {
                    m.setY(center.getY() + y);
                    if (level.getBlockState(m).is(coconut)) return true;
                }
            }
        }
        return false;
    }
}
