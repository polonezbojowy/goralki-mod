package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.Containers;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Stock, price, earnings and owner of a shop machine (stored in the lower half). */
public class ShopMachineBlockEntity extends BlockEntity implements MenuProvider {
    public static final int SLOTS = 9;
    public static final int MAX_PRICE = 64;
    public static final int MAX_EARNINGS = 576; // 9 stacks of emeralds, then the machine is full

    private UUID owner;
    private String ownerName = "";
    private int price = 1;
    private int earnings;
    private ItemStack selected = ItemStack.EMPTY;
    private boolean loading;

    /** What each customer was last shown ("item @ price"), so nobody pays a price they have not seen. */
    private final Map<UUID, String> quotes = new HashMap<>();

    final SimpleContainer stock = new SimpleContainer(SLOTS) {
        @Override
        public void setChanged() {
            super.setChanged();
            if (!loading) ShopMachineBlockEntity.this.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return !isRemoved() && canManage(player)
                    && player.distanceToSqr(worldPosition.getX() + 0.5, worldPosition.getY() + 1.0, worldPosition.getZ() + 0.5) <= 64;
        }
    };

    final ContainerData data = new ContainerData() {
        @Override
        public int get(int i) {
            return i == 0 ? price : earnings;
        }

        @Override
        public void set(int i, int value) {
        }

        @Override
        public int getCount() {
            return 2;
        }
    };

    public ShopMachineBlockEntity(BlockPos pos, BlockState state) {
        super(GoralkiMod.SHOP_MACHINE_BE.get(), pos, state);
    }

    // ---------- Owner ----------

    public void setOwner(Player player) {
        owner = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChanged();
        if (level != null) level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
    }

    public UUID owner() {
        return owner;
    }

    public boolean isOwner(Player player) {
        return owner != null && owner.equals(player.getUUID());
    }

    /** The owner, or an operator in creative mode. */
    public boolean canManage(Player player) {
        return isOwner(player) || (player.isCreative() && player.hasPermissions(2));
    }

    public String ownerName() {
        return ownerName;
    }

    // ---------- Owner's buttons ----------

    public void changePrice(int by) {
        price = Math.max(1, Math.min(MAX_PRICE, price + by));
        setChanged();
    }

    public void collect(Player player) {
        int left = earnings;
        earnings = 0;
        setChanged();
        while (left > 0) {
            ItemStack emeralds = new ItemStack(Items.EMERALD, Math.min(64, left));
            left -= emeralds.getCount();
            if (!player.getInventory().add(emeralds)) player.drop(emeralds, false);
        }
    }

    // ---------- Customers ----------

    private int findSlot(ItemStack wanted) {
        if (wanted.isEmpty()) return -1;
        for (int i = 0; i < SLOTS; i++) {
            if (ItemStack.isSameItemSameTags(stock.getItem(i), wanted)) return i;
        }
        return -1;
    }

    /** The item on offer; moves on by itself when it is sold out. Empty = nothing in stock. */
    public ItemStack offer() {
        if (findSlot(selected) >= 0) return selected;
        selected = ItemStack.EMPTY;
        for (int i = 0; i < SLOTS && selected.isEmpty(); i++) {
            if (!stock.getItem(i).isEmpty()) selected = stock.getItem(i).copyWithCount(1);
        }
        return selected;
    }

    public void nextOffer() {
        int from = findSlot(offer());
        if (from < 0) return;
        for (int i = 1; i < SLOTS; i++) {
            ItemStack s = stock.getItem((from + i) % SLOTS);
            // skip items that already appear in an earlier slot, so every item is shown once per round
            if (!s.isEmpty() && !ItemStack.isSameItemSameTags(s, selected) && findSlot(s) == (from + i) % SLOTS) {
                selected = s.copyWithCount(1);
                setChanged();
                return;
            }
        }
    }

    /** What the clients were told last. */
    private String synced = "";

    @Override
    public void setChanged() {
        super.setChanged();
        if (level == null || level.isClientSide || loading) return;
        String now = quote();
        if (now.equals(synced)) return;
        synced = now;
        level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 2);
    }

    /** For clients: the item on offer as the server told it. */
    ItemStack shownOffer() {
        return selected;
    }

    int price() {
        return price;
    }

    private String quote() {
        return offer().save(new CompoundTag()) + " @ " + price;
    }

    public void showOffer(Player player) {
        ItemStack offer = offer();
        if (offer.isEmpty()) {
            tell(player, Component.literal(ownerName + "'s shop is sold out"));
            return;
        }
        quotes.put(player.getUUID(), quote());
        int count = 0;
        for (int i = 0; i < SLOTS; i++) {
            if (ItemStack.isSameItemSameTags(stock.getItem(i), offer)) count += stock.getItem(i).getCount();
        }
        tell(player, Component.literal(ownerName + "'s shop: ").append(offer.getHoverName())
                .append(" - " + price + (price == 1 ? " emerald" : " emeralds") + " (" + count + " left)"));
    }

    /** Returns true if something was sold. */
    public boolean buy(Player player, ItemStack emeralds) {
        ItemStack offer = offer();
        if (offer.isEmpty() || !quote().equals(quotes.get(player.getUUID()))) {
            showOffer(player); // first click only shows what is sold and for how much
            return false;
        }
        if (emeralds.getCount() < price) {
            tell(player, Component.literal("Not enough emeralds (need " + price + ")"));
            return false;
        }
        if (earnings + price > MAX_EARNINGS) {
            tell(player, Component.literal("The machine is full of emeralds. The owner has to empty it."));
            return false;
        }
        ItemStack out = stock.removeItem(findSlot(offer), 1);
        emeralds.shrink(price);
        earnings += price;
        setChanged();
        if (!player.getInventory().add(out)) player.drop(out, false);
        return true;
    }

    private static void tell(Player player, Component text) {
        player.displayClientMessage(text, true);
    }

    // ---------- Menu, saving, syncing ----------

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.goralki.shop_machine");
    }

    @Override
    public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
        return new ShopMenu(id, inventory, stock, data, this);
    }

    public void dropContents() {
        if (level == null) return;
        Containers.dropContents(level, worldPosition, stock);
        for (int left = earnings; left > 0; left -= 64) {
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    new ItemStack(Items.EMERALD, Math.min(64, left)));
        }
        earnings = 0;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        saveOwner(tag);
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        for (int i = 0; i < SLOTS; i++) items.set(i, stock.getItem(i));
        ContainerHelper.saveAllItems(tag, items);
        tag.putInt("Price", price);
        tag.putInt("Earnings", earnings);
        if (!selected.isEmpty()) tag.put("Selected", selected.save(new CompoundTag()));
    }

    private void saveOwner(CompoundTag tag) {
        if (owner != null) tag.putUUID("Owner", owner);
        tag.putString("OwnerName", ownerName);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        owner = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, items);
        loading = true;
        for (int i = 0; i < SLOTS; i++) stock.setItem(i, items.get(i));
        loading = false;
        price = Math.max(1, Math.min(MAX_PRICE, tag.getInt("Price")));
        earnings = Math.max(0, tag.getInt("Earnings"));
        selected = ItemStack.of(tag.getCompound("Selected"));
    }

    // Clients learn who owns the machine (needed for the break protection) and what it offers, not what is inside.
    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveOwner(tag);
        tag.putInt("Price", price);
        ItemStack offer = offer();
        if (!offer.isEmpty()) tag.put("Selected", offer.save(new CompoundTag()));
        return tag;
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
