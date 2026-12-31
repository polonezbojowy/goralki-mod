package com.goralki.mod;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import java.util.Map;
import java.util.TreeMap;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;

import java.util.Collection;
import java.util.List;

/**
 * /goralkimod help | info | status                          - everyone
 * /goralkimod give <item> [amount] [players]                - OP (level 2)
 * /goralkimod addiction|hunger|detox|clear [players]        - OP (level 2)
 * (to allow the OP commands for everyone, set OP_LEVEL to 0)
 */
@Mod.EventBusSubscriber(modid = GoralkiMod.MODID)
public class GoralkiCommands {
    private static final int OP_LEVEL = 2;
    private static final List<String> ITEM_NAMES = List.of(
            "milk", "chocolate", "nut", "coconut",
            "wafer", "detox", "ultra_detox", "anti_detox", "super", "slingshot", "hazelnut", "raw_coconut",
            "explosive_milk", "explosive_chocolate", "explosive_nut", "explosive_coconut",
            "wrapper", "wrapper_helmet", "wrapper_chestplate", "wrapper_leggings", "wrapper_boots", "coconut_seeds",
            "box_milk", "box_chocolate", "box_nut", "box_coconut", "vending_machine",
            "shop_machine", "box_explosive_milk", "box_explosive_chocolate", "box_explosive_nut", "box_explosive_coconut",
            "dream_altar", "sugarite", "golden_wrapper", "bitter_key", "guide");

    @FunctionalInterface
    private interface PlayerAction {
        void run(ServerPlayer p);
    }

    @SubscribeEvent
    public static void onRegister(RegisterCommandsEvent e) {
        CommandDispatcher<CommandSourceStack> d = e.getDispatcher();
        d.register(Commands.literal("help").then(Commands.literal("goralki").executes(GoralkiCommands::help)));
        d.register(Commands.literal("goralkimod")
                .executes(GoralkiCommands::help)
                .then(Commands.literal("help").executes(GoralkiCommands::help))
                .then(Commands.literal("helpbook").executes(GoralkiCommands::helpBook))
                .then(Commands.literal("info").executes(GoralkiCommands::info))
                .then(Commands.literal("status").executes(GoralkiCommands::status))
                .then(giveCommand())
                .then(action("addiction", "Gave addiction", Addiction::forceAddiction))
                .then(action("hunger", "Skipped to the fake hunger phase", Addiction::forceHunger))
                .then(action("detox", "Detoxed", Addiction::detox))
                .then(action("clear", "Cleared all addiction state", Addiction::forceClear))
                .then(findCommand())
                .then(action("dream", "Sent to the Dream", DreamTravel::enter))
                .then(action("wake", "Woke up", DreamTravel::leave)));
    }

    // ---------- command builders ----------

    private static LiteralArgumentBuilder<CommandSourceStack> giveCommand() {
        return Commands.literal("give").requires(s -> s.hasPermission(OP_LEVEL))
                .then(Commands.argument("item", StringArgumentType.word())
                        .suggests((ctx, b) -> SharedSuggestionProvider.suggest(ITEM_NAMES, b))
                        .executes(ctx -> give(ctx, 1, List.of(ctx.getSource().getPlayerOrException())))
                        .then(Commands.argument("amount", IntegerArgumentType.integer(1, 64))
                                .executes(ctx -> give(ctx, IntegerArgumentType.getInteger(ctx, "amount"),
                                        List.of(ctx.getSource().getPlayerOrException())))
                                .then(Commands.argument("players", EntityArgument.players())
                                        .executes(ctx -> give(ctx, IntegerArgumentType.getInteger(ctx, "amount"),
                                                EntityArgument.getPlayers(ctx, "players"))))));
    }

