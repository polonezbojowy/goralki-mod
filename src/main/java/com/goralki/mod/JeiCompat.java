package com.goralki.mod;

import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;

/**
 * JEI support. JEI loads this class by itself and only when it is installed. Crafting recipes show up without any help;
 * this adds the trades, the bosses and notes about items that cannot be crafted.
 */
@JeiPlugin
public class JeiCompat implements IModPlugin {
    record Trade(Component trader, ItemStack costA, ItemStack costB, ItemStack result) {}

    static final RecipeType<Trade> TRADES = RecipeType.create(GoralkiMod.MODID, "trades", Trade.class);
    static final RecipeType<BossDrops> BOSSES = RecipeType.create(GoralkiMod.MODID, "bosses", BossDrops.class);

    @Override
    public ResourceLocation getPluginUid() {
        return new ResourceLocation(GoralkiMod.MODID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper gui = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new TradeCategory(gui), new BossCategory(gui));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(TRADES, trades());
        registration.addRecipes(BOSSES, BossDrops.all());
        // a note for every item that has one in the language file: jei.goralki.info.(item)
        for (Item item : ForgeRegistries.ITEMS) {
            ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
            if (id == null || !id.getNamespace().equals(GoralkiMod.MODID)) continue;
            String key = "jei.goralki.info." + id.getPath();
            if (I18n.exists(key)) {
                registration.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM_STACK, Component.translatable(key));
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(GoralkiMod.VENDING_MACHINE_ITEM.get()), TRADES);
        for (BossDrops boss : BossDrops.all()) registration.addRecipeCatalyst(new ItemStack(boss.altar()), BOSSES);
    }

    static List<Trade> trades() {
        List<Trade> trades = new ArrayList<>();
        Component machine = Component.translatable("block.goralki.vending_machine");
        for (int i = 0; i < 4; i++) {
            trades.add(new Trade(machine, new ItemStack(Items.EMERALD, GoralkiConfig.VENDING_PRICE.get()), ItemStack.EMPTY,
                    new ItemStack(GoralkiMod.goralekByIndex(i))));
        }
        add(trades, Component.translatable("entity.goralki.dealer"), GoralkiDealer.offers());
        for (int job = 0; job < JellyFolk.JOBS.length; job++) {
            add(trades, Component.translatable("entity.goralki.jelly_folk." + JellyFolk.JOBS[job]), JellyFolk.offers(job));
        }
        return trades;
    }

    private static void add(List<Trade> trades, Component trader, List<MerchantOffer> offers) {
        for (MerchantOffer offer : offers) {
            trades.add(new Trade(trader, offer.getBaseCostA(), offer.getCostB(), offer.getResult()));
        }
    }

    /** What both categories have in common. */
    private abstract static class Category<T> implements IRecipeCategory<T> {
        private final RecipeType<T> type;
        private final String title;
        private final int width;
        private final int height;
        private final IDrawable background;
        private final IDrawable icon;
        protected final IDrawable slot;
        protected final IDrawable arrow;

        Category(IGuiHelper gui, RecipeType<T> type, String title, ItemLike icon, int width, int height) {
            this.type = type;
            this.title = title;
            this.width = width;
            this.height = height;
            this.background = gui.createBlankDrawable(width, height);
            this.icon = gui.createDrawableIngredient(VanillaTypes.ITEM_STACK, new ItemStack(icon));
            this.slot = gui.getSlotDrawable();
            this.arrow = gui.createDrawable(new ResourceLocation("textures/gui/container/furnace.png"), 79, 34, 24, 17);
        }

        @Override
        public RecipeType<T> getRecipeType() {
            return type;
        }

        @Override
        public Component getTitle() {
            return Component.translatable(title);
        }

        // older versions of JEI ask for the background, newer ones for the size (so no @Override)
        public IDrawable getBackground() {
            return background;
        }

        public int getWidth() {
            return width;
        }

        public int getHeight() {
            return height;
        }

        @Override
        public IDrawable getIcon() {
            return icon;
        }

        protected static void text(GuiGraphics graphics, Component text, int x, int y) {
            graphics.drawString(Minecraft.getInstance().font, text, x, y, 0x404040, false);
        }
    }

    private static class TradeCategory extends Category<Trade> {
        TradeCategory(IGuiHelper gui) {
            super(gui, TRADES, "jei.goralki.trades", Items.EMERALD, 130, 34);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, Trade trade, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 9, 15).addItemStack(trade.costA()).setBackground(slot, -1, -1);
            if (!trade.costB().isEmpty()) {
                builder.addSlot(RecipeIngredientRole.INPUT, 31, 15).addItemStack(trade.costB()).setBackground(slot, -1, -1);
            }
            builder.addSlot(RecipeIngredientRole.OUTPUT, 91, 15).addItemStack(trade.result()).setBackground(slot, -1, -1);
        }

        @Override
        public void draw(Trade trade, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            text(graphics, trade.trader(), 2, 2);
            arrow.draw(graphics, 57, 14);
        }
    }

    private static class BossCategory extends Category<BossDrops> {
        BossCategory(IGuiHelper gui) {
            super(gui, BOSSES, "jei.goralki.bosses", DreamItems.SWEET_CORE.get(), 162, 58);
        }

        @Override
        public void setRecipe(IRecipeLayoutBuilder builder, BossDrops boss, IFocusGroup focuses) {
            builder.addSlot(RecipeIngredientRole.INPUT, 3, 15).addItemStack(new ItemStack(boss.key())).setBackground(slot, -1, -1);
            builder.addSlot(RecipeIngredientRole.CATALYST, 3, 37).addItemStack(new ItemStack(boss.altar())).setBackground(slot, -1, -1);
            int i = 0;
            for (BossDrops.Drop drop : boss.drops()) {
                builder.addSlot(RecipeIngredientRole.OUTPUT, 55 + i % 5 * 20, 15 + i / 5 * 22)
                        .addItemStack(new ItemStack(drop.item(), drop.max()))
                        .setBackground(slot, -1, -1)
                        .addTooltipCallback((view, tooltip) -> {
                            if (drop.max() > drop.min()) {
                                tooltip.add(Component.literal(drop.min() + "-" + drop.max()).withStyle(ChatFormatting.GRAY));
                            }
                            if (drop.chance() < 1.0F) {
                                tooltip.add(Component.translatable("jei.goralki.chance", Math.round(drop.chance() * 100))
                                        .withStyle(ChatFormatting.GOLD));
                            }
                        });
                i++;
            }
        }

        @Override
        public void draw(BossDrops boss, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
            text(graphics, Component.translatable("entity.goralki." + boss.entity()), 2, 2);
            arrow.draw(graphics, 25, 25);
        }
    }
}
