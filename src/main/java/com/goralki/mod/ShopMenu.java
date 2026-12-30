package com.goralki.mod;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The owner's menu of a shop machine: 9 stock slots, price buttons and a collect button. */
public class ShopMenu extends AbstractContainerMenu {
    /** Price change of buttons 0-3; button 4 collects the emeralds. */
    public static final int[] PRICE_STEPS = {-10, -1, 1, 10};
    public static final int COLLECT = 4;

    private final Container stock;
    private final ContainerData data;
    private final ShopMachineBlockEntity shop; // null on the client

    public ShopMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(ShopMachineBlockEntity.SLOTS), new SimpleContainerData(2), null);
    }

    public ShopMenu(int id, Inventory inventory, Container stock, ContainerData data, ShopMachineBlockEntity shop) {
        super(GoralkiMod.SHOP_MENU.get(), id);
        this.stock = stock;
        this.data = data;
        this.shop = shop;
        for (int i = 0; i < 9; i++) {
            addSlot(new Slot(stock, i, 8 + (i % 3) * 18, 18 + (i / 3) * 18) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof GoralkiItem; // explosive ones too...
                }
            });
        }
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        addDataSlots(data);
    }

    public int price() {
        return data.get(0);
    }

    public int earnings() {
        return data.get(1);
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (shop == null || !stillValid(player)) return false;
        if (button >= 0 && button < PRICE_STEPS.length) shop.changePrice(PRICE_STEPS[button]);
        else if (button == COLLECT) shop.collect(player);
        else return false;
        return true;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        boolean moved = index < 9 ? moveItemStackTo(stack, 9, slots.size(), true) : moveItemStackTo(stack, 0, 9, false);
        if (!moved) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stock.stillValid(player);
    }
}
