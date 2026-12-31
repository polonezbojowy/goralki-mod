package com.goralki.mod;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * Screen effect of the Supercharged Góralki, driven by the time that is left:
 * oversaturated ("high") while more than 2 minutes are left, fading to monochrome between
 * 2 minutes and 1 minute left, and monochrome after that - until time is added again.
 * Steps are post-processing chains: assets/goralki/shaders/post/trip_N.json.
 * The effect is re-applied if the game removes it (e.g. when switching the camera with F5).
 */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID, value = Dist.CLIENT)
public class GoralkiClientEvents {
    private static final int STEPS = 14;
    private static final int HIGH_UNTIL = 2 * 60 * 20; // more time left than this: oversaturated
    private static final int MONO_AT = 1 * 60 * 20;    // this much time left (or less): monochrome

    private static int applied = -1;
    private static PostChain ours = null;
    private static int retryCooldown = 0;
    private static boolean forceReload = false;

    /** F4 (key 293) toggles the post-processing effect in vanilla: switch ours back on afterwards. */
    @SubscribeEvent
    public static void onKey(InputEvent.Key e) {
        if (e.getKey() == 293 && e.getAction() == 1) {
            forceReload = true;
        }
    }

    static int stepFor(int remaining) {
        if (remaining >= HIGH_UNTIL) return 0;
        if (remaining <= MONO_AT) return STEPS - 1;
        return 1 + (int) ((long) (HIGH_UNTIL - remaining) * (STEPS - 2) / (HIGH_UNTIL - MONO_AT));
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        Minecraft mc = Minecraft.getInstance();
        GameRenderer renderer = mc.gameRenderer;
        LocalPlayer player = mc.player;
        MobEffectInstance effect = player == null ? null : player.getEffect(GoralkiMod.SUPERCHARGED.get());

        if (effect == null) { // the dream is over (or the player is gone): switch our effect off
            if (ours != null && renderer.currentEffect() == ours) renderer.shutdownEffect();
            ours = null;
            applied = -1;
            retryCooldown = 0;
            return;
        }

        if (forceReload) {
            forceReload = false;
            applied = -1; // makes the code below load the effect again (which also switches it back on)
            retryCooldown = 0;
        }
        int step = stepFor(effect.getDuration());
        boolean stillOurs = ours != null && renderer.currentEffect() == ours;
        if (step != applied || !stillOurs) {
            if (retryCooldown > 0) {
                retryCooldown--;
                return;
            }
            renderer.loadEffect(new ResourceLocation(GoralkiMod.MODID, "shaders/post/trip_" + step + ".json"));
            ours = renderer.currentEffect();
            if (ours == null) {
                retryCooldown = 40; // loading failed: do not retry every tick
            } else {
                applied = step;
            }
        }
    }

    /** One line that tells what a special item does: tooltip.goralki.info.(item). */
    @SubscribeEvent
    public static void onTooltip(net.minecraftforge.event.entity.player.ItemTooltipEvent e) {
        ResourceLocation id = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(e.getItemStack().getItem());
        if (id == null || !id.getNamespace().equals(GoralkiMod.MODID)) return;
        String name = id.getPath();
        if (name.matches("nougatite_(helmet|chestplate|leggings|boots)")) name = "nougatite_armor";
        String key = "tooltip.goralki.info." + name;
        if (!net.minecraft.client.resources.language.I18n.exists(key)) return;
        boolean divine = e.getItemStack().is(GoralkiMod.SUPER.get());
        e.getToolTip().add(1, net.minecraft.network.chat.Component.translatable(key)
                .withStyle(divine ? net.minecraft.ChatFormatting.DARK_PURPLE : net.minecraft.ChatFormatting.GRAY, net.minecraft.ChatFormatting.ITALIC));
    }
}
