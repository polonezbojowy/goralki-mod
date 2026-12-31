package com.goralki.mod;

import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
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
    /** These strike like thunder. */
    static final Set<String> LEGENDARY = Set.of(GOD, "thousand", "both_bosses", "five_hundred", "dream_biomes",
            "dream_architect", "baron_solo", "king_deathless", "bare_hands", "hopeless");
    /** Impossible to get alone, so they do not count for the last one. */
    static final Set<String> NEEDS_FRIENDS = Set.of("forced_feeding", "sneak_dodge", "explosive_shot");

    @SubscribeEvent
    public static void onEarn(AdvancementEvent.AdvancementEarnEvent e) {
        Advancement adv = e.getAdvancement();
        if (!adv.getId().getNamespace().equals(GoralkiMod.MODID) || adv.getDisplay() == null) return;
        if (!(e.getEntity() instanceof ServerPlayer player)) return;
        if (LEGENDARY.contains(adv.getId().getPath()) && GoralkiConfig.EPIC_ADVANCEMENTS.get()) thunder(player);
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

    /** A harmless lightning bolt for the legendary ones. */
    private static void thunder(ServerPlayer player) {
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.serverLevel());
        if (bolt == null) return;
        bolt.moveTo(player.position());
        bolt.setVisualOnly(true); // no damage and no fire
        player.serverLevel().addFreshEntity(bolt);
    }

    /** Beds explode in the Dream. Trying it is worth an advancement. */
    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onUseBed(PlayerInteractEvent.RightClickBlock e) {
        if (!(e.getEntity() instanceof ServerPlayer player) || player.isSpectator() || !DreamTravel.isInDream(player)) return;
        if (e.getUseBlock() == Event.Result.DENY || player.isSecondaryUseActive()) return;
        if (e.getLevel().getBlockState(e.getPos()).getBlock() instanceof BedBlock) Addiction.award(player, "dream_bed");
    }
}
