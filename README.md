# Góralki

A Minecraft **Forge 1.20.1** mod about wafers, addiction and a sweet dream dimension. Current version: **1.12.7**.

| | |
|---|---|
| ![Dream Portal](docs/portal.jpg) | ![Jelly Village](docs/village.jpg) |
| ![Cathedral of the Wafer Baron](docs/cathedral.jpg) | ![Bitter Vault](docs/vault.jpg) |
| ![Honey Temple](docs/honey-temple.jpg) | ![Ice Cream Castle](docs/ice-cream-castle.jpg) |
| ![Góralki Bank](docs/bank.jpg) | ![Jelly Folk and laboratory guards](docs/people.jpg) |

- 4 flavors of Góralki, an addiction, a dealer and your own shop machine
- **The Dream:** a dimension with 13 biomes, 2 bosses, castles, villages, mines and crypts
- Laboratories: one guarded by an elite team, one abandoned
- Tamable Wafer Golems, music discs, new tools, armor and food
- An in-game guide: `/goralkimod helpbook`

What changed in each version: [changelogs](changelogs).

## Recipes (crafting table)
Recipes unlock in the recipe book as soon as you pick up any one of their ingredients. Milk Buckets give the empty bucket back.


**Góralki (x8)** - flavor in the middle decides the type:
```
Paper  Wafer  Paper
Dye    FLAVOR Dye        Dye = Red Dye
Paper  Wafer  Paper
```
| Flavor item  | Result            |
|--------------|-------------------|
| Milk Bucket  | Milk Góralki      |
| Cocoa Beans  | Chocolate Góralki |
| Hazelnut     | Nut Góralki       |
| Coconut      | Coconut Góralki   |

**Góralki Slingshot (x1)** - leads in the top corners, sticks in the middle column going down. Load a Góralki in your off hand, hold right-click and release to fire. Fires Góralki only: a player it hits is forced to eat it, unless they are crouching.
**Supercharged Góralki (x1)** - netherite ingots in the corners, wafers top and bottom, diamond blocks on the sides, Totem of Undying in the middle. 6 minutes of Saturation II, Resistance V, Strength II, Speed II and Jump Boost II, with a screen effect. Eating more extends it. When the time runs out the player dies, unless cured with an **Ultra Detox** (3 Detox + Enchanted Golden Apple + 5 Netherite Ingots).
**Wafer (x1)** - shapeless: 2 Wheat + Milk Bucket.
**Góralki Detox (x1)** - shapeless: any Góralki + Water Bottle + Steak (cooked beef).

**Coconut Seeds (x8)** - shapeless: any axe + Coconut (the axe loses 1 durability). Plant on farmland: 12 growth stages (1.5x longer than wheat), gives 1 coconut.
**Hazelnut crop:** plant a Hazelnut on farmland. Grows like wheat, gives 4 hazelnuts.
**Wrapper armor:** eating a Góralki leaves a Góralki Wrapper. Craft armor from wrappers (helmet 5, chestplate 8, leggings 7, boots 4; 150 durability each). Brand new it protects nothing, the more worn it gets the better it protects (netherite level at 1 durability left). Repair with wrappers. 9 wrappers can also be crafted into 1 iron ingot (shapeless).
**Hazelnut:** also edible (1 hunger icon, 4 saturation) but it hurts: 1 heart of damage.
**Hazelnut drops:** 30% chance (configurable) to drop from the leaves of any tree, broken or decaying (not with shears / Silk Touch).
**Throwing coconuts:** hold right-click to charge and release to throw (like a bow). A hit deals 3 hearts and Slowness III for 3 s, then the coconut lands as a block on the ground. Sneak + right-click on a block places it instead.
**Rain & storms:** new coconuts appear on beaches while it rains, but never within 30 blocks of another coconut (configurable).
**Coconut:** a small block (6x6x6, conduit-sized) that generates in patches on sand in beach biomes; break it to collect it.

