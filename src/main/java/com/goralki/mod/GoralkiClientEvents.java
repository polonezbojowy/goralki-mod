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
 * Screen effect of the Supercharged Góralki, driven by the time that is left: oversaturated ("high") while more than
 * 2 minutes are left, then slowly fading to monochrome until 1 minute is left. The effect
 * (assets/goralki/shaders/post/trip.json) is loaded once, afterwards only its numbers change: loading takes a moment
 * and would make the game stutter. It comes back if the game removes it (e.g. when switching the camera with F5).
 */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID, value = Dist.CLIENT)
public class GoralkiClientEvents {
    private static final int HIGH_UNTIL = 2 * 60 * 20; // more time left than this: oversaturated
    private static final int MONO_AT = 1 * 60 * 20;    // this much time left (or less): monochrome
    private static final float HIGH = 2.2F;            // 1 is normal, 0 is black and white

    private static PostChain ours = null;
    private static float applied = -1;
    private static int retryCooldown = 0;
    private static boolean forceReload = false;

    /** F4 (key 293) toggles the post-processing effect in vanilla: switch ours back on afterwards. */
    @SubscribeEvent
    public static void onKey(InputEvent.Key e) {
        if (e.getKey() == 293 && e.getAction() == 1) {
            forceReload = true;
        }
    }

    static float saturationFor(int remaining) {
        return HIGH * net.minecraft.util.Mth.clamp((remaining - MONO_AT) / (float) (HIGH_UNTIL - MONO_AT), 0.0F, 1.0F);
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
            retryCooldown = 0;
            return;
        }
        if (forceReload || ours == null || renderer.currentEffect() != ours) {
            if (!forceReload && retryCooldown > 0) {
                retryCooldown--;
                return;
            }
            forceReload = false;
            renderer.loadEffect(new ResourceLocation(GoralkiMod.MODID, "shaders/post/trip.json"));
            ours = renderer.currentEffect();
            applied = HIGH; // what the file says
            if (ours == null) {
                retryCooldown = 40; // loading failed: do not retry every tick
                return;
            }
        }
        float saturation = saturationFor(effect.getDuration());
        if (saturation == applied) return;
        applied = saturation;
        setSaturation(ours, saturation);
    }

    /** Every color is mixed with its brightness. */
    private static void setSaturation(PostChain chain, float s) {
        java.util.List<net.minecraft.client.renderer.PostPass> passes =
                net.minecraftforge.fml.util.ObfuscationReflectionHelper.getPrivateValue(PostChain.class, chain, "f_110009_");
        if (passes == null) return;
        float r = 0.299F * (1 - s), g = 0.587F * (1 - s), b = 0.114F * (1 - s);
        for (net.minecraft.client.renderer.PostPass pass : passes) {
            pass.getEffect().safeGetUniform("RedMatrix").set(r + s, g, b);
            pass.getEffect().safeGetUniform("GreenMatrix").set(r, g + s, b);
            pass.getEffect().safeGetUniform("BlueMatrix").set(r, g, b + s);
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
