package com.goralki.mod;

import net.minecraft.server.level.ServerPlayer;

/** Ends the long immunity that a Detox gives. Does not touch any other effect. */
public class AntiDetoxItem extends DetoxItem {
    public AntiDetoxItem(Properties properties) {
        super(properties);
    }

    @Override
    protected void drink(ServerPlayer player) {
        Addiction.antiDetox(player);
    }
}