## Mechanics
- Góralki: 2.5 hunger icons, 4 saturation, stack of 16, can always be eaten. If you haven't eaten one for 10 minutes: Luck I (1 min) + Regeneration I (5 s) and a pink "The Delicious Taste Melts In Your Mouth" message (only you see it).
- Eat 16 Góralki within 30 minutes (configurable) -> Góralki Addiction for 1 hour. You get the chat message "<name>: I need more Góralki" (only you see it).
- 5 minutes after your last Góralki a fake Hunger starts and drains your food bar to exactly 0 over 5 minutes (other food doesn't help). Eating a Góralki resets it.
- If the food bar hits 0: 4 hearts of damage, Nausea + Blindness + Slowness II for 30 s, and the addiction ends.
- Detox: ends the addiction, grants "Detoxed" (no addiction for 20 minutes), Nausea for 10 s.

## Extra content
- **Góralki Box** (4 flavors): craft 8 Góralki of one flavor into a placeable box (stacks to 2); put one box in the grid to get the 8 back.
- **Vending machine** (2 blocks tall): craft with 6 iron ingots, glass, dispenser, redstone. Right-click with an emerald to buy the selected flavor, right-click with anything else to change the flavor.
- **Shop machine:** shapeless vending machine + chest. The owner right-clicks it to stock Góralki, set the price (1-64 emeralds each) and collect the earnings. Customers right-click to see the next item and its price, and right-click with emeralds to buy (the first click only shows the price). Only the owner can break it.
- **Opening boxes:** right-click a placed box with an empty hand and 8 Góralki drop out. An **explosive box** (8 explosive Góralki of one flavor) looks the same, but explodes. Breaking a box instead of opening it is always safe.
- **Loot & trading:** Góralki appear in village houses, dungeons, mineshafts and treasure chests. Only the wandering trader sells them.
- **Addiction levels:** every repeat addiction needs fewer Góralki, lasts with a stronger crash (+1 heart, +10 s). Detox lowers the level by one, death resets it.
- **Symptoms:** craving messages (action bar), heartbeat sounds and nausea while the fake hunger runs.
- **Advancements:** a "Góralki" tab and a tab of the Dream, [82 advancements](docs/ADVANCEMENTS.md) together.
- **Config:** `config/goralki-common.toml` (thresholds, durations, crash damage, vending price, loot on/off).

## Commands
`/goralkimod help | info | status` (everyone)
`/goralkimod give <item> [amount] [players]` (OP)
`/goralkimod addiction | hunger | detox | clear [players]` (OP)

## Building
You need Java 17. The first build downloads Minecraft and Forge, so it takes a few minutes.

```
./gradlew build
```
On Windows: `gradlew.bat build`. The mod is then in `build/libs/goralki-1.12.7.jar`. `./gradlew runClient` starts the game with the mod.

## JEI and Jade
Support for both is built in and optional. JEI shows the trades, the bosses with their drops and notes about items. Jade shows prices, owners, altars, golems and the growth of crops. To run the game with both: `./gradlew runClient -PwithMods`.

## Structures
- **Góralki Bank:** generates in plains (and sunflower plains), a bit rarer than villages. The vault chest holds emeralds, Góralki and a chance of diamonds, gold, a Detox or a Supercharged Góralki, but entering the vault and everything you touch in it sets off the alarm and calls more guards, until the vault is empty. Players killed by the guards keep their items. A dealer trades behind the counter (addicted players pay more). Find it with `/locate structure goralki:bank`.

## The Dream (dimension)
- **Entering:** craft a Dream Altar (obsidian in the corners, wafers on the sides, an emerald block in the middle), place it and right-click it with a Supercharged Góralki. Right-click the altar in the Dream to wake up in your bed (or at the world spawn). Admins: `/goralkimod dream` and `/goralkimod wake`.
- **World:** Wafel Plains, Chocolate Forest, Milk Sea and Caramel Canyons. (and 9 more). Everything is made of blocks of the mod: also the coal, iron, gold, redstone, lapis and diamond ores, the bedrock and the water (milk).
- **Supercharged Góralki:** the 6 minutes also run in the Dream. Take an Ultra Detox with you.
- **Path:** Dream Gate ruins (overworld) -> Supercharged Góralki -> the Dream -> Sugarite gear -> Jelly Camp (map to the Baron) -> Golden Wrapper -> the Cathedral -> Baron Blade.
- **Wafer Baron:** right-click the altar in the Cathedral with a Golden Wrapper. Phase 1: melee, thrown wafers and Jelly Blobs. Phase 2 (66%): charges, quakes and falling wafers. Phase 3 (33%): Sugar Bombers and a shield that falls when his servants are dead (or after 10 seconds). 600 health. A new boss throws everybody back and waits three seconds. He never loses more than 25 health from one hit. If the arena stays empty for a minute he goes back to sleep and leaves the Golden Wrapper.
- **Finding things:** `/locate structure goralki:baron_cathedral`, `goralki:jelly_camp`, `goralki:dream_gate`.

## Góralki Laboratory (overworld)
- A small white and red building on the surface with a ladder down to three floors of maze with 34 rooms. Nine people live there. A Dream Altar is hidden somewhere.
- The test room in the middle of the second floor has an iron door (use the button), a crafting table and a chest with the ingredients of one Supercharged Góralki: 4 netherite ingots, 2 wafers, 2 diamond blocks and a totem of undying.
- **Finding it:** buy a map from the dealer (32 emeralds and a compass), or use `/goralkimod find lab` or `/locate structure goralki:goralki_lab`. New chunks only.

## Under the Dream
- **Biomes:** Cotton Candy Grove, Jelly Marsh (surface), Cream Caverns, Bitter Depths (caves).
- **Path:** Bitter Crypt (dark shrine on the surface with a ladder; map to the Vault, Bitter Key behind a cracked wall) -> Bitter Vault -> Bitter King -> Bitter Cleaver.
- **Bitter Key:** found in crypts, or crafted from 4 Bitter Shards around a Golden Wrapper.
- **Bitter King:** right-click the altar in the Vault with the key. While a Bitter Heart burns he takes only 20% of the damage. Put the 4 hearts out with a right-click or a projectile. They light up again in every phase.
- **Finding things:** `/locate structure goralki:sugar_mine`, `goralki:bitter_crypt`, `goralki:bitter_vault`.

## Portal, guide and flavors
- **Dream Portal:** a frame of Chocolate Bricks, inside 2x3 to 12x12 (corners optional). Right-click it with a Supercharged Góralek, then stand in it for 3 seconds. You wake up in the portal you came through.
- **Góralki Guide:** `/goralkimod helpbook`, or crafted from a book and a wrapper. English only. All commands: `/help goralki`.
- **Flavors:** all give the same taste bonus (Luck and Regeneration, once in 10 minutes). Explosive Góralki give none.
- **Anti-Detox:** Detox, Fermented Spider Eye and sugar. Ends the immunity after a Detox.

## Friends, guards and music
- **Inhabited laboratory:** guards (60 health) and a Captain (120 health) attack every player. Rich loot.
- **Abandoned laboratory:** monsters and poorer loot. `/locate structure goralki:abandoned_lab`.
- **Wafer Golem:** give it a Góralek to tame it (about one in three). Empty hand: follow or guard (16 blocks). Wafers repair it.
- **Jelly Village:** `/locate structure goralki:jelly_village` (in the Dream). Jelly Folk trade for Sugarite.
- **Music discs:** waltz, boogie and march. The music was made for this mod.
- **Supercharged Góralek:** 1-10% in chests, 25-35% from bosses, or crafted (both laboratories have the ingredients).

## Ores and new places (1.9.0)
| Ore | Where | What for |
|---|---|---|
| Amber | Honeycomb Hills, Caramel Grotto | Amber Hammer (mines 3x3), lamps |
| Frostmint | Ice Cream Peaks, Rock Candy Hollows | Frostmint Sword (freezes), Mint Candy (Haste) |
| Nougatite | everywhere below y -12, very rare | the best tools and armor of the Dream |

Structures: `wafer_windmill`, `ice_cream_castle`, `honey_temple`, `licorice_manor`, `caramel_foundry`, `rock_candy_geode`, `nougat_shrine` (all `goralki:`), or `/goralkimod find windmill | castle | hive | manor | foundry | geode | nougat`.
