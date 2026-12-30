package com.goralki.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.BookViewScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;

/** Client-only part of the guide. */
final class GuideBookClient {
    private GuideBookClient() {}

    static void open() {
        Minecraft.getInstance().setScreen(new BookViewScreen(new BookViewScreen.BookAccess() {
            @Override
            public int getPageCount() {
                return GuideBookItem.PAGES;
            }

            @Override
            public FormattedText getPageRaw(int page) {
                return Component.translatable("guide.goralki." + page);
            }
        }));
    }
}
