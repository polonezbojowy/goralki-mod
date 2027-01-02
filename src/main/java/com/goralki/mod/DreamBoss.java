package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** What the bosses of the Dream have in common: boss bar, phases, servants, the arena and who fought there. */
public abstract class DreamBoss extends Monster implements DreamMob {
    public static final double ARENA = 32.0D;
    private static final float MAX_HIT = 25.0F;       // no one-hit kills
    private static final int MAX_MINIONS = 6;
    private static final int GIVE_UP_TICKS = 60 * 20; // nobody left in the arena for a minute

    protected final ServerBossEvent bar;
    private final List<UUID> minions = new ArrayList<>();
    /** Everybody who fought, with their number of deaths when they joined. */
    private final Map<UUID, Integer> fighters = new HashMap<>();
    protected int fightTicks;
    private static final int INTRO_TICKS = 60;
    private int intro;        // > 0: has just appeared, neither attacks nor gets hurt
    private int wavePhase = 1;
    private int aloneTicks;
    private boolean lastWords;

    protected DreamBoss(EntityType<? extends DreamBoss> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        bar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        xpReward = 500;
        setMaxUpStep(1.0F);
        setPersistenceRequired();
    }

    // ---------- what every boss defines ----------

    protected abstract double baseHealth();

    protected abstract double baseDamage();

    /** Damage multiplier from the config. */
    protected abstract float power();

    protected abstract Item summonItem();

    protected abstract String lastWords();

    /** Called every tick, also without a target. */
    protected abstract void always(ServerLevel level);

    /** Called every tick with a living target. */
    protected abstract void fight(ServerLevel level, LivingEntity target, int phase);

    protected abstract void awardWinner(ServerPlayer player, boolean deathless, boolean alone);