    /** Short names for /goralkimod find. */
    private static final Map<String, String> PLACES = new TreeMap<>(Map.of(
            "village", "jelly_village", "abandoned_lab", "abandoned_lab", "bank", "bank", "gate", "dream_gate", "camp", "jelly_camp", "cathedral", "baron_cathedral",
            "mine", "sugar_mine", "crypt", "bitter_crypt", "vault", "bitter_vault"));
    static {
        // Map.of takes only ten pairs
        PLACES.put("lab", "goralki_lab");
        PLACES.put("windmill", "wafer_windmill");
        PLACES.put("castle", "ice_cream_castle");
        PLACES.put("hive", "honey_temple");
        PLACES.put("manor", "licorice_manor");
        PLACES.put("foundry", "caramel_foundry");
        PLACES.put("geode", "rock_candy_geode");
        PLACES.put("nougat", "nougat_shrine");
        PLACES.put("cottage", "gingerbread_cottage");
        PLACES.put("well", "milkshake_well");
        PLACES.put("dream_gate", "dream_gate_inside");
        PLACES.put("factory", "buried_factory");
        PLACES.put("catacombs", "wafer_catacombs");
        PLACES.put("pantry", "frozen_pantry");
    }

    private static LiteralArgumentBuilder<CommandSourceStack> findCommand() {
        LiteralArgumentBuilder<CommandSourceStack> find = Commands.literal("find").requires(s -> s.hasPermission(OP_LEVEL));
        PLACES.forEach((name, structure) -> find.then(Commands.literal(name).executes(ctx -> find(ctx, name, structure))));
        return find.then(Commands.literal("altar").executes(GoralkiCommands::findAltar));
    }

