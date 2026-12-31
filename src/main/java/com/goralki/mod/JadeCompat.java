package com.goralki.mod;

import com.mojang.authlib.GameProfile;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.IServerDataProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/** Jade support. Jade loads this class by itself and only when it is installed. It shows the growth of the crops anyway. */
@WailaPlugin
public class JadeCompat implements IWailaPlugin {
    @Override
    public void register(IWailaCommonRegistration registration) {
        registration.registerEntityDataProvider(Mobs.INSTANCE, WaferGolem.class);
        registration.registerEntityDataProvider(Mobs.INSTANCE, GoralkiDealer.class);
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(Blocks.INSTANCE, VendingMachineBlock.class); // also the shop
        registration.registerBlockComponent(Blocks.INSTANCE, GoralkiBoxBlock.class);
        registration.registerBlockComponent(Blocks.INSTANCE, DreamAltarBlock.class);
        registration.registerBlockComponent(Blocks.INSTANCE, BossAltarBlock.class);
        registration.registerBlockComponent(Blocks.INSTANCE, BitterHeartBlock.class);
        registration.registerBlockComponent(Blocks.INSTANCE, DreamSealBlock.class);
        registration.registerEntityComponent(Mobs.INSTANCE, WaferGolem.class);
        registration.registerEntityComponent(Mobs.INSTANCE, GoralkiDealer.class);
    }

    private static MutableComponent line(String key, Object... args) {
        return Component.translatable("jade.goralki." + key, args).withStyle(ChatFormatting.GRAY);
    }

    enum Blocks implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            Block block = accessor.getBlock();
            if (block instanceof ShopMachineBlock) {
                shop(tooltip, accessor);
            } else if (block instanceof VendingMachineBlock) {
                int flavor = accessor.getBlockState().getValue(VendingMachineBlock.FLAVOR);
                tooltip.add(line("offer", GoralkiMod.goralekByIndex(flavor).getDescription(), GoralkiConfig.VENDING_PRICE.get()));
                tooltip.add(line("change"));
            } else if (block instanceof GoralkiBoxBlock) {
                tooltip.add(line("box")); // the same for bombs: the * in the name is the only warning
            } else if (block instanceof DreamAltarBlock) {
                boolean dream = accessor.getLevel().dimension().equals(GoralkiMod.DREAM);
                tooltip.add(dream ? line("wake_up") : line("needs", GoralkiMod.SUPER.get().getDescription()));
            } else if (block instanceof BossAltarBlock altar) {
                tooltip.add(line("needs", altar.key().getDescription()));
            } else if (block instanceof BitterHeartBlock) {
                if (accessor.getBlockState().getValue(BitterHeartBlock.LIT)) tooltip.add(line("heart"));
            } else if (block instanceof DreamSealBlock) {
                if (!accessor.getBlockState().getValue(DreamSealBlock.OPEN)) tooltip.add(line("seal"));
            }
        }

        private static void shop(ITooltip tooltip, BlockAccessor accessor) {
            ShopMachineBlockEntity shop = ShopMachineBlock.shopAt(accessor.getLevel(), accessor.getPosition(), accessor.getBlockState());
            if (shop == null) return;
            tooltip.add(line("owner", shop.ownerName()));
            ItemStack offer = shop.shownOffer();
            tooltip.add(offer.isEmpty() ? line("sold_out") : line("offer", offer.getHoverName(), shop.price()));
        }

        @Override
        public ResourceLocation getUid() {
            return new ResourceLocation(GoralkiMod.MODID, "blocks");
        }
    }

    enum Mobs implements IEntityComponentProvider, IServerDataProvider<EntityAccessor> {
        INSTANCE;

        @Override
        public void appendServerData(CompoundTag data, EntityAccessor accessor) {
            if (accessor.getEntity() instanceof WaferGolem golem) {
                if (golem.ownerId() == null) return;
                var cache = accessor.getLevel().getServer() == null ? null : accessor.getLevel().getServer().getProfileCache();
                String name = cache == null ? "?" : cache.get(golem.ownerId()).map(GameProfile::getName).orElse("?");
                data.putString("Friend", name);
                data.putBoolean("Guarding", golem.isGuarding());
            } else if (accessor.getEntity() instanceof GoralkiDealer && accessor.getPlayer() instanceof ServerPlayer player) {
                data.putInt("Markup", Addiction.level(player) * GoralkiConfig.DEALER_MARKUP.get());
            }
        }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            CompoundTag data = accessor.getServerData();
            if (accessor.getEntity() instanceof WaferGolem) {
                if (!data.contains("Friend")) {
                    tooltip.add(line("wild"));
                    return;
                }
                tooltip.add(line("friend", data.getString("Friend")));
                tooltip.add(line(data.getBoolean("Guarding") ? "guards" : "follows"));
            } else if (data.getInt("Markup") > 0) {
                tooltip.add(line("markup", data.getInt("Markup")).withStyle(ChatFormatting.RED));
            }
        }

        @Override
        public ResourceLocation getUid() {
            return new ResourceLocation(GoralkiMod.MODID, "mobs");
        }
    }
}
