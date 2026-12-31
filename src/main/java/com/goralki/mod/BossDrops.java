package com.goralki.mod;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

import java.util.List;

/** What the bosses drop, for JEI: the client does not know the loot tables. A test compares it with them. */
record BossDrops(String entity, Item key, Item altar, List<Drop> drops) {
    record Drop(Item item, int min, int max, float chance) {}

    static List<BossDrops> all() {
        return List.of(
                new BossDrops("wafer_baron", DreamItems.GOLDEN_WRAPPER.get(), DreamBlocks.BARON_ALTAR.get().asItem(), List.of(
                        new Drop(DreamItems.SWEET_CORE.get(), 1, 1, 1.0F),
                        new Drop(DreamBlocks.BARON_TROPHY.get().asItem(), 1, 1, 1.0F),
                        new Drop(DreamBlocks.SUGARITE.get().asItem(), 8, 16, 1.0F),
                        new Drop(DreamItems.BARON_CROWN.get(), 1, 1, 0.25F),
                        new Drop(GoralkiMod.SUPER.get(), 1, 1, 0.25F))),
                new BossDrops("bitter_king", DreamItems.BITTER_KEY.get(), DreamBlocks.BITTER_ALTAR.get().asItem(), List.of(
                        new Drop(DreamItems.BITTER_CORE.get(), 1, 1, 1.0F),
                        new Drop(DreamBlocks.BITTER_TROPHY.get().asItem(), 1, 1, 1.0F),
                        new Drop(DreamItems.DISC_MARCH.get(), 1, 1, 1.0F),
                        new Drop(DreamItems.BITTER_SHARD.get(), 6, 12, 1.0F),
                        new Drop(Items.DIAMOND, 2, 5, 1.0F),
                        new Drop(GoralkiMod.SUPER.get(), 1, 1, 0.35F))));
    }
}
