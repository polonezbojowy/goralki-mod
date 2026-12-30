package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Góralki vending machine: 2 blocks tall (door height).
 * Right-click with an emerald = buy the selected flavor.
 * Right-click with anything else = cycle the selected flavor.
 */
public class VendingMachineBlock extends Block {
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    public static final IntegerProperty FLAVOR = IntegerProperty.create("flavor", 0, 3);

    private static final VoxelShape SHAPE = Block.box(1, 0, 1, 15, 16, 15);
    public static final String[] FLAVOR_NAMES = {"Milk", "Chocolate", "Nut", "Coconut"};

    public VendingMachineBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any()
                .setValue(FACING, Direction.NORTH)
                .setValue(HALF, DoubleBlockHalf.LOWER)
                .setValue(FLAVOR, 0));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, FLAVOR);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        return SHAPE;
    }

    // ---------- Double block handling (same approach as doors) ----------

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext ctx) {
        BlockPos pos = ctx.getClickedPos();
        Level level = ctx.getLevel();
        if (pos.getY() < level.getMaxBuildHeight() - 1 && level.getBlockState(pos.above()).canBeReplaced(ctx)) {
            return defaultBlockState()
                    .setValue(FACING, ctx.getHorizontalDirection().getOpposite())
                    .setValue(HALF, DoubleBlockHalf.LOWER);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, LivingEntity placer, ItemStack stack) {
        level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), 3);
    }

    @Override
    public BlockState updateShape(BlockState state, Direction facing, BlockState facingState,
                                  LevelAccessor level, BlockPos pos, BlockPos facingPos) {
        DoubleBlockHalf half = state.getValue(HALF);
        if (facing.getAxis() != Direction.Axis.Y
                || (half == DoubleBlockHalf.LOWER) != (facing == Direction.UP)
                || (facingState.is(this) && facingState.getValue(HALF) != half)) {
            return super.updateShape(state, facing, facingState, level, pos, facingPos);
        }
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public void playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (!level.isClientSide && player.isCreative() && state.getValue(HALF) == DoubleBlockHalf.UPPER) {
            BlockPos below = pos.below();
            BlockState belowState = level.getBlockState(below);
            if (belowState.is(state.getBlock()) && belowState.getValue(HALF) == DoubleBlockHalf.LOWER) {
                level.setBlock(below, Blocks.AIR.defaultBlockState(), 35);
                level.levelEvent(player, 2001, below, Block.getId(belowState));
            }
        }
        super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    // ---------- Using the machine ----------

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player,
                                 InteractionHand hand, BlockHitResult hit) {
        BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        BlockState lower = level.getBlockState(lowerPos);
        if (!lower.is(this)) return InteractionResult.PASS;

        if (level.isClientSide) return InteractionResult.SUCCESS;

        ItemStack held = player.getItemInHand(hand);
        int flavor = lower.getValue(FLAVOR);

        if (held.is(Items.EMERALD)) {
            int price = GoralkiConfig.VENDING_PRICE.get();
            if (held.getCount() < price) {
                player.displayClientMessage(Component.literal("Not enough emeralds (need " + price + ")"), true);
                return InteractionResult.CONSUME;
            }
            held.shrink(price);
            ItemStack out = new ItemStack(GoralkiMod.goralekByIndex(flavor));
            if (!player.getInventory().add(out)) player.drop(out, false);
            level.playSound(null, lowerPos, SoundEvents.DISPENSER_DISPENSE, SoundSource.BLOCKS, 1.0F, 1.0F);
            if (player instanceof ServerPlayer sp) Addiction.award(sp, "vending");
            return InteractionResult.CONSUME;
        }

        // cycle the selected flavor on both halves
        int next = (flavor + 1) % FLAVOR_NAMES.length;
        level.setBlock(lowerPos, lower.setValue(FLAVOR, next), 3);
        BlockState upper = level.getBlockState(lowerPos.above());
        if (upper.is(this)) level.setBlock(lowerPos.above(), upper.setValue(FLAVOR, next), 3);
        player.displayClientMessage(Component.literal(
                "Selected: " + FLAVOR_NAMES[next] + " Góralki (" + GoralkiConfig.VENDING_PRICE.get() + (GoralkiConfig.VENDING_PRICE.get() == 1 ? " emerald)" : " emeralds)")), true);
        return InteractionResult.CONSUME;
    }
}
