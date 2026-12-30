package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/** Maps to structures. Never call this while the world is being generated: the search would freeze the game. */
public final class DreamMaps {
    private DreamMaps() {}

    /** A map to the nearest structure of the tag goralki:(tag), or an empty stack if there is none around. */
    public static ItemStack create(ServerLevel level, BlockPos from, String tag, String nameKey) {
        TagKey<Structure> key = TagKey.create(Registries.STRUCTURE, new ResourceLocation(GoralkiMod.MODID, tag));
        BlockPos found = level.findNearestMapStructure(key, from, 100, false);
        if (found == null) return ItemStack.EMPTY;
        ItemStack map = MapItem.create(level, found.getX(), found.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(level, map);
        MapItemSavedData.addTargetDecoration(map, found, "+", MapDecoration.Type.RED_X);
        map.setHoverName(Component.translatable(nameKey));
        return map;
    }
}