    // ---------- the fight ----------

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0D, true));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 16.0F));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, DreamMob.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    /** Sets the strength: config values, +25% health for every extra player in the arena. */
    public void startFight(ServerLevel level, BlockPos altar) {
        List<ServerPlayer> near = level.getPlayers(
                p -> !p.isCreative() && !p.isSpectator() && p.getBoundingBox().intersects(getBoundingBox().inflate(ARENA)));
        near.forEach(this::remember);
        int players = Math.max(1, near.size());
        double health = Math.min(1024.0D, baseHealth() * (1.0D + 0.25D * (players - 1)));
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(baseDamage() * power());
        setHealth((float) health);
        intro = INTRO_TICKS;
        for (ServerPlayer p : near) { // time to get ready
            p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.DAMAGE_RESISTANCE, INTRO_TICKS + 20, 2));
        }
        pushAway(level, 14.0D, 1.9D);
    }

    /** A wave that throws everybody nearby backwards, without any damage. */
    protected void pushAway(ServerLevel level, double range, double strength) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(range, 6.0D, range),
                e -> !(e instanceof DreamMob) && !e.isSpectator())) {
            double dx = e.getX() - getX(), dz = e.getZ() - getZ();
            double d = Math.sqrt(dx * dx + dz * dz);
            if (d > range) continue;
            if (d < 0.1D) { // exactly on the altar: backwards
                dx = Math.sin(Math.toRadians(e.getYRot()));
                dz = -Math.cos(Math.toRadians(e.getYRot()));
                d = 1.0D;
            }
            double power = strength * (1.0D - 0.5D * Math.min(1.0D, d / range));
            e.setDeltaMovement(dx / d * power, 0.45D, dz / d * power);
            e.hurtMarked = true; // tells the client
        }
        level.sendParticles(ParticleTypes.CLOUD, getX(), getY() + 0.5D, getZ(), 80, 1.0, 0.3, 1.0, 0.45);
        playSound(net.minecraft.sounds.SoundEvents.GENERIC_EXPLODE, 1.2F, 1.5F);
    }

    public boolean isWakingUp() {
        return intro > 0;
    }

    public int phase() {
        float left = getHealth() / getMaxHealth();
        return left > 0.66F ? 1 : left > 0.33F ? 2 : 3;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        ServerLevel level = (ServerLevel) level();
        bar.setProgress(getHealth() / getMaxHealth());
        if (tickCount % 20 == 0 && !checkArena(level)) return;
        if (intro > 0) {
            intro--;
            getNavigation().stop();
            if (intro % 4 == 0) level.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5D), getZ(), 8, 0.8, 1.2, 0.8, 0.05);
            return;
        }
        if (phase() > wavePhase) { // a new phase starts with some distance
            wavePhase = phase();
            pushAway(level, 9.0D, 1.5D);
        }
        always(level);

        LivingEntity target = getTarget();
        if (target == null || !target.isAlive()) return;
        fightTicks++;
        fight(level, target, phase());
        if (!lastWords && getHealth() < getMaxHealth() * 0.1F) {
            lastWords = true;
            for (ServerPlayer p : bar.getPlayers()) {
                p.sendSystemMessage(Component.literal(lastWords()).withStyle(ChatFormatting.RED, ChatFormatting.BOLD));
            }
        }
    }

    /** Remembers who is fighting. Returns false if the boss gave up because the arena is empty. */
    private boolean checkArena(ServerLevel level) {
        List<ServerPlayer> near = inTheFight(level);
        near.forEach(this::remember);
        aloneTicks = near.isEmpty() ? aloneTicks + 20 : 0;
        if (aloneTicks < GIVE_UP_TICKS) return true;
        // the summoning item comes back, so that the players can try again
        spawnAtLocation(summonItem());
        level.sendParticles(ParticleTypes.POOF, getX(), getY(0.5D), getZ(), 40, 0.8, 1.2, 0.8, 0.05);
        discard();
        return false;
    }

    /** Everybody around, and those who have fought also from the other corner of the arena (the vault is 43 blocks wide). */
    private List<ServerPlayer> inTheFight(ServerLevel level) {
        // the list of players, not a search in the chunks: on a busy server a chunk may not be ready for that yet
        return level.getPlayers(p -> p.isAlive() && !p.isSpectator() && p.getBoundingBox().intersects(
                getBoundingBox().inflate(fighters.containsKey(p.getUUID()) ? ARENA * 2 : ARENA)));
    }

    private void remember(ServerPlayer p) {
        fighters.putIfAbsent(p.getUUID(), deaths(p));
    }

    private static int deaths(ServerPlayer p) {
        return p.getStats().getValue(Stats.CUSTOM.get(Stats.DEATHS));
    }

    protected int livingMinions(ServerLevel level) {
        minions.removeIf(id -> !(level.getEntity(id) instanceof LivingEntity e) || !e.isAlive());
        return minions.size();
    }

    protected void summon(ServerLevel level, EntityType<? extends Mob> type, int count) {
        for (int i = 0; i < count && livingMinions(level) < MAX_MINIONS; i++) {
            Mob mob = type.create(level);
            if (mob == null) return;
            for (int tries = 0; tries < 12; tries++) {
                mob.moveTo(getX() + random.nextInt(9) - 4, getY() + 0.1D, getZ() + random.nextInt(9) - 4,
                        random.nextFloat() * 360F, 0F);
                if (level.noCollision(mob)) break;
                if (tries == 11) mob.moveTo(getX(), getY() + 0.1D, getZ(), 0F, 0F);
            }
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(blockPosition()), MobSpawnType.MOB_SUMMONED, null, null);
            if (mob instanceof Slime slime) slime.setSize(2, true);
            mob.setTarget(getTarget());
            level.addFreshEntity(mob);
            level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5D), mob.getZ(), 10, 0.3, 0.3, 0.3, 0.02);
            minions.add(mob.getUUID());
        }
    }

    // ---------- damage ----------

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return super.hurt(source, amount); // e.g. /kill
        if (intro > 0 || source.getEntity() instanceof DreamMob || source.is(DamageTypes.FALLING_BLOCK)) return false;
        // helping from far away (e.g. with a bow) counts as fighting too
        if (source.getEntity() instanceof ServerPlayer helper) remember(helper);
        return super.hurt(source, Math.min(amount, MAX_HIT));
    }

    @Override
    public boolean doHurtTarget(Entity target) {
        return intro <= 0 && super.doHurtTarget(target);
    }

    @Override
    public boolean isAlliedTo(Entity entity) {
        return entity instanceof DreamMob || super.isAlliedTo(entity);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!(level() instanceof ServerLevel level) || !dead) return;
        for (UUID id : minions) {
            if (level.getEntity(id) instanceof Mob mob) mob.discard();
        }
        if (source.getDirectEntity() instanceof ServerPlayer hero && hero.getMainHandItem().isEmpty()) {
            Addiction.award(hero, "bare_hands");
        }
        for (ServerPlayer p : inTheFight(level)) {
            awardWinner(p, fighters.getOrDefault(p.getUUID(), deaths(p)) == deaths(p), fighters.size() <= 1);
        }
    }

    // ---------- boss bar and rules ----------

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    public void setCustomName(Component name) {
        super.setCustomName(name);
        bar.setName(getDisplayName());
    }

    /** Switching to Peaceful ends the fight, but nobody loses the item that called the boss. */
    @Override
    public void checkDespawn() {
        if (level().getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL && isAlive()) {
            spawnAtLocation(summonItem());
            discard();
        }
    }

    @Override
    public boolean canChangeDimensions() {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("FightTicks", fightTicks);
        tag.putInt("AloneTicks", aloneTicks);
        tag.putInt("Intro", intro);
        tag.putInt("WavePhase", wavePhase);
        tag.putBoolean("LastWords", lastWords);
        ListTag servants = new ListTag();
        for (UUID id : minions) servants.add(NbtUtils.createUUID(id));
        tag.put("Minions", servants);
        ListTag list = new ListTag();
        fighters.forEach((id, deaths) -> {
            CompoundTag f = new CompoundTag();
            f.putUUID("Id", id);
            f.putInt("Deaths", deaths);
            list.add(f);
        });
        tag.put("Fighters", list);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fightTicks = tag.getInt("FightTicks");
        aloneTicks = tag.getInt("AloneTicks");
        intro = tag.getInt("Intro");
        wavePhase = Math.max(1, tag.getInt("WavePhase"));
        lastWords = tag.getBoolean("LastWords");
        minions.clear();
        for (Tag t : tag.getList("Minions", Tag.TAG_INT_ARRAY)) minions.add(NbtUtils.loadUUID(t));
        fighters.clear();
        for (Tag t : tag.getList("Fighters", Tag.TAG_COMPOUND)) {
            fighters.put(((CompoundTag) t).getUUID("Id"), ((CompoundTag) t).getInt("Deaths"));
        }
        if (hasCustomName()) bar.setName(getDisplayName());
    }
}
