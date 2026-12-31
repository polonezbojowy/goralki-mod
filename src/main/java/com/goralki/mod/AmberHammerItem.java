package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Mines 3x3 blocks at once. Sneak to mine only one. */
public class AmberHammerItem extends PickaxeItem {
    private boolean working; // the extra blocks must not start another 3x3

    public AmberHammerItem(Tier tier, Properties properties) {
        super(tier, 4, -3.2F, properties);
    }

    @Override
    public boolean mineBlock(ItemStack stack, Level level, BlockState state, BlockPos pos, LivingEntity entity) {
        boolean result = super.mineBlock(stack, level, state, pos, entity);
        if (working || level.isClientSide || !(entity instanceof ServerPlayer player) || player.isShiftKeyDown()
                || !isCorrectToolForDrops(stack, state)) return result;
        Direction face = player.pick(player.getBlockReach() + 1, 1.0F, false) instanceof BlockHitResult hit
                ? hit.getDirection() : player.getDirection();
        float hardness = state.getDestroySpeed(level, pos);
        working = true;
        try {
            for (int a = -1; a <= 1; a++) {
                for (int b = -1; b <= 1; b++) {
                    if (a == 0 && b == 0 || stack.isEmpty()) continue;
                    BlockPos other = switch (face.getAxis()) {
                        case X -> pos.offset(0, a, b);
                        case Y -> pos.offset(a, 0, b);
                        case Z -> pos.offset(a, b, 0);
                    };
                    BlockState next = level.getBlockState(other);
                    float h = next.getDestroySpeed(level, other);
                    // no bedrock, and nothing much harder than the block the player has mined
                    if (next.isAir() || h < 0 || h > hardness + 3.0F || !isCorrectToolForDrops(stack, next)) continue;
                    player.gameMode.destroyBlock(other); // asks the protection mods, uses up the tool, gives drops
                }
            }
        } finally {
            working = false;
        }
        return result;
    }
}
