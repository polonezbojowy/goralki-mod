package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.AABB;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;

/**
 * Path finding of guards: they walk through closed doors, open them on the way and close them behind themselves.
 * Only some of them have the keys to iron doors.
 */
public class DoorNavigation extends GroundPathNavigation {
    private final boolean ironDoors;
    private final Set<BlockPos> opened = new HashSet<>();

    public DoorNavigation(Mob mob, Level level, boolean ironDoors) {
        super(mob, level);
        this.ironDoors = ironDoors;
        nodeEvaluator.setCanPassDoors(true);
    }

    @Override
    protected PathFinder createPathFinder(int maxNodes) {
        // runs inside the constructor, when ironDoors is not set yet: the evaluator reads it later
        nodeEvaluator = new WalkNodeEvaluator() {
            @Override
            protected BlockPathTypes evaluateBlockPathType(BlockGetter getter, BlockPos pos, BlockPathTypes type) {
                if (type == BlockPathTypes.DOOR_WOOD_CLOSED || ironDoors && type == BlockPathTypes.DOOR_IRON_CLOSED) {
                    return BlockPathTypes.WALKABLE_DOOR;
                }
                return super.evaluateBlockPathType(getter, pos, type);
            }
        };
        nodeEvaluator.setCanPassDoors(true);
        return new PathFinder(nodeEvaluator, maxNodes);
    }

    @Override
    public void tick() {
        super.tick();
        Path way = path; // opening a door is a block update, and that can make the game forget the path
        if (way != null && !way.isDone()) {
            // the door the guard stands in, the next one on the way and the one after it
            open(mob.blockPosition());
            for (int i = way.getNextNodeIndex(); i < Math.min(way.getNodeCount(), way.getNextNodeIndex() + 2); i++) {
                BlockPos node = way.getNodePos(i);
                if (node.closerToCenterThan(mob.position(), 2.5D)) open(node);
            }
        }
        if (!opened.isEmpty() && mob.tickCount % 5 == 0) closeBehind();
    }

    private boolean isOurDoor(BlockState state) {
        return state.getBlock() instanceof DoorBlock && (ironDoors || state.is(BlockTags.WOODEN_DOORS));
    }

    private void open(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!isOurDoor(state) || state.getValue(DoorBlock.OPEN)) return;
        ((DoorBlock) state.getBlock()).setOpen(mob, level, state, pos, true);
        opened.add(pos.immutable());
    }

    private boolean isOnTheWay(BlockPos door) {
        if (path == null || path.isDone()) return false;
        for (int i = path.getNextNodeIndex(); i < path.getNodeCount(); i++) {
            if (path.getNodePos(i).equals(door)) return true;
        }
        return false;
    }

    /** The guard goes away: no door stays open. */
    void closeAll() {
        for (BlockPos pos : opened) {
            BlockState state = level.getBlockState(pos);
            if (isOurDoor(state) && state.getValue(DoorBlock.OPEN)) {
                ((DoorBlock) state.getBlock()).setOpen(mob, level, state, pos, false);
            }
        }
        opened.clear();
    }

    private void closeBehind() {
        for (Iterator<BlockPos> it = opened.iterator(); it.hasNext(); ) {
            BlockPos pos = it.next();
            if (isOnTheWay(pos)) continue;
            // nobody gets a door in the face
            if (!level.getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class, new AABB(pos).inflate(0.1D)).isEmpty()) continue;
            it.remove();
            BlockState state = level.getBlockState(pos);
            if (isOurDoor(state) && state.getValue(DoorBlock.OPEN)) {
                ((DoorBlock) state.getBlock()).setOpen(mob, level, state, pos, false);
            }
        }
    }
}
