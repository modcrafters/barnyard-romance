# Barnyard Romance

A Minecraft Java mod for Fabric, NeoForge and Forge that adds male/female animals, sex-based size and visuals, realistic breeding rules, pregnancy, and food-driven pregnancy progress, inspired by classic TerraFirmaCraft, working for vanilla farm animals, working animals, dogs and cats, and for other animals a pack opts in (see [Which species are tracked](#which-species-are-tracked)).

Animals get a saved sex and a sex-based `minecraft:scale` (on 1.20.1, the mod's own stand-in for it, see [1.20.1 differences](#1201-differences)). Wild animals are only S or M. A baby takes the average of its parents and has a chance to come out one band larger, so L and XL come from breeding. The tooltip shows S, M, L, or XL. A small animal drops 2–3 meat and a large one drops 8–9. A wolf bites and lasts by its size: the smallest female bites for 1 with half a vanilla wolf's health, a wolf halfway between the sizes is a vanilla wolf, and the largest male bites for 8 with half again the health; damage taken is unchanged. Looking at an animal also shows the tooltip above it. A male and a female breed into a pregnancy instead of an instant baby; only the female falls in love, and the mod finds her a male (see [Rival males](#rival-males)). The default lasts one Minecraft day (20 real minutes) and the litter size is 1; both are set in `config/barnyard_romance.json`. Time skipped by sleeping or with `/time add` counts towards a pregnancy too, even for an animal that was unloaded at the time. Food-driven progress is not in yet.

The sizes come from `femaleScale`, `maleScale` and `scaleVariation` in `config/barnyard_romance.json`, 0.87, 1.13 and 0.1 on a new install; an existing install keeps the numbers already in its file until you edit them. Changes need a restart. When the numbers change, every animal keeps its size band and grows or shrinks to match.

## Bellies and horns

These change only how animals are drawn, on the client. Nothing new is saved or sent.

- **Pregnant belly:** a pregnant female gets wider as her pregnancy goes on. Her height, length and hitbox stay the same. She starts to widen at `bellyStart` (default 0.4, so 40% of the way through) and ends `bellyMaxWiden` wider (default 0.15). Both keys go in `config/barnyard_romance.json`, either at the top level or in a species entry.
- **Horns:** rams, bulls and billy goats have horns. Ewes, cows and nanny goats sometimes have small ones. Babies have none. Horns appear when an animal turns young and grow until it is an adult. Vanilla's own cow and goat horns are hidden on animals the mod draws horns for.
- **Switches:** `config/barnyard_romance-client.json` has `belly` and `horns`, both `true` by default. Turning `horns` off brings back exactly what vanilla draws. Changes need a restart.

### Horn files

Horn shapes are resource pack files at `assets/<namespace>/barnyard_horns/<name>.json`. The mod ships `cattle.json` (cows and mooshrooms), `sheep.json`, `goat.json` and `wooly_cow.json` (Meadow's wooly cow, drawn from Meadow's own skin, so it does nothing without Meadow). To change one, put a file with the same namespace and name in a resource pack. To give a modded animal horns, add a new file that names it. The animal also needs to be tracked by the mod, so it must have a sex.

```json
{
  "entities": ["examplemod:yak"],
  "attach": "head",
  "offset": [0, 0, 0],
  "texture": "examplemod:textures/entity/yak_horns.png",
  "texture_size": [32, 32],
  "female_chance": 0.5,
  "hide": ["head/horns", { "part": "head", "size": [1, 3, 1] }],
  "male": [
    {
      "pivot": [-4, -3, -4], "rotation": [0, 0, 10], "side": "right", "mirror": true,
      "cubes": [ { "from": [-4, -1, -1], "size": [4, 2, 2], "uv": [0, 0], "inflate": 0 } ],
      "children": [ { "pivot": [-4, 0, 0], "rotation": [0, -25, 25], "cubes": [ { "from": [-3, -1, -1], "size": [3, 2, 2], "uv": [0, 4] } ] } ]
    }
  ],
  "female": []
}
```

- Every number is in model pixels or degrees, like vanilla model code and Blockbench.
- `attach` is the model part the horns hang from, as a `/`-separated path from the model's root. `offset` moves the horns' centre, for heads that are not centred on x = 0 (a goat's head is at −0.5).
- `attach` can also be a list, tried in order: the first part the model has wins, and each entry carries its own offset, as in `"attach": [{ "part": "body/EMF_body/EMF_head2", "offset": [0, 7, 6] }, { "part": "head", "offset": [-0.5, 0, 0] }]`. A plain path in the list has no offset. With a list, leave out the top-level `offset`. The shipped files put Fresh Animations' head first, since Entity Model Features draws its real head there and leaves vanilla's `head` empty.
- A part has a `pivot` and a `rotation` (applied Z, then Y, then X), cubes placed relative to the pivot, and optional `children` placed relative to it. Each horn part grows from its pivot.
- `mirror: true` adds the same part mirrored onto the other side, so each pair is written once. `side` (`left` is +X, the animal's own left) lets a goat that has lost one horn skip that side.
- A female has horns when a fixed random number from her UUID is below `female_chance`, so she keeps the same horns for life.
- `hide` lists vanilla horns (and a resource pack's, such as Fresh Animations') to hide whenever the mod draws this animal's horns. It takes either a part path or the cubes of one part matching `size` (and `from`, if given). Entries a model doesn't have are ignored, so one list can cover every variant on every version.
- Models built some other way, such as GeckoLib, can't take horns from these files. A file whose `attach` parts are all missing logs one warning and draws nothing.

### Head files

The herd book's close-ups frame the animal's head. Files at `assets/<namespace>/barnyard_heads/<name>.json` say where it is: `{ "entities": ["examplemod:yak"], "head": ["body/neck/head", "head"] }`. The first path the model has is framed, with everything under it. Files that name the animal come first, then files without `entities`, which are for every animal. The mod ships `default.json`, which tries Fresh Animations' heads before vanilla's `head`. A model with none of the paths frames every part named `head`.

## Looking after animals

Familiarity, from sneak-feeding, doesn't last on its own. Each day an animal goes without food it loses 5%, and each milking or shearing costs 5%, since animals don't much enjoy them. Feeding every day never loses anything. A female that went hungry yesterday gives no milk today, and like any day she isn't milked it counts towards her drying up. **Dairy Mash** (a bowl, grains, a root and any milk bucket; you get the bowl back) starts a dry, familiar female's milk for three days (`milkKeepsFlowingTicks`); milking keeps it going from there. A pack can give any food file `"startsMilk": true` in its effects to do the same as an ordinary meal. Babies don't go hungry while they're nursing.

Tamed wolves, cats and horses never go wild again. Below the familiarity threshold they're **grumpy**: a horse rears instead of letting you on, a cat or wolf won't sit or stand when told, and a grumpy wolf sits down and watches while you're attacked within 16 blocks (`sulkRange` in `tuning`). A grumpy pet still follows you and still fights back when it's attacked itself. Feed it back above the threshold to win it back. However a pet is tamed, it starts a week's hunger above the threshold, and so do pets tamed before this change.

Animals that shy away from players, such as rabbits or Naturalist's deer, stop running from you once they're familiar. Before that, they hold still if you sneak up holding food they eat.

Goats don't long-jump, so a fence holds them like any other animal. Vanilla's goats leap to spots they can't walk to, which takes them over a fence. To bring the jump back, set `goatLongJumps` in `config/barnyard_romance.json` to `true`. Goats left out of the mod always jump.

Sheep spawn white, their lambs are white whatever colour their parents are, and dye does nothing on them. Set `colouredSheep` to `true` to bring back vanilla's coloured sheep and lambs that mix their parents' colours, and `sheepDyeing` to `true` to dye sheep again. Sheep that are already coloured keep their colour until they're washed: a water bucket used on a coloured sheep washes it white and comes back empty, whatever these settings. Sheep left out of the mod keep vanilla's colours and dye, and don't wash.

The losses are `familiarityHungerLoss`, `familiarityMilkingCost` and `familiarityShearingCost` in the config's `tuning` block (0 turns one off).

### Wild-caught animals

An animal first won over as an adult stays a little wild. Livestock top out at 40% familiarity, and wolves, cats and the horse family, who live closer to you, at 80%. Animals first fed while they're young, including every one born to your own animals, can reach 100%. Which kind an animal is gets settled the first time it gains any familiarity, and never changes after. The card above it shows "Wild: max 40%" under the familiarity bar, and the herd book notes it on the animal's page.

Below 50% familiarity an animal sometimes won't be milked or sheared: one try in five, it refuses. That try is spent until midnight, and it costs no familiarity. Shears from a dispenser get the same answer. Wild-caught livestock never get past 40%, so they always carry that risk.

| Key (`tuning`) | Default | Meaning |
|---|---|---|
| `wildFamiliarityCap` | 0.4 | Highest familiarity for wild-caught livestock (1 turns the cap off) |
| `wildPetFamiliarityCap` | 0.8 | Highest familiarity for wild-caught wolves, cats and the horse family |
| `refusalBelow` | 0.5 | Below this familiarity, milking and shearing can be refused |
| `refusalChance` | 0.2 | Chance of a refusal per try below that line (0 turns refusals off) |

A cap below `familiarityThreshold` (0.3) means wild-caught animals can never breed or give milk or wool.

## Rival males

Only females fall in love. Feed a familiar female and she goes into love as before; feeding a male never does. She is then matched with a grown, familiar male of her kind within 16 blocks who can walk to her (a fence or a wall keeps him out), and only he is put in love, quietly, with no hearts. Horses still pair with donkeys for mules.

**Vigour** is a male's mating energy, shown on the card while you sneak, in the herd book and in Jade. A male fed yesterday starts the day at 100%, and one who missed yesterday is filled by his first meal today. Otherwise what he has left carries over. Each mating costs 30%, so a fed male can mate three times a day, and each fertilized egg costs a rooster 15%, about six eggs a day. A male who has eaten neither yesterday nor today can still mate on what he has left, but each mating also costs him a heart (half a heart per egg), and he won't mate at all if it would leave him with less than half a heart: nobody kills himself for love. Males get no breeding rest: Vigour is their only limit.

**Fights.** When two or more such males are around a female in love, the males are taken closest first, two at a time, and each pair has an even chance to fight. A pair that fights is out of it, and the next two get their turn. The first male left on his own, or the closer of a pair that doesn't fight, mates with her. So with three, two may fight while the third mates with her; with four, both pairs may fight and the winner who's first done gets her. Rivals butt heads until one of them dies, the bigger one hitting harder, and her love waits for the winner. Livestock fight: cows, mooshrooms, sheep, goats, pigs, rabbits and chickens, and Naturalist's deer, boar, ducks, turkeys and ostriches. Pets (wolves, cats, the horse family, llamas and camels) and everything else never do, unless a species entry says `"fights": true`.

- **Roosters** that can reach each other fight now and then without a hen, one day in four per pair, wild or yours. Other wild males fight too, one day in twenty per pair, but only when both are wild. Your own familiar males only fight over a female. Fights only happen near players, while the animals are loaded.
- **Stopping a fight:** walk up within 8 blocks with food either of them eats, in either hand, or take it out once you're close, and two familiar males stop and leave each other alone for an in-game hour, time to move one. Food you were already holding when the fight started doesn't count, so feeding a cow and standing by doesn't call off the fight over her; put it away and take it out again. A fight with a wild male can't be stopped.
- Nobody else is hurt, and the fighters ignore you unless you hit one. An animal killed in a fight is noted in the herd book as "Killed by a rival".

**Stud Mash** (two grains, a root, a berry and a gunpowder) gives a grown, familiar male back half his Vigour, up to 100%. Like the other superfoods it skips the once-a-day rule. It isn't a meal: it doesn't count as feeding him and doesn't heal him. A pack can give any food file `"vigour": 0.5` in its effects to do the same.

| Key (`tuning`) | Default | Meaning |
|---|---|---|
| `vigourPerMating` | 0.3 | Vigour one mating costs a male |
| `vigourPerEgg` | 0.15 | Vigour one fertilized egg costs a rooster |
| `hungryMatingHealth` | 2.0 | Health a mating costs a hungry male |
| `hungryEggHealth` | 1.0 | Health a fertilized egg costs a hungry rooster |
| `matingRange` | 16 | Blocks around a female in love where males count, and between roosters or wild males that fight on their own (older configs call it `rivalRange`, which still works) |
| `rivalFightChance` | 0.5 | Chance two males fight over a female (0 turns it off) |
| `roosterFightChance` | 0.25 | Chance a day that a pair of roosters fight |
| `wildFightChance` | 0.05 | Chance a day that a pair of wild males fight |
| `fightStopRange` | 8 | Blocks within which arriving with food in hand stops a fight between familiar males |
| `fightTruceTicks` | 1000 | Ticks two stopped fighters leave each other alone |

A species entry's `fights` (true or false) says whether its males fight at all.

## Egg layers

Chickens lay eggs instead of breeding. Seeds feed them and win familiarity like any other food, but never put them in love.

- **How many:** each day an adult hen lays 1 egg if she's S or M and 2 if she's L or XL, one more if she's familiar, and none on a day after she went hungry. She lays them all together at a random time between sunrise and sunset, and the count starts again at midnight.
- **Where:** when her eggs are due, a hen looks for a **Nesting Box** within 16 blocks that she can walk to, that no other hen is sitting in and that has room. She walks over and goes in for a quarter of an in-game hour, plus five minutes for each egg after the first, and leaves them all in the nests. Any that don't fit are left in front of the box. With no box, or while she's on a lead, she lays on the ground, like vanilla.
- **Fertilized eggs:** an egg laid in a box is a **Fertilized Egg** if an adult rooster within 16 blocks can walk to her and has the Vigour for it (15% an egg; see [Rival males](#rival-males)). The closest one is the father, and pays when she goes to the box. A spent rooster leaves the rest of her eggs plain. Eggs laid on the ground are always plain and cost him nothing.
- **Hatching:** a fertilized egg left in a box hatches after about a day (sooner from a heavier hen). The chick inherits from both parents like a calf and joins its mother's herd books. Time skipped by sleeping or with `/time add` counts too.
- **Wild eggs:** taking a fertilized egg out of its box, any way at all, makes it a **Wild Fertilized Egg**. It forgets its parents and its countdown, and stacks to 16 with other wild eggs of its kind. Put back in any box, it starts a fresh countdown, as if from an average hen, and hatches a chick sized like one met in the wild, with no parents and no herd book. The tooltip of an egg still in its box warns you.
- **Throwing:** plain eggs never hatch. A fertilized egg, wild or not, hatches one time in eight, into a small, light chick with no known parents.
- **Roosters** are bigger than hens and wear a red comb and big wattles. Hens have no comb.

The **Nesting Box** is planks in a U with wheat in the middle. Right-click it to see its sixteen nests: a fertilized egg has a nest to itself with its countdown underneath, plain eggs pile up to 16, and a sitting hen's nest is marked. You can take any egg out and put fertilized eggs back, but only hens add plain eggs. Hoppers underneath take plain eggs only. Breaking the box drops all its eggs, including the ones a sitting hen was about to leave, and lets her out.

Fertilized eggs in a box never stack, as each remembers its own parents; wild ones stack to 16. Both count as eggs in recipes, so a cake can use one.

In the herd book, each adult hen has an egg icon for tomorrow: speckled for fertilized eggs, plain for plain ones and black for none. Its tooltip, and her page, say how many and why they're not better: not fed today, no rooster nearby, the rooster hasn't eaten today, no nesting box with room nearby, or not familiar (one egg fewer). The rooster and the box are checked around her when the book last saw her.

Each species entry can have an `eggs` block: `enabled`, `plainEgg` (an item id), `hatchTicksMin`, `hatchTicksMax`, `smallPerDay`, `largePerDay`, `happyBonus`, `boxRange`, `roosterRange` and `thrownHatchChance`. Chickens lay by default. Another bird lays once its entry has `"eggs": { "enabled": true, "plainEgg": "somemod:duck_egg" }`.

## Seasons

With [Serene Seasons](https://modrinth.com/mod/serene-seasons) installed, animals feel the year. Seasons nudge the farm, never stop it: every winter rule is a chance, or something you can prevent or cure. Without a seasons mod nothing here happens. Tropical biomes (Serene Seasons' wet and dry seasons) and dimensions without seasons have none.

- **Warm spots:** a spot is warm when it's near a light: block light of at least 9, about five blocks from a torch. A lit barn or coop shelters your animals from the cold.
- **Winter:** a female fed into love may refuse for the day (one time in four); she still eats, and you can try again after midnight. A kid born, or an animal sheared, somewhere that isn't warm is **Chilled**. A hen that isn't warm, with no warm nesting box in reach, lays nothing on half her winter days.
- **Chilled:** the animal moves a lot slower and shows frozen hearts. A Chilled kid grows more slowly, and a Chilled adult gives less milk and wool and recovers fertility more slowly. A shearing chill ends when the wool grows back.
- **Warming Tonic:** a honey bottle, sweet berries and a grain make one. Feed it to a Chilled animal once a day; three days of it (on any days) cure the chill. A dose counts as the day's meal and hands back the glass bottle.
- **Frail:** a kid that grows up still Chilled is Frail for life: one size letter smaller, with less health, fertility and Vigour. Its size is passed on to its young the usual way; the rest isn't.
- **Hardy:** a kid born in early summer grows faster, shows golden hearts, and grows up Hardy: more health, fertility and Vigour for life, at the same size.
- **The rest of the year:** in autumn males are in rut, fighting more often and spending less Vigour on a mating. Spring's first shearing gives half again as much wool, and summer's a quarter less. Milk flows more in spring and early summer, and less in winter. In spring fertilized eggs hatch sooner and thrown ones more often.

The herd book, the card and Jade say when an animal was born in early summer or winter, whether it's Chilled (with its tonic days) and whether it's Frail or Hardy.

The config's `seasons` block has an on/off switch for the feature and for each rule (`refusal`, `chill`, `eggs`, `summerBorn`, `rut`, `wool`, `milk`, `hatching`), each rule's numbers, and `warmLight`. A species entry's `"seasons": false` keeps the seasons away from that species.

## Feeding blocks

Five blocks feed your animals when you can't:

| Block | Feeds | Made from |
|---|---|---|
| **Bird Feeder** | chickens and parrots, and Naturalist's ducks and turkeys | a stick, seeds and planks |
| **Trough** | rabbits | wooden slabs |
| **Feeder** | pigs and goats, and Naturalist's boar | planks around a hay bale |
| **Manger** | cows, mooshrooms, sheep, the horse family, llamas and camels, and Naturalist's deer and ostriches | slabs and planks around a hay bale |
| **Pet Bowl** | wolves, cats and ocelots | bricks |

Each block's tooltip lists the animals it feeds, from its `barnyard_romance:feeds_from/<block>` entity tag, so other mods' animals show up when those mods are installed and a data pack that moves animals between blocks changes it too.

Each takes any ordinary food one of its animals eats, by hand, from a hopper or from pipes; superfoods are for feeding by hand. Its herd is the familiar animals of its kinds within 16 blocks (`feederRange`) that can walk to it. Each morning from sunrise they come over a few at a time, nearest first, and each eats one item: it stands a few seconds with its head down, crumbs at its mouth, then wanders off to make room. A pet told to sit within two blocks of its bowl eats where it sits.

A meal from a block is the animal's meal for the day. It heals, keeps hunger away and keeps milk, eggs and Vigour coming, but it never wins familiarity, puts an animal in love or does what a superfood does: that takes your hand. The herd book says which block fed an animal today, with a half drumstick in its list.

While you're away the block keeps feeding. When you come back, the days you missed are settled in order, the food it held shared evenly among its herd day by day, and the days it ran out count as hungry ones.

You can see how full a block is: its food rises and falls through four levels, full at two days' food for its herd (one item is one animal's meal). A comparator reads it too, as it reads a chest. All but the Bird Feeder face you when placed. The Manger and the Feeder are as tall as a fence to livestock, so nobody climbs onto them; you can step over a Pet Bowl, and a chicken may hop onto its feeder.

**Going hungry.** An animal you've won over loses half a heart for each day it goes without food, but never drops below half a heart, and loses 5% familiarity as before. One neglected down to under 10% familiarity may jump the fence one day, one chance in ten, and run off: its herd book page says it ran away, and you can win it back with food. Tamed pets never run off, and nor does an animal on a lead or being ridden.

| Key | Default | Meaning |
|---|---|---|
| `hunger.hurts` | true | Whether hungry animals lose health |
| `hunger.dailyDamage` | 1.0 | Health lost for each hungry day |
| `hunger.minHealth` | 1.0 | Hunger never takes an animal below this |
| `hunger.catchUp` | `EVERY_DAY` | What days away from a pen do: all of them count, `ONE_DAY` only one, or `NONE` |
| `tuning.feederRange` | 16 | Blocks a feeding block's herd can be from it |
| `tuning.escapeBelow` | 0.10 | Familiarity under which a neglected animal may run off |
| `tuning.escapeChance` | 0.10 | Chance a day that it does (0 turns it off) |
| `tuning.birdFeederFullDays`, `troughFullDays`, `feederFullDays`, `mangerFullDays`, `petBowlFullDays` | 2 | Days of food for its herd that show as full (1 to 365); only the look, not how much it holds |

A pack can move a species to another block with the entity tags `barnyard_romance:feeds_from/<block>`.

## Naturalist

With [Naturalist](https://modrinth.com/mod/naturalist) installed, four of its creatures count as livestock. They get sexes, sizes and familiarity, and males are only different in size.

| Creature | How young arrive |
| --- | --- |
| Boar | Pregnancy, like cows and pigs |
| Duck, turkey | Eggs in a Nesting Box, like chickens |
| Ostrich | Naturalist's own eggs, but it takes a male and a female |

Ducks and ostriches tame through familiarity, like wolves and cats, instead of Naturalist's chance when feeding their young. Food doesn't breed ducks or turkeys. To raise more, you need a Nesting Box and a male nearby, as with chickens. Ducks lay duck eggs and turkeys lay ordinary eggs. A thrown duck egg doesn't hatch a duckling, as a thrown chicken egg doesn't; a pack that switches ducks off gets Naturalist's hatching back.

On Minecraft 1.20.1, use Naturalist 2.0.8 or newer: 2.0.7 crashes the game at start. Barnyard Romance is tested with 2.0.9 there, which also fixes joining a server.

Naturalist's other creatures, deer included, are left alone, along with any it adds later. To include one, give it a species entry with `"enabled": true`, or add it to the `barnyard_romance:included` tag. To leave one of the four out, list it in `exclude`.

## Which species are tracked

Only these species are tracked by default:

- Vanilla farm animals: cow, mooshroom, sheep, goat, pig, chicken, rabbit and hoglin.
- Vanilla working animals: horse, donkey, mule, llama, trader llama and camel.
- Vanilla dogs and cats: wolf and cat.
- Naturalist's boar, duck, turkey and ostrich, when Naturalist is installed.
- Animals from the farm-animal mods below, when each is installed.

| Mod | Animals | Loaders |
| --- | --- | --- |
| [Untitled Duck Mod](https://modrinth.com/mod/untitled-duck-mod) | Duck, goose | Forge 1.20.1, NeoForge 1.21.1, NeoForge and Fabric 26.3 |
| [Friends&Foes](https://modrinth.com/mod/friends-and-foes) | Moobloom (crab and penguin stay untracked) | Forge 1.20.1, NeoForge 1.21.1, NeoForge and Fabric 26.3 |
| [Let's Do] [Meadow](https://modrinth.com/mod/lets-do-meadow) | Water buffalo, wooly cow (highland, umbra and warped) | Forge 1.20.1, NeoForge 1.21.1 |
| [Autumnity](https://modrinth.com/mod/autumnity) | Turkey | Forge 1.20.1, NeoForge 1.21.1 |
| [Environmental](https://modrinth.com/mod/environmental) | Duck, yak | Forge 1.20.1, NeoForge 1.21.1 |

On 1.20.1 they're tested with Untitled Duck Mod 1.7.0-fix, Friends&Foes 5.0.5, Meadow 1.3.25, Autumnity 5.0.2 and Environmental 4.1.2.

Birds lay in a Nesting Box like chickens, and the mods' own egg timers, breeding foods and thrown-egg hatching give way to Barnyard Romance's. Cattle-like animals (moobloom, water buffalo, wooly cows, yak) give milk, fight and eat from a manger, and wooly cows and yaks are sheared by the usual rules. Wooly bulls wear bigger Highland horns, most wooly cows none and one in four a pair of small nubs. A pack that switches one of these animals off gets the mod's own behaviour back.

Wild animals such as foxes, ocelots, pandas, polar bears, bees and parrots, and every animal from another mod, stay vanilla unless a pack opts them in. A mod or data pack adds animals to the entity tag `barnyard_romance:included` to opt them in, and a pack can also give a species entry `"enabled": true`.

To leave a species vanilla, set `"enabled": false` in its species entry. To leave out many, list them in `exclude`, by id or a whole mod: `"exclude": ["minecraft:cow", "somemod:*"]`. A mod or data pack can add its animals to the entity tag `barnyard_romance:excluded` instead.

The rules run in this order, and the first that applies decides:

1. The species entry's `enabled`, true or false.
2. The `exclude` list and the `barnyard_romance:excluded` tag: the animal is left out.
3. The `barnyard_romance:included` tag: the animal is tracked.
4. The built-in list above.

Excluding never wipes what the mod saved on an animal, so turning a species back on brings it all back. While it's left out, the animal breeds, grows and looks the way vanilla or its own mod has it: back to its normal size, with no stats on show, and a pregnancy it was carrying waits until the species is turned back on.

A breeding ladder shows only for a species that is tracked. The limit: a species switched on only by the `included` tag gets no ladder, and one excluded only by the tag keeps its ladder.

### Species settings: stew and shearing

Besides `milk` (see below), a species entry has two more switches:

- `"stew": true` puts the animal's own bowl interaction under Barnyard Romance's rules: it turns the bowl away from an unfamiliar animal, and it costs familiarity like milking does. Vanilla's mooshroom and Friends&Foes' moobloom have one built in. The setting doesn't make an animal that gives no stew give some, and `"stew": false` leaves the bowl to vanilla or the mod.
- `"shearing"` is on for every tracked animal that can be sheared: it is once a day, costs familiarity, and the animal can refuse. `"shearing": false` leaves shearing entirely to vanilla or the mod.

## Milk

Which items milk a species, and what they become, is a species setting: a `milk` list of entries, each with a `bucket` (the item in hand: an item id, or `#` and an item tag such as `#barnyard_romance:pails`), a `result` (the item you get, an item id) and an optional `sound`. Built in, a bucket milks cows, mooshrooms, mooblooms, water buffalo and yaks into milk, goats into goat milk and sheep into sheep milk. Meadow's wooden bucket milks cows, mooshrooms, mooblooms, goats and sheep into the matching wooden milk buckets, water buffalo into wooden buffalo milk and wooly cows into their variant's wooden milk (these entries only count when Meadow is installed). Wooly cows take the wooden bucket and pails but not the iron bucket, and yaks only the iron bucket. Other species give no milk. With Meadow installed, its wooden bucket follows these rules on every animal that has them, and a `milk` list that leaves it out closes it on that species.

A `milk` list in a species entry replaces the built-in one, it doesn't add to it. An item that milks some species but isn't in this species' list does nothing at all on it, never vanilla's milking, so the wooden bucket can be taken off cows:

```json
{
  "species": {
    "minecraft:cow": {
      "milk": [ { "bucket": "minecraft:bucket", "result": "minecraft:milk_bucket" } ]
    },
    "minecraft:pig": {
      "milk": [ { "bucket": "minecraft:glass_bottle", "result": "minecraft:honey_bottle", "sound": "minecraft:item.bottle.fill" } ]
    }
  }
}
```

An empty list (`"milk": []`) stops a species giving milk. A list entry that is missing its `bucket` or `result` is skipped and logged. When a held item matches several entries, one naming the item itself comes first, then one naming a tag it's in, wherever each is in the list. Without `sound`, the entry makes a goat's milking sound for goats and a cow's otherwise.

Pails carry milk in bulk; see [Pails](#pails).

### For mod authors

To have Barnyard Romance track your mod's animal, add it to `barnyard_romance:included` (`data/barnyard_romance/tags/entity_type/included.json`, with `"replace": false`). To tell males apart by their horns, also ship an `assets/<namespace>/barnyard_horns/<name>.json` that names the animal under `entities`; see `assets/barnyard_romance/barnyard_horns/cattle.json` for an example.

## Pails

Pails carry milk in bulk. A Wooden Pail holds 2000 ml, a Copper Pail 3000 ml and an Iron Pail 5000 ml, each of one fluid at a time, and a bucket is 1000 ml. Craft one with a stick above a V of planks, copper ingots or iron ingots. A pail's tooltip says what it holds, and its item bar shows how full it is, in the colour of its milk. Pails stack to one.

**Custom metal pails** use a `barnyard_romance:pail_shaped` recipe under `data/<namespace>/recipe/` in a data pack. Use `pail` in place of `result`, with a material ID, a `#RRGGBB` tint and a `copper` or `iron` variant. The variant supplies the shape, registered item and capacity. The recipe gives the stack its own name and tint. The Copper and Iron Pail recipes use this type too, with `minecraft:copper` and `#FF9C70`, and `minecraft:iron` and `#CCD1DE`. A pack can replace them at `data/barnyard_romance/recipe/copper_pail.json` and `iron_pail.json`. A pail from the creative tab or `/give` has no name or tint of its own, so it uses the item's name and its variant's default tint, which match the built-in recipes. This example crafts a 5000 ml Lead Pail from `examplemod:lead_ingot` on 26.3.

```json
{
  "type": "barnyard_romance:pail_shaped",
  "pattern": [" S ", "M M", " M "],
  "key": {
    "S": "minecraft:stick",
    "M": "examplemod:lead_ingot"
  },
  "pail": { "material": "lead", "tint": "#456578", "variant": "iron" }
}
```

On 1.21.1, write the ingredients as objects such as `{ "item": "examplemod:lead_ingot" }`. To translate a material name in a resource pack, use a key such as `pail_material.barnyard_romance.minecraft.lead` for `lead` or `pail_material.barnyard_romance.examplemod.lead` for `examplemod:lead`.

**Milking:** use a pail on an animal to milk it by the same rules as a bucket, in either hand and in creative mode too. Each milking adds 1000 ml: cows, mooshrooms, mooblooms, water buffalo and yaks give cow milk, goats goat milk and sheep sheep milk, and plain wooly cows give cow milk (a warped wooly cow gives a pail nothing). A pail that is full, or holds another milk, says so and leaves the animal alone, so it costs no milking, no familiarity and no chance to refuse. A species' `milk` list is searched for an entry naming that pail, then for `#barnyard_romance:pails`, then for `minecraft:bucket`, and the milk bucket the entry gives is poured in as its fluid; a pail does nothing on an animal whose milk has no fluid in `barnyard_romance:pail_fluids`.

**The pail's window:** use a pail in the air, or on a block or animal that doesn't take it, to open its window. It shows what the pail holds and has one slot, which takes any fluid container: a bucket, another pail, or another mod's tank item. An empty container fills from the pail with as much as it takes, so an empty bucket takes 1000 ml out as a bucket of that milk, and an empty pail takes all it has room for. A container holding a milk the pail takes (any milk it takes, if the pail is empty) pours into the pail as much as fits and keeps the rest, so a milk bucket pours its 1000 ml in and comes back empty. To top up a container that already holds some milk, hold it and put the other one in the slot. A container only goes in when some milk would move, so a bucket needs a whole 1000 ml, and a stack goes in one at a time. In creative mode the pail still gains or loses the milk, but the container stays as it went in. **Pour out** empties the whole pail on the spot, with no confirmation, and the milk is gone; it works even on a fluid a pack has taken out of the tag. Closing the window gives back what's in the slot, and the window closes if the pail leaves your hand.

A pail takes the fluids in the `barnyard_romance:pail_fluids` fluid tag: cow, goat and sheep milk. Goat and sheep milk are fluids of their own, `barnyard_romance:goat_milk` and `barnyard_romance:sheep_milk`, and both are in `c:milk`. Cow milk is NeoForge's own milk fluid (`minecraft:milk`) on NeoForge, which Barnyard Romance switches on, and `barnyard_romance:milk` on Fabric. None of them can be poured out into the world. A pack can add a fluid to the tag with `"replace": false`.

Other mods' tanks and pipes see a pail as a fluid container, through NeoForge's fluid capability or Fabric's Transfer API. They can fill it with a fluid from the tag, up to its capacity and never with a second fluid, and drain what it holds, even a fluid a pack has since taken out of the tag. A millilitre is a millibucket. On Fabric, which counts 81 droplets to the millilitre, only whole millilitres move. Goat and sheep milk buckets, and on Fabric vanilla's milk bucket too, empty into a tank as 1000 ml and leave an empty bucket, and a tank fills an empty bucket with any of the three milks.

**Milk conversion:** `milkConversion` in `config/barnyard_romance.json` is `false` by default. Turned on, a recipe turns a single goat milk bucket, sheep milk bucket or any other milk bucket in `c:buckets/milk` into a vanilla milk bucket, with nothing left over: the bucket it came in isn't handed back. Vanilla's own milk bucket and the pails don't convert. Needs a restart.

## Herd book

Craft a **Herd Book** from a book and a wheat, then use it on familiar animals to add them. Use it in the air to read it: it keeps a live list of your herd, from anywhere, with feeding, pregnancy, milk and family at a glance. Newborns join their mother's books by themselves. An animal whose species isn't tracked any more (see [Which species are tracked](#which-species-are-tracked)) stays in the book with its name and family, but its page says "Not tracked" instead of its status; its record comes back the day the species is switched on again.

**Copies:** a herd book with a herd, a book, a feather and an ink sac, anywhere in the crafting grid, make a copy, and the herd book stays in the grid. The copy is the same herd, not a snapshot: an animal added or removed with either book shows in both. Give one to someone you farm with, or keep a spare in a chest. Each book's tooltip shows its herd's mark, such as "Herd 3FA2C1", which its copies share. A new book with no animals yet has nothing to copy.

Sneak while looking at an animal to see all its stats on the card above it. Using the book on an animal that's already in it opens the book at that animal's page, which runs over several leaves for a long entry. With [Jade](https://modrinth.com/mod/jade) installed, the stats show in Jade's tooltip instead of the card.

**Herd Sticks:** `herdSticks` in `config/barnyard_romance.json` is `false` by default. Turned on, it shows the Herd Sticks in the creative tab and the `/barnyard familiarity` and `/barnyard pregnancy` commands that hand them out. Needs a restart.

## Translations

All of the mod's text is in `assets/barnyard_romance/lang/en_us.json`. To translate it, copy that file to your language's code (for example `de_de.json`) and translate the values. Leave the keys and the `%s` placeholders as they are. The file can go in the mod or in a resource pack.

## Versions

| Minecraft | Loader |
| --- | --- |
| **26.3** | Fabric (needs Fabric API) or NeoForge |
| **1.21.1** | NeoForge |
| **1.20.1** | Forge 47.1+ (also NeoForge 1.20.1) |
| **1.12.2** | Forge 14.23.5 (the core animal loop; see [1.12.2 differences](#1122-differences)) |

### 1.21.1 differences

- Pigs eat silently: their eating sound only came after 1.21.1.
- The card above an animal is placed with the FOV setting and the camera, so it doesn't follow view bobbing or zoom mods.
- The herd book has no head close-ups.

### 1.20.1 differences

The 1.20.1 jar is for Forge 47.1 or newer, and it also loads on NeoForge 1.20.1. It differs from the newer versions in these ways:

- Minecraft 1.20.1 has no scale attribute (it came in 1.20.5), so the mod sizes animals' bodies, hitboxes, shadows and riders' seats with its own hooks. If another mod that resizes entities clashes with them, set `visibleSize` in `config/barnyard_romance.json` to `false`. It's `true` by default, and only the 1.20.1 config has it. Off, every animal on the server looks and takes up room as in vanilla, for every player on it; size still counts for everything else, such as meat drops, a wolf's bite and health, babies' sizes and the size on the card. Needs a restart.
- The herd book has no head close-ups, as on 1.21.1.
- Upgrading a world from 1.20.1 to a newer Minecraft resets Barnyard Romance data: animals' sex, size, familiarity and pregnancy, plus herd book, pail and egg data. 1.20.1 saves it in its own way, and nothing carries it over.
- Pigs eat silently, and the card above an animal doesn't follow view bobbing or zoom mods, as on 1.21.1.
- A tamed wolf gets 1.20.1's 20 health, not the 40 it has from 1.20.5, so the biggest male tops out at 30 instead of 60.
- A hurt tamed wolf is back at full health after the world reloads. Vanilla 1.20.1 does that to every tamed wolf it loads, and the mod then fills a big wolf to its larger maximum.
- Clearing a metal pail's name in an anvil gives the plain item name ("Copper Pail") instead of its material's ("Lead Pail"). On 1.20.1 the material name is the pail's custom name, which the anvil clears.
- Herd sticks, wild eggs and superfoods look the same, but their names and tooltip lines come from the item, not from data on the stack, since 1.20.1 items have no components. Another mod that reads the stack's data doesn't see them.
- Wild fertilized eggs still stack to 16, through a Forge hook, since vanilla 1.20.1 can't give one stack its own size. Forge 47 and NeoForge 1.20.1 both have the hook.
- Naturalist needs 2.0.8 or newer, and 2.0.9 for servers (see [Naturalist](#naturalist)).

### 1.12.2 differences

The 1.12.2 jar is for Forge 14.23.5 on Java 8, with no other mod needed. It carries the core animal loop: sex, size and age; familiarity, diets and tempting; courtship, pregnancy and births; laying hens, roosters, the nesting box and hatching; the five feeding blocks, hunger damage and runaways; Vigour, with Stud Mash, and rival males' fights; Breeder's Mash and Golden Bran; milk by the day, sheep milk, Dairy Mash and once-a-day shearing; the three pails and their window; the herd book and herd sticks; the cards above an animal; the advancements; drops by size; and, with Serene Seasons installed, the [seasons](#seasons) and the Warming Tonic. The rest of the mod comes to 1.12.2 in later releases, other mods' animals first.

Until then, 1.12.2 doesn't have:

- Other mods' animals (Naturalist and the farm-animal mods). There's no Jade: The One Probe or HWYLA support comes with the compat mods.
- The public API and its events.

What 1.12.2 has works as on the newer versions, apart from these:

- Minecraft 1.12.2 has one chicken, so there are no chicken variants or brown eggs. It has no goats, so there's no goat milk.
- 1.12.2 has no goat's ram sound, so rivals' clashes thud like a zombie at a wooden door.
- 1.12.2 has no sweet or glow berries, so Stud Mash's berries (`barnyard_romance:superfood/vigour` in `tags.json`) are an apple or anything Pam's HarvestCraft lists as `listAllberry`.
- 1.12.2 has no honey, so a Warming Tonic is sugar, a glass bottle, one of Stud Mash's berries (an apple will do) and wheat.
- Seasons come from Serene Seasons 1.2.18, its last version for 1.12.2. Set the season there with `/ss setseason mid_winter`. Seasons, as Serene Seasons has them, are in the overworld only, unless its config whitelists more dimensions.
- Sheep milk is `listAllmilk` in the ore dictionary, as Pam's HarvestCraft names milk, and the mod's cake recipe takes any bucket in the `barnyard_romance:milk_buckets` tag of `tags.json`.
- Besides meat, the drops that go by size are listed in the `barnyard_romance:sized_drops` tag of `tags.json`: leather, rabbit hide and wool.
- A dispenser shears only sheep, as vanilla's does on 1.12.2.
- Forge 1.12.2 has no milk fluid of its own. Barnyard Romance registers the fluids `milk` and `sheep_milk`, unless another mod already has, and vanilla's milk bucket holds `milk`, as Forge has it whenever some mod registers one. A pail takes the fluids listed under `fluids` in the `barnyard_romance:pail_fluids` tag of `tags.json`, by their Forge names; there's no `c:milk`.
- 1.12.2 has no copper, so the Copper Pail's recipe takes `ingotCopper` from the ore dictionary: another mod's copper makes it. Wooden Pails take any `plankWood`.
- 1.12.2 has no data packs, so a pack's recipes, custom metal pails among them, go in `config/barnyard_romance/recipes/` as JSON files, written as a mod's own recipes are: any recipe type, with `conditions` if wanted, items as objects such as `{ "item": "minecraft:stick" }` and ore dictionary entries as `{ "type": "forge:ore_dict", "ore": "ingotLead" }`. Each becomes `barnyard_romance:<file name>`, so `copper_pail.json` or `iron_pail.json` there replaces the mod's own. The file needs to be on the server; players without it can still craft it there, but only those who have it see it in the recipe book and JEI. A pail keeps its material and tint in its tag as `Metal: {Material: "minecraft:lead", Tint: 4547960}`, so `/give` or another mod's recipe can make one too, and renaming one in an anvil and clearing the name gives back its material's name.
- Vanilla's empty bucket takes only water, lava and milk from a tank, so it takes sheep milk only in the pail's window, where it becomes a sheep milk bucket. Milk conversion turns a sheep milk bucket into a milk bucket.
- A hen sitting in a nesting box isn't drawn in it. The box's window shows her in her nest.
- The advancement tab has breeding ladders only for animals 1.12.2 has, so none for goats or camels, and Locking Horns shows a sword, as 1.12.2 has no goat horn.
- Two by Two counts a pair when they mate, as vanilla does on 1.12.2, and their young at birth.
- The herd book has no head close-ups, as on 1.21.1, and its not-fed tooltips don't list what the animal eats.
- The herd book doesn't follow a mooshroom sheared into a cow. It keeps the mooshroom's last page, and the cow isn't in the book.
- The herd book and herd sticks use vanilla's knowledge book and stick textures. The sticks are only in the creative tab: there are no `/barnyard` commands.
- A 1.12.2 world's Barnyard Romance data doesn't carry over to a newer Minecraft. 1.12.2 saves it in its own way, and nothing converts it.

Game tests that work differently on 1.20.1:

- The creative tab: Forge 1.20.1 fills a tab only on the client, so the server test checks the list of items the tab is given, and the tab itself is checked by hand.
- The herd book over the network: 1.20.1 sends text as chat JSON, which turns numbers in a translation into text. The book reads the same on screen, so the test checks that what comes back encodes to the same bytes instead of being equal.
- An untracked fox's size: 1.20.1's body size is the mod's own, so no other mod can scale an animal, and the test skips the fox another mod scaled.

## For mod developers

Barnyard Romance has a public API in separate jars: events your mod can listen to, stop or change, and questions it can ask about an animal. The jars are on the maven at `https://maven.moddev.zone/releases`, under `net.modcrafters.minecraft.barnyardromance`. Add the one jar for your loader and Minecraft version as a compile-only dependency. It holds the whole API, your loader's own events included.

| Minecraft | API | Mod, for dev runs |
| --- | --- | --- |
| 26.3 | `fabric-26.3-api`, `neoforge-26.3-api` | `fabric-26.3`, `neoforge-26.3` |
| 1.21.1 | `neoforge-1.21.1-api` | `neoforge-1.21.1` |
| 1.20.1 | `forge-1.20.1-api` | `forge-1.20.1` |

```groovy
repositories {
    maven { url = "https://maven.moddev.zone/releases" }
}

dependencies {
    // NeoForge: neoforge-26.3-api or neoforge-1.21.1-api
    compileOnly "net.modcrafters.minecraft.barnyardromance:neoforge-26.3-api:<version>"
    // Fabric: fabric-26.3-api
    compileOnly "net.modcrafters.minecraft.barnyardromance:fabric-26.3-api:<version>"
    // Forge: forge-1.20.1-api
    compileOnly "net.modcrafters.minecraft.barnyardromance:forge-1.20.1-api:<version>"

    // Optional: the mod itself in your dev runs, to test against: neoforge-26.3, neoforge-1.21.1 or fabric-26.3
    runtimeOnly "net.modcrafters.minecraft.barnyardromance:neoforge-26.3:<version>"
}
```

The `forge-1.20.1` mod jar has Minecraft's SRG names, like every Forge 1.20.1 mod, so a dev run needs it remapped: add it with `modRuntimeOnly` on ModDevGradle's legacy plugin, or through `fg.deobf` on ForgeGradle. The API jars need no remapping.

There is also a jar with no loader in its name, `26.3-api`, `1.21.1-api` or `1.20.1-api`, for a mod that builds for several loaders from one codebase. That mod's common code can't depend on any one loader, so it compiles against this jar instead: the same API without the loader events. Each loader's code then takes its loader's jar as usual.

- Only touch the API when the mod `barnyard_romance` is loaded. Never shade the API or nest it in your jar: Barnyard Romance already carries it, and two copies clash.
- `BarnyardEvents` has the events. `Taming`, `Milking`, `DeathDrop`, `ShearYield` and `FamiliarityChange` come before Barnyard Romance acts and can be cancelled or changed. `Befriended`, `Born` and `Hatched` come after. They fire on the server, only for animals Barnyard Romance tracks. Register listeners while your mod starts.
- `BarnyardApi.animals()` answers `tracked(animal)` and `info(animal)`: sex, size, age, familiarity and pregnancy, as the stat card shows them.
- `BarnyardApi.pails()` reads and moves milk in pails, by the same rules as the pail's window and the fluid adapters: `isPail`, `capacity`, `fluid` and `amount` read a pail, `fill` and `drain` change it in place (or only report with `simulate`), all in millilitres. `fill` refuses a fluid outside `barnyard_romance:pail_fluids` and a second fluid in a pail that already holds one, and `drain` empties whatever the pail holds. A stack of more than one pail takes and gives nothing.
- The `barnyard_romance:config_enabled` load condition lets a pack's data load only while a boolean config option is on: `{"key": "milkConversion"}` in `neoforge:conditions` (with `type`) or `fabric:load_conditions` (with `condition`). On Minecraft 1.20.1 (Forge and NeoForge), write it as an entry with `type` in a top-level `conditions` array: `"conditions": [{"type": "barnyard_romance:config_enabled", "key": "milkConversion"}]`. The milk conversion recipe uses it.
- NeoForge mods can also listen on NeoForge's bus (`MilkingEvent` and the rest in `api.neoforge`, each with `apiEvent()`), Forge 1.20.1 mods on `MinecraftForge.EVENT_BUS` (the same events in `api.forge`), and Fabric mods to `BarnyardFabricEvents`. These run after the listeners on `BarnyardEvents`.

```java
BarnyardEvents.DEATH_DROP.register(drop -> {
    if (drop.stack().is(Items.BEEF)) {
        drop.setStack(new ItemStack(MyItems.CARCASS));
    }
});
```

Until 1.0, an API change that breaks callers can come in any release; the changelog lists them under **API**.

## Known issues

- On Fabric, shears from other mods that the game itself doesn't use for shearing can still use up an animal's shearing refusal for the day. Real vanilla shears are then refused until midnight.

## Contributing

To build the mod or send a change, see [CONTRIBUTING.md](CONTRIBUTING.md).
