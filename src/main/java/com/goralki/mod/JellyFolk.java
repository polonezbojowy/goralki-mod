package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.LookAtTradingPlayerGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.TradeWithPlayerGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;

/** The friendly people of the Dream. They trade for Sugarite: baker, gardener, smith or traveller. */
public class JellyFolk extends AbstractVillager {
    public static final String[] JOBS = {"baker", "gardener", "smith", "traveller"};
    private static final EntityDataAccessor<Integer> JOB = SynchedEntityData.defineId(JellyFolk.class, EntityDataSerializers.INT);
    private static final long RESTOCK_TICKS = 24000L;
    private static final int HOME_RANGE = 20;

    private long lastRestock;
    private boolean mapsAdded;
    private BlockPos home;

    public JellyFolk(EntityType<? extends JellyFolk> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 20.0D).add(Attributes.MOVEMENT_SPEED, 0.5D);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(JOB, 0);
    }

    public int job() {
        return Math.floorMod(entityData.get(JOB), JOBS.length);
    }

    public void setJob(int job) {
        entityData.set(JOB, job);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.goralki.jelly_folk." + JOBS[job()]);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new AvoidEntityGoal<>(this, Monster.class, 8.0F, 0.6D, 0.7D));
        goalSelector.addGoal(1, new PanicGoal(this, 0.7D));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 0.5D));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.45D));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 8.0F));
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide && home == null) setHome(blockPosition()); // where it was born
    }

    private void setHome(BlockPos pos) {
        home = pos;
        restrictTo(pos, HOME_RANGE);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData data, CompoundTag tag) {
        if (reason != MobSpawnType.STRUCTURE) setJob(random.nextInt(JOBS.length)); // the village decides on its own
        return super.finalizeSpawn(level, difficulty, reason, data, tag);
    }

    // ---------- trading ----------

    private static void sell(MerchantOffers offers, int sugarite, ItemLike item, int count, int uses) {
        offers.add(new MerchantOffer(new ItemStack(DreamBlocks.SUGARITE.get(), sugarite), new ItemStack(item, count), uses, 3, 0.0F));
    }

    private static void buy(MerchantOffers offers, ItemLike item, int count) {
        offers.add(new MerchantOffer(new ItemStack(item, count), new ItemStack(DreamBlocks.SUGARITE.get()), 12, 2, 0.0F));
    }

    @Override
    protected void updateTrades() {
        getOffers().addAll(offers(job()));
    }

    /** What the people of this job trade (without the maps of the traveller). */
    static MerchantOffers offers(int job) {
        MerchantOffers offers = new MerchantOffers();
        switch (job) {
            case 0 -> {
                buy(offers, Items.WHEAT, 20);
                buy(offers, Items.COCOA_BEANS, 24);
                sell(offers, 1, DreamItems.BISCUIT.get(), 6, 16);
                sell(offers, 1, DreamItems.COCOA_BALLS.get(), 4, 16);
                sell(offers, 2, Items.CAKE, 1, 6);
                sell(offers, 3, GoralkiMod.CHOCOLATE.get(), 4, 8);
                sell(offers, 3, GoralkiMod.NUT.get(), 4, 8);
            }
            case 1 -> {
                buy(offers, DreamItems.JELLY.get(), 16);
                buy(offers, DreamItems.SUGAR_POWDER.get(), 16);
                sell(offers, 1, DreamBlocks.BISCUIT_SAPLING.get(), 2, 8);
                sell(offers, 1, DreamBlocks.CHOCOLATE_SAPLING.get(), 2, 8);
                sell(offers, 1, DreamBlocks.CANDY_SAPLING.get(), 2, 8);
                sell(offers, 1, DreamBlocks.COTTON_CANDY_SAPLING.get(), 2, 8);
                sell(offers, 2, DreamBlocks.CREAM_MUSHROOM.get(), 4, 8);
                sell(offers, 3, DreamBlocks.JELLY_BLOCK.get(), 4, 8);
            }
            case 2 -> {
                buy(offers, Items.IRON_INGOT, 8);
                buy(offers, GoralkiMod.WRAPPER.get(), 24);
                sell(offers, 6, DreamItems.SUGARITE_PICKAXE.get(), 1, 3);
                sell(offers, 5, DreamItems.SUGARITE_SWORD.get(), 1, 3);
                sell(offers, 14, DreamItems.SUGARITE_CHESTPLATE.get(), 1, 2);
                sell(offers, 10, Items.DIAMOND, 1, 4);
                sell(offers, 16, DreamItems.GOLDEN_WRAPPER.get(), 1, 2);
            }
            default -> {
                buy(offers, DreamItems.BITTER_SHARD.get(), 4);
                sell(offers, 1, DreamItems.LOLLIPOP.get(), 4, 16);
                sell(offers, 2, DreamBlocks.CANDY_LANTERN.get(), 6, 8);
                sell(offers, 4, DreamBlocks.SUGAR_CRYSTAL.get(), 4, 8);
                sell(offers, 24, DreamItems.DISC_WALTZ.get(), 1, 1);
            }
        }
        return offers;
    }

    /** The traveller knows the way. Only when a player asks: the offers are also made while the world is generated. */
    private void addMaps(ServerLevel level) {
        if (mapsAdded || job() != 3) return;
        mapsAdded = true;
        addMap(level, "on_baron_maps", "filled_map.goralki.baron", 12);
        addMap(level, "on_bitter_maps", "filled_map.goralki.vault", 16);
    }

    private void addMap(ServerLevel level, String tag, String name, int sugarite) {
        ItemStack map = DreamMaps.create(level, blockPosition(), tag, name);
        if (!map.isEmpty()) {
            getOffers().add(new MerchantOffer(new ItemStack(DreamBlocks.SUGARITE.get(), sugarite), new ItemStack(Items.COMPASS), map, 3, 5, 0.0F));
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isTrading() || player.getItemInHand(hand).getItem() instanceof net.minecraft.world.item.SpawnEggItem) {
            return super.mobInteract(player, hand);
        }
        if (player instanceof ServerPlayer sp) {
            long now = level().getGameTime();
            if (now - lastRestock >= RESTOCK_TICKS) {
                lastRestock = now;
                for (MerchantOffer offer : getOffers()) offer.resetUses();
            }
            addMaps(sp.serverLevel());
            setTradingPlayer(sp);
            openTradingScreen(sp, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5D, getZ(), 2 + random.nextInt(3)));
        }
    }

    // ---------- the rest ----------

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
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SLIME_HURT_SMALL;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SLIME_DEATH_SMALL;
    }

    @Override
    public float getVoicePitch() {
        return super.getVoicePitch() * 1.4F;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("Job", job());
        super.addAdditionalSaveData(tag); // makes the offers, so the job has to be known
        tag.putLong("LastRestock", lastRestock);
        tag.putBoolean("MapsAdded", mapsAdded);
        if (home != null) tag.putLong("Home", home.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        setJob(tag.getInt("Job"));
        super.readAdditionalSaveData(tag);
        lastRestock = tag.getLong("LastRestock");
        mapsAdded = tag.getBoolean("MapsAdded");
        if (tag.contains("Home")) setHome(BlockPos.of(tag.getLong("Home")));
    }
}
