package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CraftingTableBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The crafting table of the Dream. */
public class CandyWorkbenchBlock extends CraftingTableBlock {
    public CandyWorkbenchBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MenuProvider getMenuProvider(BlockState state, Level level, BlockPos pos) {
        return new SimpleMenuProvider((id, inventory, player) ->
                new CraftingMenu(id, inventory, ContainerLevelAccess.create(level, pos)) {
                    @Override
                    public boolean stillValid(Player p) { // the normal one insists on a vanilla crafting table
                        return level.getBlockState(pos).is(CandyWorkbenchBlock.this)
                                && p.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= 64.0D;
                    }
                }, Component.translatable("container.crafting"));
    }
}
