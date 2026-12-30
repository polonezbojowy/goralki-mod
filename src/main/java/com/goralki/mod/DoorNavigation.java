package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;

/** Path finding of guards: closed doors (iron ones too) do not stop them, they have the keys. */
public class DoorNavigation extends GroundPathNavigation {
    public DoorNavigation(Mob mob, Level level) {
        super(mob, level);
    }

    @Override
    protected PathFinder createPathFinder(int maxNodes) {
        nodeEvaluator = new WalkNodeEvaluator() {
            @Override
            protected BlockPathTypes evaluateBlockPathType(BlockGetter getter, BlockPos pos, BlockPathTypes type) {
                if (type == BlockPathTypes.DOOR_IRON_CLOSED || type == BlockPathTypes.DOOR_WOOD_CLOSED) {
                    return BlockPathTypes.WALKABLE_DOOR;
                }
                return super.evaluateBlockPathType(getter, pos, type);
            }
        };
        nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator, maxNodes);
    }

    /** Opens the doors next to a guard. */
    public static void openDoors(Mob mob) {
        BlockPos at = mob.blockPosition();
        for (BlockPos pos : BlockPos.betweenClosed(at.offset(-1, 0, -1), at.offset(1, 0, 1))) {
            BlockState state = mob.level().getBlockState(pos);
            if (state.getBlock() instanceof DoorBlock door && !state.getValue(DoorBlock.OPEN)) {
                door.setOpen(mob, mob.level(), state, pos.immutable(), true);
            }
        }
    }
}
