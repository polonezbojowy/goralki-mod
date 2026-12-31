package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BaseSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.SpawnData;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A mob spawner made of sugar: works like the vanilla one. */
public class CandySpawnerBlock extends BaseEntityBlock {
    public CandySpawnerBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new Spawner(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, CandyBlocks.CANDY_SPAWNER_BE.get(), (l, pos, s, be) -> {
            if (l instanceof ServerLevel server) be.spawner.serverTick(server, pos);
            else be.spawner.clientTick(l, pos);
        });
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public int getExpDrop(BlockState state, LevelReader level, RandomSource random, BlockPos pos, int fortune, int silkTouch) {
        return silkTouch > 0 ? 0 : 15 + random.nextInt(15) + random.nextInt(15);
    }

    public static class Spawner extends BlockEntity {
        final BaseSpawner spawner = new BaseSpawner() {
            @Override
            public void broadcastEvent(Level level, BlockPos pos, int event) {
                level.blockEvent(pos, CandyBlocks.CANDY_SPAWNER.get(), event, 0);
            }

            @Override
            public void setNextSpawnData(Level level, BlockPos pos, SpawnData data) {
                super.setNextSpawnData(level, pos, data);
                if (level != null) {
                    BlockState state = level.getBlockState(pos);
                    level.sendBlockUpdated(pos, state, state, 4);
                }
            }

            @Override
            public BlockEntity getSpawnerBlockEntity() {
                return Spawner.this;
            }
        };

        public Spawner(BlockPos pos, BlockState state) {
            super(CandyBlocks.CANDY_SPAWNER_BE.get(), pos, state);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            spawner.load(level, worldPosition, tag);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            spawner.save(tag);
        }

        @Override
        public ClientboundBlockEntityDataPacket getUpdatePacket() {
            return ClientboundBlockEntityDataPacket.create(this);
        }

        @Override
        public CompoundTag getUpdateTag() {
            CompoundTag tag = saveWithoutMetadata();
            tag.remove("SpawnPotentials");
            return tag;
        }

        @Override
        public boolean triggerEvent(int event, int value) {
            return spawner.onEventTriggered(level, event) || super.triggerEvent(event, value);
        }

        @Override
        public boolean onlyOpCanSetNbt() {
            return true;
        }
    }
}
