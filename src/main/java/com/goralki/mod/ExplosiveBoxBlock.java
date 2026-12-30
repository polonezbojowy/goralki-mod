package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;

import java.util.function.Supplier;

/** Góralki bomb: looks exactly like a normal box, but explodes when somebody opens it. */
public class ExplosiveBoxBlock extends GoralkiBoxBlock {
    public ExplosiveBoxBlock(Properties properties, Supplier<Item> content) {
        super(properties, content);
    }

    @Override
    protected void open(ServerLevel level, BlockPos pos, ServerPlayer player) {
        player.sendSystemMessage(Component.literal("That Box Was... Really Explosive.").withStyle(ChatFormatting.GOLD));
        Addiction.award(player, "box_bomb");
        level.explode(null, pos.getX() + 0.5, pos.getY() + 0.2, pos.getZ() + 0.5,
                GoralkiConfig.EXPLOSIVE_BOX_POWER.get().floatValue(), ExplosiveGoralkiItem.explosionInteraction());
    }
}
