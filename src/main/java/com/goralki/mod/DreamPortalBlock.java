package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * The surface of a Dream Portal. The frame is made of Chocolate Bricks (inside 2x3 up to 12x12, corners do not
 * matter) and lit with a Supercharged Góralki. Players who stand in it for 3 seconds fall asleep or wake up.
 */
public class DreamPortalBlock extends Block {
    /** The direction in which the portal is wide. */
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_SHAPE = Block.box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape Z_SHAPE = Block.box(6, 0, 0, 10, 16, 16);
    private static final int MAX = 12;
    private static final int TICKS = 60;

    private record Stay(long lastTick, int ticks) {}
    private static final Map<UUID, Stay> STAYS = new HashMap<>();

    public DreamPortalBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X));
    }

    // ---------- the frame ----------

    /** The empty inside of a complete frame: lower corner, width and height. */
    private record Inside(BlockPos corner, Direction side, int width, int height) {
        boolean isFilled(LevelAccessor level) {
            for (int w = 0; w < width; w++) {
                for (int h = 0; h < height; h++) {
                    if (!(level.getBlockState(corner.relative(side, w).above(h)).getBlock() instanceof DreamPortalBlock)) return false;
                }
            }
            return true;
        }
    }

    private static boolean isFrame(BlockGetter level, BlockPos pos) {
        return level.getBlockState(pos).is(DreamBlocks.CHOCOLATE_BRICKS.get());
    }

    private static boolean isInside(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getBlock() instanceof DreamPortalBlock;
    }

    private static Optional<Inside> findInside(BlockGetter level, BlockPos pos, Direction.Axis axis) {
        if (!isInside(level, pos)) return Optional.empty();
        Direction side = axis == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
        BlockPos corner = pos;
        for (int i = 0; i < MAX && isInside(level, corner.below()); i++) corner = corner.below();
        for (int i = 0; i < MAX && isInside(level, corner.relative(side, -1)); i++) corner = corner.relative(side, -1);

        int width = 0;
        while (width <= MAX && isInside(level, corner.relative(side, width))) width++;
        int height = 0;
        while (height <= MAX && isInside(level, corner.above(height))) height++;
        if (width < 2 || width > MAX || height < 3 || height > MAX) return Optional.empty();

        for (int w = 0; w < width; w++) {
            if (!isFrame(level, corner.relative(side, w).below())) return Optional.empty();
            if (!isFrame(level, corner.relative(side, w).above(height))) return Optional.empty();
            for (int h = 0; h < height; h++) {
                if (!isInside(level, corner.relative(side, w).above(h))) return Optional.empty();
            }
        }
        for (int h = 0; h < height; h++) {
            if (!isFrame(level, corner.relative(side, -1).above(h))) return Optional.empty();
            if (!isFrame(level, corner.relative(side, width).above(h))) return Optional.empty();
        }
        return Optional.of(new Inside(corner, side, width, height));
    }

    /** Fills the frame around this place. Returns false if there is no complete frame. */
    public static boolean light(Level level, BlockPos pos) {
        for (Direction.Axis axis : new Direction.Axis[]{Direction.Axis.X, Direction.Axis.Z}) {
            Optional<Inside> found = findInside(level, pos, axis);
            if (found.isEmpty() || found.get().isFilled(level)) continue;
            Inside in = found.get();
            BlockState portal = DreamBlocks.DREAM_PORTAL.get().defaultBlockState().setValue(AXIS, axis);
            for (int w = 0; w < in.width(); w++) {
                for (int h = 0; h < in.height(); h++) {
                    level.setBlock(in.corner().relative(in.side(), w).above(h), portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                }
            }
            level.playSound(null, pos, SoundEvents.END_PORTAL_SPAWN, SoundSource.BLOCKS, 0.7F, 1.5F);
            return true;
        }
        return false;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction direction, BlockState neighbor, LevelAccessor level,
                                  BlockPos pos, BlockPos neighborPos) {
        Direction.Axis axis = state.getValue(AXIS);
        boolean across = direction.getAxis().isHorizontal() && direction.getAxis() != axis;
        if (across || neighbor.is(this)) return state;
        return findInside(level, pos, axis).filter(in -> in.isFilled(level)).isPresent() ? state : Blocks.AIR.defaultBlockState();
    }

    // ---------- travelling ----------

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!(entity instanceof ServerPlayer player) || player.isPassenger() || player.isVehicle() || !player.isAlive()) return;
        if (player.isOnPortalCooldown()) { // has just arrived: has to step out first
            player.setPortalCooldown();
            return;
        }
        long now = level.getGameTime();
        Stay stay = STAYS.get(player.getUUID());
        if (stay != null && stay.lastTick() == now) return; // the player touches several portal blocks
        int ticks = stay != null && now - stay.lastTick() <= 2 ? stay.ticks() + 1 : 1;
        if (ticks < (player.isCreative() ? 2 : TICKS)) {
            STAYS.put(player.getUUID(), new Stay(now, ticks));
            if (ticks == 2) player.playNotifySound(SoundEvents.PORTAL_TRIGGER, SoundSource.BLOCKS, 0.4F, 1.4F);
            return;
        }
        STAYS.remove(player.getUUID());
        player.setPortalCooldown();
        if (DreamTravel.isInDream(player)) DreamTravel.leave(player);
        else DreamTravel.enterFromPortal(player);
        player.setPortalCooldown();
    }

    // ---------- looks ----------

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        level.addParticle(random.nextInt(3) == 0 ? ParticleTypes.END_ROD : ParticleTypes.CHERRY_LEAVES,
                pos.getX() + random.nextDouble(), pos.getY() + random.nextDouble(), pos.getZ() + random.nextDouble(),
                (random.nextDouble() - 0.5) * 0.05, 0.01, (random.nextDouble() - 0.5) * 0.05);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_SHAPE : Z_SHAPE;
    }

    @Override
    public ItemStack getCloneItemStack(BlockGetter level, BlockPos pos, BlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        boolean turn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;
        return !turn ? state : state.setValue(AXIS, state.getValue(AXIS) == Direction.Axis.X ? Direction.Axis.Z : Direction.Axis.X);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }
}