    private static int find(CommandContext<CommandSourceStack> ctx, String name, String structure) {
        boolean overworld = List.of("lab", "abandoned_lab", "bank", "gate").contains(name);
        ServerLevel level = ctx.getSource().getServer().getLevel(overworld ? Level.OVERWORLD : GoralkiMod.DREAM);
        var key = ResourceKey.create(Registries.STRUCTURE, new ResourceLocation(GoralkiMod.MODID, structure));
        var holder = level == null ? null : level.registryAccess().registryOrThrow(Registries.STRUCTURE).getHolder(key).orElse(null);
        BlockPos from = BlockPos.containing(ctx.getSource().getPosition());
        var found = holder == null ? null : level.getChunkSource().getGenerator()
                .findNearestMapStructure(level, HolderSet.direct(holder), from, 100, false);
        if (found == null) {
            ctx.getSource().sendFailure(Component.literal("Nothing found nearby. Try again somewhere else."));
            return 0;
        }
        BlockPos pos = found.getFirst();
        level.getChunk(pos); // the height is only known in a loaded chunk
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ());
        tellPlace(ctx, List.of("mine", "geode", "nougat", "factory", "catacombs", "pantry").contains(name) ? name + " (deep under this place)" : name, level, pos, String.valueOf(y));
        return 1;
    }

    private static int findAltar(CommandContext<CommandSourceStack> ctx) {
        ServerLevel dream = ctx.getSource().getServer().getLevel(GoralkiMod.DREAM);
        BlockPos altar = dream == null ? null : DreamTravel.arrivalAltar(dream);
        if (altar == null) {
            ctx.getSource().sendFailure(Component.literal("Nobody has been in the Dream yet. Craft a Dream Altar first."));
            return 0;
        }
        tellPlace(ctx, "altar", dream, altar, String.valueOf(altar.getY() + 1));
        return 1;
    }

    private static void tellPlace(CommandContext<CommandSourceStack> ctx, String name, ServerLevel level, BlockPos pos, String y) {
        String dimension = level.dimension().location().toString();
        String tp = "/execute in " + dimension + " run tp @s " + pos.getX() + " " + y + " " + pos.getZ();
        ctx.getSource().sendSuccess(() -> Component.literal("Nearest " + name + ": ")
                .append(Component.literal("[" + pos.getX() + ", " + y + ", " + pos.getZ() + "]").withStyle(st -> st
                        .withColor(net.minecraft.ChatFormatting.GREEN)
                        .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, tp))))
                .append(Component.literal(dimension.equals("minecraft:overworld") ? " (overworld)" : " (in the Dream)")), false);
    }

    private static LiteralArgumentBuilder<CommandSourceStack> action(String name, String okMsg, PlayerAction a) {
        return Commands.literal(name).requires(s -> s.hasPermission(OP_LEVEL))
                .executes(ctx -> run(ctx, List.of(ctx.getSource().getPlayerOrException()), a, okMsg))
                .then(Commands.argument("players", EntityArgument.players())
                        .executes(ctx -> run(ctx, EntityArgument.getPlayers(ctx, "players"), a, okMsg)));
    }

    // ---------- execution ----------

    private static Item itemFor(String name) {
        return switch (name) {
            case "milk" -> GoralkiMod.MILK.get();
            case "chocolate" -> GoralkiMod.CHOCOLATE.get();
            case "nut" -> GoralkiMod.NUT.get();
            case "coconut" -> GoralkiMod.COCONUT.get();
            case "explosive_milk" -> GoralkiMod.EXPLOSIVE_MILK.get();
            case "explosive_chocolate" -> GoralkiMod.EXPLOSIVE_CHOCOLATE.get();
            case "explosive_nut" -> GoralkiMod.EXPLOSIVE_NUT.get();
            case "explosive_coconut" -> GoralkiMod.EXPLOSIVE_COCONUT.get();
            case "wafer" -> GoralkiMod.WAFER.get();
            case "detox" -> GoralkiMod.DETOX.get();
            case "slingshot" -> GoralkiMod.SLINGSHOT.get();
            case "super" -> GoralkiMod.SUPER.get();
            case "anti_detox" -> GoralkiMod.ANTI_DETOX.get();
            case "ultra_detox" -> GoralkiMod.ULTRA_DETOX.get();
            case "wrapper" -> GoralkiMod.WRAPPER.get();
            case "wrapper_helmet" -> GoralkiMod.WRAPPER_HELMET.get();
            case "wrapper_chestplate" -> GoralkiMod.WRAPPER_CHESTPLATE.get();
            case "wrapper_leggings" -> GoralkiMod.WRAPPER_LEGGINGS.get();
            case "wrapper_boots" -> GoralkiMod.WRAPPER_BOOTS.get();
            case "coconut_seeds" -> GoralkiMod.COCONUT_SEEDS.get();
            case "hazelnut" -> GoralkiMod.HAZELNUT.get();
            case "raw_coconut" -> GoralkiMod.COCONUT_ITEM.get();
            case "box_milk" -> GoralkiMod.BOX_MILK_ITEM.get();
            case "box_chocolate" -> GoralkiMod.BOX_CHOCOLATE_ITEM.get();
            case "box_nut" -> GoralkiMod.BOX_NUT_ITEM.get();
            case "box_coconut" -> GoralkiMod.BOX_COCONUT_ITEM.get();
            case "vending_machine" -> GoralkiMod.VENDING_MACHINE_ITEM.get();
            case "shop_machine" -> GoralkiMod.SHOP_MACHINE_ITEM.get();
            case "box_explosive_milk" -> GoralkiMod.BOMB_MILK_ITEM.get();
            case "box_explosive_chocolate" -> GoralkiMod.BOMB_CHOCOLATE_ITEM.get();
            case "box_explosive_nut" -> GoralkiMod.BOMB_NUT_ITEM.get();
            case "box_explosive_coconut" -> GoralkiMod.BOMB_COCONUT_ITEM.get();
            case "dream_altar" -> DreamBlocks.DREAM_ALTAR.get().asItem();
            case "sugarite" -> DreamBlocks.SUGARITE.get();
            case "golden_wrapper" -> DreamItems.GOLDEN_WRAPPER.get();
            case "bitter_key" -> DreamItems.BITTER_KEY.get();
            case "guide" -> GoralkiMod.GUIDE.get();
            default -> null;
        };
    }

    private static int give(CommandContext<CommandSourceStack> ctx, int amount, Collection<ServerPlayer> players) {
        String name = StringArgumentType.getString(ctx, "item").toLowerCase();
        Item item = itemFor(name);
        if (item == null) {
            ctx.getSource().sendFailure(Component.literal(
                    "Unknown item: " + name + ". Available: " + String.join(", ", ITEM_NAMES)));
            return 0;
        }
        for (ServerPlayer p : players) {
            int left = amount;
            while (left > 0) { // split into legal stacks (boxes stack to 2, armor to 1)
                ItemStack st = new ItemStack(item, Math.min(left, item.getMaxStackSize()));
                left -= st.getCount();
                if (!p.getInventory().add(st)) p.drop(st, false);
            }
        }
        ctx.getSource().sendSuccess(
                () -> Component.literal("Gave " + amount + "x " + name + " (players: " + players.size() + ")"), true);
        return players.size();
    }

    private static int run(CommandContext<CommandSourceStack> ctx, Collection<ServerPlayer> players,
                           PlayerAction a, String msg) {
        for (ServerPlayer p : players) a.run(p);
        ctx.getSource().sendSuccess(() -> Component.literal(msg + " (players: " + players.size() + ")"), true);
        return players.size();
    }

    private static void say(CommandContext<CommandSourceStack> ctx, String text) {
        ctx.getSource().sendSuccess(() -> Component.literal(text), false);
    }

    private static int help(CommandContext<CommandSourceStack> ctx) {
        say(ctx, "=== Góralki commands (also /help goralki) ===");
        say(ctx, "/goralkimod help - show this list");
        say(ctx, "/goralkimod helpbook - get the Góralki Guide");
        say(ctx, "/goralkimod info - about the mod");
        say(ctx, "/goralkimod status - your addiction status");
        say(ctx, "/goralkimod give <item> [amount] [players] - (OP) items: " + String.join(", ", ITEM_NAMES));
        say(ctx, "/goralkimod addiction [players] - (OP) give addiction");
        say(ctx, "/goralkimod hunger [players] - (OP) skip to the fake hunger phase");
        say(ctx, "/goralkimod detox [players] - (OP) detox (ends addiction, grants immunity)");
        say(ctx, "/goralkimod clear [players] - (OP) reset all state");
        say(ctx, "/goralkimod find <place> - (OP) nearest " + String.join(", ", PLACES.keySet()) + " or altar (the way out of the Dream)");
        say(ctx, "/goralkimod dream [players] - (OP) go to the Dream");
        say(ctx, "/goralkimod wake [players] - (OP) wake up from the Dream");
        return 1;
    }

    /** For everybody: gives the guide to players who do not have it with them. */
    private static int helpBook(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = ctx.getSource().getPlayerOrException();
        if (player.getInventory().countItem(GoralkiMod.GUIDE.get()) > 0) {
            ctx.getSource().sendFailure(Component.literal("You already have the Góralki Guide."));
            return 0;
        }
        ItemStack guide = new ItemStack(GoralkiMod.GUIDE.get());
        if (!player.getInventory().add(guide)) player.drop(guide, false);
        say(ctx, "Here is your Góralki Guide. Right-click to read it.");
        return 1;
    }

    private static String version() {
        return ModList.get().getModContainerById(GoralkiMod.MODID)
                .map(c -> c.getModInfo().getVersion().toString()).orElse("?");
    }

    private static int info(CommandContext<CommandSourceStack> ctx) {
        say(ctx, "=== Góralki Mod " + version() + " ===");
        say(ctx, "Flavors: milk (milk bucket), chocolate (cocoa beans), nut (hazelnut from leaves), coconut (coconut from beaches).");
        say(ctx, "Recipe: paper in the corners, wafer top and bottom, red dye on the sides, flavor in the middle = 8 Góralki.");
        say(ctx, "Wafer: 2 wheat + milk bucket. Box: 8 Góralki of one flavor (and back). Recipes unlock when you pick up an ingredient.");
        say(ctx, "Coconut: hold right-click to throw it like a bow (sneak + click places it). Hits deal 3 hearts + Slowness III.");
        say(ctx, "Addiction: eat enough Góralki within the time window (see config) = fake hunger, then a crash.");
        say(ctx, "Detox: any Góralki + water bottle + steak. Slingshot: 2 sticks + 2 leads, loads a Góralki from your off hand (hit players must eat it unless crouching). Vending machine: right-click with an emerald (click with anything else to change the flavor).");
        say(ctx, "Wrapper armor: eating Góralki leaves wrappers. The more worn the armor, the better it protects.");
        say(ctx, "Coconut seeds: any axe + coconut. Plant them (or a hazelnut) on farmland.");
        say(ctx, "Shop machine: your own shop. Stock it with Góralki, set the price and collect the emeralds (right-click it).");
        say(ctx, "Bank: a dealer sells Góralki there (addicts pay more). Opening the vault chest sets off the alarm.");
        say(ctx, "Boxes: right-click a placed box with an empty hand to open it. Hopefully it's a normal one.");
        say(ctx, "Commands: /goralkimod help");
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer p = ctx.getSource().getPlayerOrException();
        for (String line : Addiction.status(p)) say(ctx, line);
        return 1;
    }
}
