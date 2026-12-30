package com.goralki.mod.compat;

import com.goralki.mod.GoralkiMod;
import com.goralki.mod.ShopMachineBlock;
import com.goralki.mod.VendingMachineBlock;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.BlockAccessor;
import snownee.jade.api.IBlockComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaCommonRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

/**
 * Jade support (only used when Jade is installed).
 * The vending machine shows the selected flavor. Crops (coconut, hazelnut) get Jade's built-in growth display.
 */
@WailaPlugin
public class GoralkiJadePlugin implements IWailaPlugin {

    @Override
    public void register(IWailaCommonRegistration registration) {
    }

    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerBlockComponent(VendingProvider.INSTANCE, VendingMachineBlock.class);
    }

    public enum VendingProvider implements IBlockComponentProvider {
        INSTANCE;

        @Override
        public void appendTooltip(ITooltip tooltip, BlockAccessor accessor, IPluginConfig config) {
            if (accessor.getBlock() instanceof ShopMachineBlock) return; // the shop shows its offer when clicked
            int flavor = accessor.getBlockState().getValue(VendingMachineBlock.FLAVOR);
            tooltip.add(Component.literal("Selected: " + VendingMachineBlock.FLAVOR_NAMES[flavor] + " Góralki")
                    .withStyle(ChatFormatting.GOLD));
            tooltip.add(Component.literal("Right-click with an emerald to buy")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.literal("Right-click with anything else to change the flavor")
                    .withStyle(ChatFormatting.DARK_GRAY));
        }

        @Override
        public ResourceLocation getUid() {
            return new ResourceLocation(GoralkiMod.MODID, "vending_machine");
        }
    }
}
