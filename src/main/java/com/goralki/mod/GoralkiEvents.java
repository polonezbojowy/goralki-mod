package com.goralki.mod;

import net.minecraft.network.chat.Component;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.advancements.critereon.EnchantmentPredicate;
import net.minecraft.tags.ItemTags;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraft.world.Container;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import net.minecraftforge.common.BasicItemListing;
import net.minecraftforge.event.LootTableLoadEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.village.VillagerTradesEvent;
import net.minecraftforge.event.village.WandererTradesEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public class GoralkiEvents {

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || e.side != LogicalSide.SERVER) return;
        if (!(e.player instanceof ServerPlayer p)) return;
        if (p.tickCount % 10 != 0 || p.isSpectator()) return;
        Addiction.tick(p);
        SuperGoralki.tick(p);
        BankAlarm.tick(p);
        if (p.tickCount % 20 == 0) DreamItems.tickNougatite(p);
    }

    // The moment a player dies, every Góralki state ends (addiction, immunity, the supercharged dream)
    @SubscribeEvent(priority = net.minecraftforge.eventbus.api.EventPriority.LOWEST) // other mods may still save the player
    public static void onDeath(LivingDeathEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Addiction.clearOnDeath(p.getPersistentData());
            SuperGoralki.clear(p.getPersistentData());
            p.getPersistentData().remove(Potions.KEY);
        }
    }

    // The game makes a new player object after death and after returning from the End.
    // Death: only the lifetime counter is kept. Return from the End: the whole state is kept.
    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone e) {
        CompoundTag from = e.getOriginal().getPersistentData();
        CompoundTag to = e.getEntity().getPersistentData();
        if (e.isWasDeath()) {
            Addiction.clearOnDeath(to);
            SuperGoralki.clear(to);
            Addiction.carryOver(from, to);
        } else {
            Addiction.copyAll(from, to);
            SuperGoralki.copyAll(from, to);
            GoralkiItem.copyCooldown(from, to);
        }
    }

    // Servers keep running while a player is offline, but potion effects do not. Without this,
    // an addicted (or supercharged) player would crash or die the moment they log back in.
    private static final String LOGOUT = "goralki_logout";

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        e.getEntity().getPersistentData().putLong(LOGOUT, e.getEntity().level().getGameTime());
    }

    /** Shown once to every player. "PlayerPersisted" is the part of the data that survives death. */
    private static void welcome(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        CompoundTag kept = data.getCompound(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG);
        if (kept.getBoolean("goralki_welcome")) return;
        kept.putBoolean("goralki_welcome", true);
        data.put(net.minecraft.world.entity.player.Player.PERSISTED_NBT_TAG, kept);
        player.sendSystemMessage(Component.literal("Need help with Góralki? ").withStyle(net.minecraft.ChatFormatting.LIGHT_PURPLE)
                .append(command("/goralkimod helpbook")).append(" gives you the guide book, ")
                .append(command("/help goralki")).append(" shows all commands."));
        if (!GoralkiConfig.GIVE_GUIDE.get()) return;
        ItemStack guide = new ItemStack(GoralkiMod.GUIDE.get());
        if (!player.getInventory().add(guide)) player.drop(guide, false);
    }

    private static Component command(String text) {
        return Component.literal(text).withStyle(style -> style.withColor(net.minecraft.ChatFormatting.YELLOW).withUnderlined(true)
                .withClickEvent(new net.minecraft.network.chat.ClickEvent(net.minecraft.network.chat.ClickEvent.Action.RUN_COMMAND, text)));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer player) welcome(player);
        CompoundTag d = e.getEntity().getPersistentData();
        if (!d.contains(LOGOUT)) return;
        long offline = e.getEntity().level().getGameTime() - d.getLong(LOGOUT);
        d.remove(LOGOUT);
        if (offline <= 0) return;
        Addiction.shiftTimes(d, offline);
        SuperGoralki.shiftTimes(d, offline);
    }

    // Any axe + coconut = 8 coconut seeds. The axe is kept and loses 1 durability.
    // (This runs before the crafting grid is emptied: the axe is replaced by a damaged copy x2,
    // the crafting then consumes one of the two, so a single damaged axe stays in the grid.)
    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent e) {
        // 9 wrappers -> iron ingot achievement
        if (e.getEntity() instanceof ServerPlayer sp && e.getCrafting().is(Items.IRON_INGOT)) {
            Container g = e.getInventory();
            for (int i = 0; i < g.getContainerSize(); i++) {
                if (g.getItem(i).is(GoralkiMod.WRAPPER.get())) {
                    Addiction.award(sp, "recycler");
                    break;
                }
            }
        }
        if (!e.getCrafting().is(GoralkiMod.COCONUT_SEEDS.get())) return;
        Container grid = e.getInventory();
        for (int i = 0; i < grid.getContainerSize(); i++) {
            ItemStack s = grid.getItem(i);
            if (s.is(ItemTags.AXES)) {
                if (!s.isDamageableItem()) { // unbreakable axe: keep it as it is
                    ItemStack axe = s.copy();
                    axe.setCount(2);
                    grid.setItem(i, axe);
                } else if (s.getDamageValue() + 1 < s.getMaxDamage()) {
                    ItemStack axe = s.copy();
                    axe.setCount(2);
                    axe.setDamageValue(s.getDamageValue() + 1);
                    grid.setItem(i, axe);
                } // otherwise the axe breaks (it is simply consumed)
                break;
            }
        }
    }

    // Harvesting a fully grown coconut / hazelnut crop
    @SubscribeEvent
    public static void onBlockBreak(BlockEvent.BreakEvent e) {
        if (!(e.getPlayer() instanceof ServerPlayer sp)) return;
        BlockState state = e.getState();
        // a shop machine can only be broken by its owner (also stops modified clients)
        if (state.getBlock() instanceof ShopMachineBlock) {
            ShopMachineBlockEntity shop = ShopMachineBlock.shopAt(sp.level(), e.getPos(), state);
            if (shop != null && !shop.canManage(sp)) {
                e.setCanceled(true);
                sp.displayClientMessage(Component.literal("This shop belongs to " + shop.ownerName()), true);
                WaferGolem.defendShop(sp, e.getPos(), shop.owner());
            }
            return;
        }
        if (state.getBlock() instanceof CropBlock crop && crop.isMaxAge(state)) {
            if (state.is(GoralkiMod.COCONUT_CROP.get())) Addiction.award(sp, "harvest_coconut");
            else if (state.is(GoralkiMod.HAZELNUT_CROP.get())) Addiction.award(sp, "harvest_hazelnut");
        }
    }

    // ---------- Loot in vanilla chests ----------

    @SubscribeEvent
    public static void onLootTable(LootTableLoadEvent e) {
        String path = e.getName().getPath();

        // Hazelnuts from the leaves of any tree (vanilla and modded)
        if (path.startsWith("blocks/") && path.endsWith("leaves")) {
            int percent = GoralkiConfig.HAZELNUT_PERCENT.get();
            if (percent > 0) {
                LootItemCondition.Builder shearsOrSilk = MatchTool
                        .toolMatches(ItemPredicate.Builder.item().of(Items.SHEARS))
                        .or(MatchTool.toolMatches(ItemPredicate.Builder.item().hasEnchantment(
                                new EnchantmentPredicate(Enchantments.SILK_TOUCH, MinMaxBounds.Ints.atLeast(1)))));
                e.getTable().addPool(LootPool.lootPool()
                        .setRolls(ConstantValue.exactly(1.0F))
                        .when(LootItemRandomChanceCondition.randomChance(percent / 100.0F))
                        .when(shearsOrSilk.invert())
                        .add(LootItem.lootTableItem(GoralkiMod.HAZELNUT.get()))
                        .build());
            }
            return;
        }

        if (!GoralkiConfig.LOOT_ENABLED.get()) return;
        if (!e.getName().getNamespace().equals("minecraft")) return;

        LootPool pool = null;
        if (path.startsWith("chests/village/village_") && path.endsWith("_house")) {
            pool = makePool(0.35F, false);
        } else if (path.equals("chests/simple_dungeon") || path.equals("chests/abandoned_mineshaft")) {
            pool = makePool(0.30F, true);
        } else if (path.equals("chests/buried_treasure") || path.equals("chests/shipwreck_treasure")
                || path.equals("chests/desert_pyramid") || path.equals("chests/jungle_temple")) {
            pool = makePool(0.40F, true);
        }
        if (pool != null) e.getTable().addPool(pool);
    }

    private static LootPool makePool(float chance, boolean withDetox) {
        LootPool.Builder b = LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F))
                .when(LootItemRandomChanceCondition.randomChance(chance))
                .add(entry(GoralkiMod.MILK.get(), 10, 1, 4))
                .add(entry(GoralkiMod.CHOCOLATE.get(), 10, 1, 4))
                .add(entry(GoralkiMod.NUT.get(), 8, 1, 3))
                .add(entry(GoralkiMod.COCONUT.get(), 8, 1, 3))
                .add(entry(GoralkiMod.WAFER.get(), 6, 1, 3));
        if (withDetox) b.add(entry(GoralkiMod.DETOX.get(), 2, 1, 1));
        return b.build();
    }

    private static LootPoolEntryContainer.Builder<?> entry(Item item, int weight, int min, int max) {
        return LootItem.lootTableItem(item)
                .setWeight(weight)
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(min, max)));
    }

    // ---------- Trades: only the wandering trader sells Goralki ----------

    private static VillagerTrades.ItemListing sell(int emeralds, ItemStack out, int maxUses, int xp) {
        return new BasicItemListing(new ItemStack(Items.EMERALD, emeralds), out, maxUses, xp, 0.05F);
    }

    @SubscribeEvent
    public static void onWandererTrades(WandererTradesEvent e) {
        e.getGenericTrades().add(sell(2, new ItemStack(GoralkiMod.MILK.get(), 4), 8, 1));
        e.getGenericTrades().add(sell(2, new ItemStack(GoralkiMod.CHOCOLATE.get(), 4), 8, 1));
        e.getGenericTrades().add(sell(2, new ItemStack(GoralkiMod.NUT.get(), 4), 8, 1));
        e.getGenericTrades().add(sell(2, new ItemStack(GoralkiMod.COCONUT.get(), 4), 8, 1));
        e.getGenericTrades().add(sell(3, new ItemStack(GoralkiMod.WAFER.get(), 4), 8, 1));
        e.getGenericTrades().add(sell(4, new ItemStack(GoralkiMod.BOX_MILK_ITEM.get(), 1), 4, 1));
        e.getRareTrades().add(sell(8, new ItemStack(GoralkiMod.DETOX.get(), 1), 2, 1));
        e.getRareTrades().add(sell(6, new ItemStack(GoralkiMod.EXPLOSIVE_MILK.get(), 1), 2, 1));
        e.getRareTrades().add(sell(6, new ItemStack(GoralkiMod.EXPLOSIVE_CHOCOLATE.get(), 1), 2, 1));
        e.getRareTrades().add(sell(6, new ItemStack(GoralkiMod.EXPLOSIVE_NUT.get(), 1), 2, 1));
        e.getRareTrades().add(sell(6, new ItemStack(GoralkiMod.EXPLOSIVE_COCONUT.get(), 1), 2, 1));
    }
}
