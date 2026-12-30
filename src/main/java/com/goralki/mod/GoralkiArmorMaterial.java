package com.goralki.mod;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.crafting.Ingredient;

/** Wrapper armor: very fragile (150 durability); the real protection is computed from the wear (see GoralkiArmorItem). */
public enum GoralkiArmorMaterial implements ArmorMaterial {
    WRAPPER;

    @Override
    public int getDurabilityForType(ArmorItem.Type type) {
        return 150;
    }

    @Override
    public int getDefenseForType(ArmorItem.Type type) {
        return 0; // dynamic, see GoralkiArmorItem
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public SoundEvent getEquipSound() {
        return SoundEvents.ARMOR_EQUIP_LEATHER;
    }

    @Override
    public Ingredient getRepairIngredient() {
        return Ingredient.of(GoralkiMod.WRAPPER.get());
    }

    @Override
    public String getName() {
        return GoralkiMod.MODID + ":wrapper"; // textures/models/armor/wrapper_layer_1.png / _2.png
    }

    @Override
    public float getToughness() {
        return 0.0F;
    }

    @Override
    public float getKnockbackResistance() {
        return 0.0F;
    }
}
