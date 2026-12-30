package com.goralki.mod;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.UUID;

/**
 * Wrapper armor: brand new it protects nothing, and the more worn it gets the better it protects.
 * With 1 durability point left it protects like netherite armor.
 */
public class GoralkiArmorItem extends ArmorItem {
    // one modifier id per armor slot (feet, legs, chest, head)
    private static final UUID[] IDS = {
            UUID.fromString("5b6f1a10-0001-4a11-8c01-67a1a1a1a101"),
            UUID.fromString("5b6f1a10-0002-4a11-8c01-67a1a1a1a102"),
            UUID.fromString("5b6f1a10-0003-4a11-8c01-67a1a1a1a103"),
            UUID.fromString("5b6f1a10-0004-4a11-8c01-67a1a1a1a104")
    };

    private final double netheriteArmor;

    public GoralkiArmorItem(ArmorItem.Type type, Properties properties) {
        super(GoralkiArmorMaterial.WRAPPER, type, properties);
        this.netheriteArmor = switch (type) {
            case HELMET -> 3.0;
            case CHESTPLATE -> 8.0;
            case LEGGINGS -> 6.0;
            case BOOTS -> 3.0;
        };
    }

    /** 0.0 = brand new, 1.0 = 1 durability point left. */
    private static double wear(ItemStack stack) {
        int max = stack.getMaxDamage();
        if (max <= 1) return 1.0;
        double w = (double) stack.getDamageValue() / (max - 1);
        return Math.max(0.0, Math.min(1.0, w));
    }

    // (no @Override on purpose: this is Forge's stack-aware version of getAttributeModifiers)
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(EquipmentSlot slot, ItemStack stack) {
        if (slot != getEquipmentSlot()) return ImmutableMultimap.of();
        double w = wear(stack);
        UUID id = IDS[slot.getIndex()];
        ImmutableMultimap.Builder<Attribute, AttributeModifier> b = ImmutableMultimap.builder();
        b.put(Attributes.ARMOR, new AttributeModifier(id, "Armor modifier", netheriteArmor * w, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.ARMOR_TOUGHNESS, new AttributeModifier(id, "Armor toughness", 3.0 * w, AttributeModifier.Operation.ADDITION));
        b.put(Attributes.KNOCKBACK_RESISTANCE, new AttributeModifier(id, "Armor knockback resistance", 0.1 * w, AttributeModifier.Operation.ADDITION));
        return b.build();
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.goralki.wrapper_armor.1").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.translatable("tooltip.goralki.wrapper_armor.2").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }
}
