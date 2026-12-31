package com.goralki.mod;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.FrameType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.level.block.BedBlock;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/** The show around the advancements, and the ones that depend on other advancements. */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public final class EpicAdvancements {
    private EpicAdvancements() {}

    private static final String GOD = "goralki_god";
    /** Thunder and a big title on the screen (all the other challenges get only sparks). */
    static final Set<String> LEGENDARY = Set.of(GOD, "thousand", "both_bosses", "five_hundred", "dream_biomes",
            "dream_architect", "baron_solo", "king_deathless", "bare_hands", "hopeless");
    /** Impossible to get alone, so they do not count for the last one. */
    static final Set<String> NEEDS_FRIENDS = Set.of("forced_feeding", "sneak_dodge", "explosive_shot");

    @SubscribeEvent
    public static void onEarn(AdvancementEvent.AdvancementEarnEvent e) {
        Advancement adv = e.getAdvancement();
        if (!adv.getId().getNamespace().equals(GoralkiMod.MODID) || adv.getDisplay() == null) return;
        if (!(e.getEntity() instanceof ServerPlayer player)) return;
        if (adv.getDisplay().getFrame() == FrameType.CHALLENGE && GoralkiConfig.EPIC_ADVANCEMENTS.get()) {
            celebrate(player, adv, LEGENDARY.contains(adv.getId().getPath()));
        }
        checkCollections(player);
    }

    /** Also for worlds from older versions, where the parts may have been done long ago. */
    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer player) checkCollections(player);
    }

    private static boolean has(ServerPlayer player, String id) {
        Advancement adv = player.server.getAdvancements().getAdvancement(new ResourceLocation(GoralkiMod.MODID, id));
        return adv != null && player.getAdvancements().getOrStartProgress(adv).isDone();
    }

    private static void checkCollections(ServerPlayer player) {
        if (has(player, "baron_down") && has(player, "king_down") && !has(player, "both_bosses")) {
            Addiction.award(player, "both_bosses"); // comes back here through onEarn
            return;
        }
        if (has(player, GOD)) return;
        for (Advancement adv : player.server.getAdvancements().getAllAdvancements()) {
            String id = adv.getId().getPath();
            if (!adv.getId().getNamespace().equals(GoralkiMod.MODID) || adv.getDisplay() == null) continue;
            if (id.equals(GOD) || NEEDS_FRIENDS.contains(id)) continue;
            if (!player.getAdvancements().getOrStartProgress(adv).isDone()) return;
        }
        Addiction.award(player, GOD);
    }

    private static void celebrate(ServerPlayer player, Advancement adv, boolean legendary) {
        ServerLevel level = player.serverLevel();
        level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, player.getX(), player.getY(0.5D), player.getZ(),
                legendary ? 150 : 60, 0.4, 0.8, 0.4, 0.5);
        level.playSound(null, player.blockPosition(), SoundEvents.FIREWORK_ROCKET_TWINKLE, SoundSource.PLAYERS, 1.0F, 1.0F);
        if (!legendary) return;
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(level);
        if (bolt != null) {
            bolt.moveTo(player.position());
            bolt.setVisualOnly(true); // no damage and no fire
            level.addFreshEntity(bolt);
        }
        player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
        // the name goes below: in the big font a long one would not fit on the screen
        player.connection.send(new ClientboundSetSubtitleTextPacket(
                adv.getDisplay().getTitle().copy().withStyle(ChatFormatting.LIGHT_PURPLE)));
        player.connection.send(new ClientboundSetTitleTextPacket(
                Component.translatable("title.goralki.legendary").withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD)));
    }

    /** Beds explode in the Dream. Trying it is worth an advancement. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUseBed(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !DreamTravel.isInDream(player)) return;
        if (e.getUseBlock() == Event.Result.DENY || player.isSecondaryUseActive()) return;
        if (e.getLevel().getBlockState(e.getPos()).getBlock() instanceof BedBlock) Addiction.award(player, "dream_bed");
    }
}
