package com.goralki.mod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;

/** The Góralki dealer behind the bank counter. The more addicted the customer, the higher the prices. */
public class GoralkiDealer extends AbstractVillager {
    private static final long RESTOCK_TICKS = 24000L; // one Minecraft day
    private static final double HEALTH = 20.0D;       // like a villager
    private static final int ALARM_COOLDOWN = 1200;   // one alarm a minute
    private long lastRestock;
    private long nextAlarm;
    private boolean mapAdded;

    public GoralkiDealer(EntityType<? extends GoralkiDealer> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, HEALTH).add(Attributes.MOVEMENT_SPEED, 0.5D);
    }

    @Override
    protected void registerGoals() { // no walking goals: the dealer stays behind the counter
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    // ---------- Offers ----------

    @Override
    protected void updateTrades() {
        getOffers().addAll(offers());
    }

    /** Everything but the map to the laboratory. */
    static MerchantOffers offers() {
        MerchantOffers offers = new MerchantOffers();
        for (int i = 0; i < 4; i++) sell(offers, 3, new ItemStack(GoralkiMod.goralekByIndex(i), 4), 12);
        sell(offers, 5, new ItemStack(GoralkiMod.EXPLOSIVE_MILK.get()), 4);
        sell(offers, 10, new ItemStack(GoralkiMod.DETOX.get()), 2);
        sell(offers, 8, new ItemStack(GoralkiMod.ANTI_DETOX.get()), 2);
        // the dealer also buys wrappers (never affected by the addiction)
        offers.add(new MerchantOffer(new ItemStack(GoralkiMod.WRAPPER.get(), 16), new ItemStack(Items.EMERALD), 12, 2, 0.0F));
        return offers;
    }

    private static void sell(MerchantOffers offers, int emeralds, ItemStack out, int maxUses) {
        offers.add(new MerchantOffer(new ItemStack(Items.EMERALD, emeralds), out, maxUses, 2, 0.0F));
    }

    /** Dealers from older versions still sell Supercharged Góralki and cheap maps. */
    private void updateOldOffers() {
        MerchantOffers offers = getOffers();
        for (int i = 0; i < offers.size(); i++) {
            ItemStack result = offers.get(i).getResult();
            if (result.is(Items.FILLED_MAP) && offers.get(i).getBaseCostA().getCount() < 32) offers.set(i, mapOffer(result)); // used to cost 8
            if (!result.is(GoralkiMod.SUPER.get())) continue;
            offers.set(i, new MerchantOffer(new ItemStack(Items.EMERALD, 8), new ItemStack(GoralkiMod.ANTI_DETOX.get()), 2, 2, 0.0F));
        }
    }

    /** A map to the nearest laboratory. Looked up once, when the first customer comes. */
    private void addLaboratoryMap(ServerLevel level) {
        if (mapAdded) return;
        mapAdded = true;
        ItemStack map = DreamMaps.create(level, blockPosition(), "on_lab_maps", "filled_map.goralki.lab");
        if (map.isEmpty()) return;
        getOffers().add(mapOffer(map));
    }

    private static MerchantOffer mapOffer(ItemStack map) {
        return new MerchantOffer(new ItemStack(Items.EMERALD, 32), new ItemStack(Items.COMPASS), map, 4, 2, 0.0F);
    }

    /** Raises emerald prices for addicted customers: +50% (configurable) per addiction level. */
    void setPricesFor(ServerPlayer player) {
        int level = Addiction.level(player);
        double markup = level * GoralkiConfig.DEALER_MARKUP.get() / 100.0;
        for (MerchantOffer offer : getOffers()) {
            offer.resetSpecialPriceDiff();
            if (offer.getBaseCostA().is(Items.EMERALD)) {
                offer.addToSpecialPriceDiff(Mth.ceil(offer.getBaseCostA().getCount() * markup));
            }
        }
    }

    private void restock() {
        long now = level().getGameTime();
        if (now - lastRestock >= RESTOCK_TICKS) {
            lastRestock = now;
            for (MerchantOffer offer : getOffers()) offer.resetUses();
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || player.getItemInHand(hand).getItem() == GoralkiMod.DEALER_EGG.get()) {
            return super.mobInteract(player, hand);
        }
        if (player instanceof ServerPlayer sp) {
            restock();
            updateOldOffers();
            addLaboratoryMap(sp.serverLevel());
            setPricesFor(sp);
            int level = Addiction.level(sp);
            sp.displayClientMessage(Component.literal(level == 0
                    ? "\"Fresh Góralki, my friend. First ones are cheap.\""
                    : "\"I see those shaking hands... The price just went up.\""), true);
            if (level > 0) Addiction.award(sp, "dealer_markup");
            setTradingPlayer(sp);
            openTradingScreen(sp, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void setTradingPlayer(Player player) {
        super.setTradingPlayer(player);
        if (player == null) { // the customer left: back to normal prices
            for (MerchantOffer offer : getOffers()) offer.resetSpecialPriceDiff();
        }
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), 2 + random.nextInt(3)));
        }
    }

    // ---------- Staying in place and alive ----------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getEntity() instanceof Enemy) return false; // zombies must not eat the only dealer
        boolean hurt = super.hurt(source, amount);
        if (hurt && source.getEntity() instanceof ServerPlayer player && level().getGameTime() >= nextAlarm) {
            nextAlarm = level().getGameTime() + ALARM_COOLDOWN;
            BankAlarm.callGuards(player, blockPosition(), "The dealer is under attack! The guards are coming for you!");
        }
        return hurt;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public void addAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putLong("LastRestock", lastRestock);
        tag.putLong("NextAlarm", nextAlarm);
        tag.putBoolean("MapAdded", mapAdded);
    }

    @Override
    public void readAdditionalSaveData(net.minecraft.nbt.CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        lastRestock = tag.getLong("LastRestock");
        nextAlarm = tag.getLong("NextAlarm");
        mapAdded = tag.getBoolean("MapAdded");
        // dealers from older versions had twice as much health
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(HEALTH);
        if (getHealth() > getMaxHealth()) setHealth(getMaxHealth());
    }
}
