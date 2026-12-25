# Changelog

Each pull request adds its own bullets at the top of **Unreleased**, written for players. When a merge lands, the Discord message shows only the bullets that pull request added.

Push a version tag to publish. Alpha and beta releases use only **Unreleased**. Stable releases include those new notes under the tagged version, followed by every alpha/beta section since the previous stable release, newest first. The same notes go to CurseForge, Modrinth, and GitHub.

After publishing, the action prepares the next development version and archives the new notes under the released heading. It runs the full CI suite on a temporary branch before committing the update directly to **main**, without a follow-up PR. Earlier sections stay in place without duplication. A stable promotion may have no new notes; its empty heading still marks the next stable cutoff. Concurrent main changes are never overwritten, and unpublished notes changed since the tag are preserved for manual reconciliation.

## Unreleased

## 0.0.9

- The Trough's recipe has wheat in the middle: five wooden slabs around it. It used to be the same recipe as Blue Skies' Trough, so in a pack with both mods one of the two could be uncraftable.
- Two males butting heads push each other back about a block. They used to be thrown several blocks apart, in a random direction.
- Crafting a Warming Tonic no longer hands back an empty bottle. It still comes back when an animal drinks the tonic, so each tonic used to make a free one.
- Eggs are no longer lost when a hen unloads on her way to a nesting box. She carries on once she's loaded again.
- Breaking a nesting box never loses the hen inside. If she can't come out, say because her animal's mod is gone, the box drops with her still in it, to be placed again.
- Pipes from other mods can take plain eggs out of a nesting box on NeoForge and on Forge 1.12.2, as hoppers can.
- The herd book on 1.12.2 shows the milk and shears icons.
- Two males unloaded in the middle of a fight no longer go on fighting when they're loaded again.
- Meat drops go by the species' own size range from the config, like the other drops.
- The herd book no longer says an animal is chilled when seasons or the chill rule are off for it.
- Leaving a world frees its memory: a drawn nesting box hen or herd book head no longer holds on to it.
- `/barnyard foods scan` clears the tags its last run wrote, so foods it no longer finds don't stay tagged.
- A species setting left as `null` in the config uses its default.
- Nesting boxes with eggs in them no longer mark their chunk as changed every tick.
- The mod has a [wiki](https://github.com/modcrafters/barnyard-romance/wiki), with pictures. It replaces the guide, and adds what the guide left out: how animals grow old, fertility, what babies inherit, and every setting.

## 0.0.8-beta

- Breeder's Mash, Dairy Mash, Stud Mash and Golden Bran now have matching wooden bowls with distinct toppings.
- The Warming Tonic has its own bottle. Chilled animals show icy blue hearts, and early-summer babies show sparkling gold hearts.
- Animal stat cards have clearer heart and wheat icons and use the same milk bucket and egg icons as the herd book.
- Minecraft 1.12.2 on Forge (14.23.5), with the core animal loop: sex and size, familiarity and diets, courtship, pregnancy and births, laying hens and the nesting box, the feeding blocks with hunger damage and runaways, Vigour with Stud Mash, rival males' fights, Breeder's Mash and Golden Bran, milk by the day with sheep milk and Dairy Mash, once-a-day shearing, drops by size, the three pails with their window and milk fluids, custom metal pails from a pack's recipe files in `config/barnyard_romance/recipes`, the herd book, the cards above an animal, the advancement tab, and, with Serene Seasons installed, the seasons and the Warming Tonic. Other mods' animals come to 1.12.2 later. The guide's "1.12.2 differences" lists the rest.
- Seasons, with Serene Seasons installed. In winter a female may refuse love for the day, a kid born or an animal sheared in the cold is Chilled (slower, smaller yields), and a hen in the cold may lay nothing. A light nearby keeps the cold away, and a Warming Tonic fed three days cures a chill. A kid that grows up Chilled is Frail for life, and one born in early summer grows up Hardy. Autumn brings the rut, spring more wool, milk and quicker hatching. Every rule has a switch in the config's new `seasons` block.
- An animal that eats from a feeding block beside a fence walks off afterwards, instead of staying at the block in the others' way.

## 0.0.7

- On 1.20.1, animals look bigger or smaller by their size, as on the newer versions, with hitboxes, shadows and riders' seats to match. If another mod that resizes entities clashes, `visibleSize` in the 1.20.1 server config turns it off for everyone on the server.
- Meadow's wooly bulls have bigger horns, and most wooly cows have none: one in four has a pair of small nubs.
- Hovering a Bird Feeder, Trough, Feeder, Manger or Pet Bowl lists the animals it feeds, including other mods' animals.
- Minecraft 1.20.1 on Forge (47.1 or newer). The same jar also loads on NeoForge 1.20.1.
- On 1.20.1, the herd book has no head close-ups, and upgrading a world from 1.20.1 resets Barnyard Romance data. The README's "1.20.1 differences" lists the rest.
- Naturalist, Untitled Duck Mod, Friends&Foes, Meadow, Autumnity, Environmental, Jade and Fresh Animations work on 1.20.1 too. Naturalist needs 2.0.8 or newer there (2.0.9 for servers).

### API

- The API jars moved on the maven to a folder of their own, with shorter names: `net.modcrafters.minecraft.barnyardromance:<loader>-<mc>-api:<version>`, such as `fabric-26.3-api`. Each loader's jar now holds the whole API on its own, and `<mc>-api`, such as `26.3-api`, is for a multi-loader mod's common code.
- The mod jars are on the maven too, as `<loader>-<mc>`, such as `neoforge-26.3`, so a mod can run Barnyard Romance in its dev runs while it compiles against the API.
- Minecraft 1.20.1 on the maven: `forge-1.20.1-api`, `1.20.1-api` and the mod jar `forge-1.20.1`, which has SRG names like any Forge 1.20.1 mod. On Forge the API events also fire on `MinecraftForge.EVENT_BUS`, in `api.forge`.

## 0.0.6

- Pails: a Wooden, Copper and Iron Pail hold 2000, 3000 and 5000 ml of one fluid, crafted with a stick above a V of planks, copper ingots or iron ingots. A pail's tooltip names what it holds and its fill bar takes the milk's colour.
- Data packs can add metal pails of their own, such as a Lead Pail, with a `barnyard_romance:pail_shaped` recipe that gives a material name, a tint and the copper or iron pail's size. The Copper and Iron Pail recipes work the same way.
- Milk animals straight into a pail: each milking adds 1000 ml, by the same rules as a bucket, from either hand and in creative mode too. A full pail, or one holding another milk, says so and costs the animal nothing. Water buffalo and yaks give cow milk, goats and sheep their own, Meadow's plain wooly cows give cow milk and warped ones nothing, and a pack's milk list can name a pail or the `#barnyard_romance:pails` tag.
- Use a pail in the air to open its window: put an empty bucket or pail in to fill it from the pail, or one holding milk to pour it in, as much as fits. Any mod's fluid container works the same way, so pails pour into pails (in creative the container stays as it was), and **Pour out** empties the pail.
- Milk is a fluid, so other mods' tanks and pipes can fill and drain pails, through NeoForge's fluid capability or Fabric's Transfer API. Goat and sheep milk are fluids of their own, cow milk is NeoForge's milk fluid (now switched on) or Barnyard Romance's own on Fabric, and the `barnyard_romance:pail_fluids` tag says which fluids a pail takes. Goat and sheep milk buckets, and on Fabric vanilla's milk bucket, empty into tanks and fill from them.
- New setting `milkConversion` (off by default): a recipe that turns a goat milk bucket, sheep milk bucket or any other milk bucket into vanilla's milk bucket, with no spare bucket left over.
- For mod developers: the API jars are on the maven at `https://maven.moddev.zone/releases`.
- Sheep spawn white and have white lambs, and dye no longer works on them. Set `colouredSheep` or `sheepDyeing` to `true` in `config/barnyard_romance.json` to bring either back. A water bucket washes a coloured sheep white.
- When an animal hasn't been fed today, its herd book tooltip says what it eats, best first.
- When two animals in a herd book share a name, like ducks from two mods, their bookmarks and pages add the mod: "Duck @naturalist".
- A fertilized egg's tooltip says whose egg it is, with the mod when two animals share a name: "Duck egg @naturalist".
- Herd books show animals whose species isn't tracked any more as not tracked.
- Shearing a mooshroom or moobloom says it turns it into a cow.
- The mod now tracks only farm animals, working animals, dogs and cats by default. Foxes, pandas, bees, parrots, Naturalist's deer and every animal from mods Barnyard doesn't support go back to their own behaviour: they breed by vanilla's rules again, return to their normal size and show no stats, and a pregnancy one was carrying waits. They keep what Barnyard saved on them, so switching a species back on brings it all back. A pack can opt an animal in with `"enabled": true` or the `barnyard_romance:included` entity tag.
- Support for Untitled Duck Mod, Friends&Foes, [Let's Do] Meadow, Autumnity and Environmental, each with its own bullet below.
- Works with Autumnity and Environmental (NeoForge 1.21.1): Autumnity's turkey and Environmental's duck are tracked like other farm birds. They lay by Barnyard Romance's rules, in a nesting box with fertilized eggs, instead of dropping an egg on the mod's own timer, their breeding food no longer breeds them, their thrown eggs no longer hatch chicks of their own, and they eat from a bird feeder. Environmental's yak is tracked like a cow: it gives milk to a bucket by Barnyard Romance's rules, is sheared once a day by hand or from a dispenser, males fight, it eats from a manger, and it has a breeding ladder. Environmental's extra piglets and hoglets no longer join a litter Barnyard Romance conceives, and they come back for any breeding it leaves to vanilla: pigs or hoglins a pack switches off, or every breeding with pregnancy switched off.
- Naturalist's thrown duck eggs no longer hatch ducklings of their own while ducks lay by Barnyard Romance's rules, as the other farm birds' eggs already didn't. A duck a pack switches off keeps the mod's hatching.
- Works with Let's Do Meadow: its water buffalo and wooly cows (highland, umbra and warped) are tracked like cattle. They give milk by Barnyard Romance's rules (wooly cows to the wooden bucket only), males fight, they eat from a manger, wooly cows are sheared once a day, and water buffalo and highland cattle each have a breeding ladder. Meadow's wooden bucket now follows the milking rules on every animal that has them, instead of milking without limit: bulls, dry cows and cows already milked today turn it away, a warped cow still gives warped milk, and a pack that takes the wooden bucket off cows' milk list closes it.
- Works with Friends&Foes: its moobloom is tracked like a cow. It gives milk to a bucket and suspicious stew to a bowl by Barnyard Romance's rules, males fight, it eats from a manger, and it has a breeding ladder. A moobloom sheared into a cow keeps its sex, size, familiarity, pregnancy and place in the herd book instead of the book marking a death, and the cow counts as sheared today. Its crab and penguin stay untracked.
- Works with Untitled Duck Mod: its ducks and geese are tracked like other farm birds. They lay by Barnyard Romance's rules, in a nesting box with fertilized eggs, instead of dropping an egg on the mod's own timer, and its thrown eggs no longer hatch ducklings. Its ducks count for the duck breeding ladder, and geese have a ladder of their own. Seeds no longer breed them, and fish or kelp no longer tame them: familiarity does, and the bird says to feed it every day. A pack that switches a bird off gets the mod's own egg timer, hatching and taming back.
- Wild trader llamas are bigger and stronger, and their babies are llamas. A pack that switches trader llamas off gets vanilla's trader llama babies back.
- Once-a-day shearing, and its familiarity cost, now covers mooshrooms and any tracked animal that can be sheared, not only sheep. A sheared mooshroom's cow counts as sheared today. A species entry's `"shearing": false` leaves an animal's shearing to vanilla.
- A mooshroom (or moobloom) sheared into a cow keeps its record: its sex, size, familiarity, pregnancy and place in the herd book carry over to the cow instead of the book marking a death.
- The creative herd stick leaves excluded animals alone: it no longer changes their familiarity or tames them.
- Milk is a species setting: a species entry's `milk` list says which items milk the animal and what they become, so a pack can take a bucket off cows or milk a pig with a bottle. Stew and shearing are species settings too (`stew`, `shearing`), and packs can add any farm animal. See "Milk" and "Species settings" in the README.
- New breeding ladders for geese, mooblooms, water buffalo, highland cattle and yaks, and ladders hide for species that aren't tracked. A species switched on only by the `included` tag gets no ladder, and one excluded only by the tag keeps its ladder.

### API

- `BarnyardApi.pails()` reads, fills and drains pails, by the same rules as the pail's window and the fluid adapters.
- `PregnancyApi` and `EggsApi.laying` report nothing for an animal whose species isn't tracked: `isPregnant` is false and `pregnancy` and `laying` are empty, even with a pregnancy still saved on it, until the species is switched back on.
- The `barnyard_romance:included` entity tag opts a mod's animals in.
- The `barnyard_romance:species_tracked` load condition lets a pack's data load only while a species is tracked.
- The `barnyard_romance:config_enabled` load condition, `{"key": "milkConversion"}` in `neoforge:conditions` (with `type`) or `fabric:load_conditions` (with `condition`), lets a pack's data load only while a boolean config option is on.
- `MilkApi` has `milksWith` and `blocksMilkingItem`, for what milks an animal under its species' milk list.
- A Milking listener that empties the result in place, instead of cancelling, now counts as cancelling: the player keeps the bucket.
- A listener that throws an error, such as a class missing because a mod isn't installed, is logged and skipped like one that throws an exception.
- A Fabric callback that throws no longer stops the callbacks after it. On NeoForge, a cancel from before a throwing listener now sticks.
- The loader mod sources jars include the loader's own API sources, and only the API jars go to the maven.

## 0.0.5

- Works with Fresh Animations: horns stay on the head while animals graze and look around, the pack's own cow and goat horns and chicken wattles give way to Barnyard Romance's, and herd book close-ups find the head.
- Resource packs can list several places to hang horns, and say where a model's head is for the herd book. See "Horn files" and "Head files" in the README.
- Other mods can now hook into Barnyard Romance: stop or change taming, milking, death drops, shearing and familiarity, hear about births and hatching, and read an animal's sex, size, age and familiarity. See "For mod developers" in the README.

### API

- First public API, in separate jars: `barnyard_romance-api-<mc>` and `barnyard_romance-api-<loader>-<mc>`.

## 0.0.4

- Goats no longer long-jump out of fenced pens. Set `goatLongJumps` to `true` in `config/barnyard_romance.json` to bring vanilla's jump back.
- On a new install, males are about 30% bigger than females instead of 50%. The numbers are `femaleScale`, `maleScale` and `scaleVariation` in `config/barnyard_romance.json`, and an existing install keeps the ones already in its file.
- Changing the size numbers in the config now resizes existing animals after a restart, and every animal keeps its size band: an M male stays an M male. Chicks from eggs and young from pregnancies started before the change are sized for the new numbers too.
- Leaving a world and opening another in the same game no longer carries over the first world's courtships, fights, truces or nesting hens.
- The mod's jars no longer include its game tests, so they're smaller.
- An animal done eating at a feeding block walks all the way off to make room, instead of sometimes wandering straight back to the block.

## 0.0.3

### Males, courtship and Vigour

- Only females fall in love now. Feed a familiar female and she's matched with a grown, familiar male nearby who can walk to her, so a fence keeps the next pen's bull out. Males get no breeding rest.
- Males have **Vigour**, shown on the card and in the herd book: full after a day they were fed, 30% for each mating and 15% for each egg a rooster fertilizes. A male who hasn't eaten since yesterday pays with health too, and won't mate if it would leave him under half a heart.
- Rival livestock males may fight over a female in love, butting heads until one dies, two at a time from the closest, while the first one left over quietly mates with her. Roosters fight now and then on their own, and wild males do too, rarely. Walking up with food in your hand stops a fight between two familiar males.
- **Stud Mash** (two grains, a root, a berry and a gunpowder) gives a male back half his Vigour.

### Feeding blocks and hunger

- New feeding blocks: the **Bird Feeder** (chickens, ducks, turkeys, parrots), **Trough** (rabbits), **Feeder** (pigs, goats, boar), **Manger** (cows, mooshrooms, sheep, the horse family, llamas, camels, deer, ostriches) and **Pet Bowl** (wolves, cats, ocelots). Craft one from wood (the Pet Bowl from bricks) and fill it with food by hand, with a hopper or with pipes. Every morning the familiar animals in the pen walk over and eat, standing a few seconds with their heads down and crumbs of the food at their mouths before they wander off; a pet told to sit by its bowl eats where it sits. You can see how full each one is, its food rising and falling from empty to two days' worth for its animals, and a comparator reads it too. All but the Bird Feeder face you when placed. Like a fence, the Manger and the Feeder are too tall for livestock to jump onto.
- A meal from a feeding block keeps an animal fed, heals it and keeps its milk, eggs and Vigour coming, but only hand-feeding wins an animal over or puts it in love.
- While you're away, a stocked feeder keeps feeding its animals. When you come back, every animal in the pen has shared the food it held evenly, day by day.
- Animals you've won over get hurt when they go a day without food: half a heart a day, though never below half a heart unless the config's `hunger` block says otherwise. The same block decides what days spent away from a pen do: all of them count (the default), only one, or none.
- An animal you've neglected down to under 10% familiarity may jump the fence one day and run off. Its herd book page says it ran away, and you can win it back with food. A tamed pet never runs off, and nor does an animal on a lead or being ridden.

### Advancements

- Barnyard Romance has its own advancement tab. It walks you through the mod: befriend a wild animal, then get one pregnant, see the baby born and raise three generations. Along the way are a feeder meal, milking, shearing, the herd book, a fight between males, a fertilized egg hatching, and two hidden ones.
- Breeding ladders: each kind of livestock has an advancement at 10 births and a challenge at 100, Naturalist's deer, boar, ducks, turkeys and ostriches included when it's installed. A birth counts for the player who put the mother in love. A chick from a fertilized egg counts for the players nearby when it hatches, but only if its egg still remembers its parents.
- Vanilla's Two by Two counts babies born from a pregnancy, and chicks from bred eggs, again.
- An advancement earned while you're offline, such as a calf born while you were away, is yours the next time you log in.

### The Inspector is gone

- The Barnyard Inspector is gone. Sneak while looking at an animal to see all its stats on the card above it, or read them in the herd book, which now opens at an animal's page when you use it on one in the book. With Jade installed, the stats show in Jade's tooltip instead. `/barnyard info`, which handed the Inspector out, goes with it.
- Herd Sticks and their commands are off unless `herdSticks` is turned on in the config.

### Herd book

- Copy a herd book with a book, a feather and an ink sac. The copy shows the same herd as the original and stays in step with it, whichever book you add animals with. A herd book's tooltip shows its herd's mark, which its copies share.
- Animal pages are shorter. The notes that explain a row now show when you hover over that row: why an animal isn't familiar, a hungry male's health cost, a hen's reasons for tomorrow's eggs and her count for today, the father of a pregnancy, and the last birth.
- The book says which feeding block fed an animal today. Its list shows a half drumstick for an animal fed only from a feeding block, and holds two more animals a page.
- The book notes an animal killed in a fight.

### Eggs

- A fertilized egg you take out of a nesting box becomes a **Wild Fertilized Egg**: it forgets its parents and stacks to 16 with others of its kind. Put back in a box, it starts its countdown again and hatches a chick with no parents. An egg's tooltip warns you while it's still in its box.

### Art

- The Nesting Box has a new, more detailed model: a framed wooden crate with straw inside, metal fittings and a hen painted on its sides.
- New icons in the herd book and on the stat card. Growth, weight, health and Vigour are redrawn, fertility is a shaded flower, and breeding has its own pair of hearts. Pregnancy shows a pink heart from the start that brightens as the pregnancy goes on.

### Recipes, config and performance

- The mod's recipes show in the recipe book: the feeding blocks, the Nesting Box, the Herd Book, the mashes, Golden Bran and the cake that takes any milk. Each one unlocks when you pick up one of its ingredients.
- Config: `rivalRange` is now `matingRange` (an old config's `rivalRange` still counts), and how far a grumpy wolf watches its owner being attacked is `sulkRange` (16 blocks).
- Animals work out much faster whether they want the food in your hand, so big farms with several players lag less.
- The herd book no longer causes a lag spike once a minute on big farms. It updates its animals one at a time over the minute instead of all at once.

## 0.0.2

- Animals that shy away from players, such as rabbits and Naturalist's deer, boar and turkeys, stop doing so once they're familiar with you. Before that, they hold still if you sneak up holding food they eat.

- With Naturalist installed, its deer, boar, ducks, turkeys and ostriches get sexes, sizes and familiarity. Its other creatures are left alone.
- Naturalist's deer and boar carry pregnancies. Its ducks and turkeys lay in nesting boxes and need a male nearby for eggs that hatch, the same as chickens. Its ostriches keep their own eggs.
- Naturalist's ducks and ostriches tame through familiarity, like wolves and cats.

- Cake made with sheep or goat milk, or with a fertilized egg, keeps working alongside other mods that change the cake recipe, such as Naturalist.

## 0.0.1-alpha

- Animals caught wild as adults never become fully familiar: livestock top out at 40%, and wolves, cats and horses at 80%. Animals raised from young, including wild babies you start feeding early, can still reach 100%.
- Below 50% familiarity, an animal refuses milking or shearing one time in five. That try is gone until tomorrow, but it costs nothing.
- The inspector and the herd book mark wild-caught animals and show how familiar they can get.

- An egg that can't hatch, say because its animal's mod was removed, stays in its nest instead of disappearing.
- A chick that hatched in a box while no one was nearby is as old as it would be if you had watched it hatch.
- The inspector counts only the eggs a hen really laid, not the ones she missed while her chunk was unloaded.

- A newly tamed wolf, cat or horse can go a week without food before it turns grumpy, instead of turning grumpy after its first missed meal. Pets from before familiarity faded get the same week.
- A grumpy wolf fights back properly when it's attacked, even while you're being attacked too, and only sulks when you're hurt nearby.
- Grumpy wolves and cats follow you again, unless they were told to sit. They're grumpy, not wild.
- An animal showing 30% familiarity is always familiar; some used to count as just under.
- Dairy Mash's tooltip gives the number of days from the config, and mod packs can give any food the power to start milk.

- Chickens lay eggs instead of breeding: S and M hens lay one a day, L and XL hens two, one more when they're familiar, and none after a hungry day. Seeds feed chickens but no longer breed them.
- New Nesting Box (planks round a wheat): hens walk to one to lay, and you can see a hen sitting in it through the hole. Its window shows sixteen straw nests with each egg's countdown.
- A rooster nearby makes the eggs laid in a box fertile. Fertilized eggs hatch in the box after about a day into chicks that take after both parents and join their mother's herd books. Eggs laid on the ground are always plain.
- Thrown eggs: plain ones never hatch, and fertilized ones sometimes hatch a small chick with no known parents.
- Roosters are bigger than hens and wear a red comb and big wattles.
- The inspector shows a hen's eggs for the day, and whether a rooster is fertile.
- The herd book shows what each hen will lay tomorrow (fertilized, plain or none) and why.

- Familiarity fades: an animal loses some each day it isn't fed, and a little each time it's milked or sheared. Feeding every day keeps it. A cow that went hungry gives no milk the next day.
- New Dairy Mash: feed it to a dry cow, goat or sheep and she gives milk for three days, without having to breed her first.
- Sheep and goat milk buckets look like the vanilla milk bucket with creamier or whiter milk, and the vanilla one is now called Bucket of Cow Milk.
- Tamed wolves, cats and horses never go wild, but if they lose too much familiarity they turn grumpy: horses won't be ridden, cats and wolves won't sit or follow, and a grumpy wolf just watches when you're attacked. Feed them to win them back.
- Mod packs can leave species out in bulk with the config's `exclude` list (`"somemod:*"` for a whole mod) or the `barnyard_romance:excluded` entity tag.
- Calves from vanilla breeding (with pregnancy turned off) remember their parents and join their mother's herd books.
- The herd book keeps its animals in the order they joined after a reload, no longer reopens itself after you close it, and dates deaths by the in-game day.

- Wolves fight by their size, wild and tamed: a small female bites like a stick with half the health, a big male bites like a netherite sword with half again the health. A big wolf gets all of its extra health when tamed.
- Using the herd book on a tamed cat or wolf adds it to the book instead of making it sit or stand up.
- The mouse wheel, touchpad and Page Up/Page Down turn the herd book's pages: down for the next page or animal, up for the one before. A touchpad swipe turns one page at a time instead of racing through the book.
- Sheep can be sheared once a day, like milking, and still need to eat grass to grow their wool back. The herd book shows which ones are ready to shear.
- The herd book shows a close-up of each animal's head, hunger-bar style icons for feeding, pregnancy and milk, and paper bookmarks down both sides that fit the species' name.
- Newborn animals remember their mother and father.
- New Herd Book (a book and a wheat): use it on familiar animals to keep a live list of your herd, with feeding, pregnancy and milk at a glance, family links, and calves added automatically.
- All of the mod's text can be translated: the inspector, chat and action-bar messages, commands, herd sticks and tag names all come from the lang file. Add a translation as `assets/barnyard_romance/lang/<language>.json`, in the mod or in a resource pack.
- Pregnant females get wider as the birth gets closer. Set `bellyStart` and `bellyMaxWiden` in the config, globally or per species.
- Bulls, rams and billy goats have horns. Some cows, ewes and nanny goats have small ones. Babies have none, and horns grow in while an animal is young.
- Resource packs can reshape horns or give modded animals horns, using files in `assets/<namespace>/barnyard_horns/`.
- New client config `barnyard_romance-client.json` turns the belly and the horns off.
- Builds for NeoForge 1.21.1, as well as Fabric and NeoForge 26.3.
- Cows, sheep and goats give milk only after giving birth, and dry up if nobody milks them. Large females can be milked twice a day.
- Sheep and goats give their own milk buckets, and cake takes any of them.
- Meat, leather, wool and shearing yields depend on an animal's sex, size and age.
- Feeding tames wolves and cats and earns an ocelot's trust: wolves eat meat, cats and ocelots eat fish.
- Diets and foods are data pack files. Each species eats what its diet allows and refuses the rest, and food heals hurt animals.
- Breeder's Mash and Golden Bran help a pregnant mother. Their recipes use item tags, so mod packs can swap in other crops.
- `/barnyard foods scan` builds ingredient tags from the recipe list for mod packs.
- Animals go from baby to young, adult and old, and in the end die of old age. All of these lengths can be set in the config.
- Babies take after both parents in size, growth and weight. Mothers lose some fertility with each birth and get it back over time.
- Pregnancy length and litter size are ranges, with presets for each vanilla species.
- Every animal is male or female with a matching size. Only a male and a female can breed, and the female carries a pregnancy instead of making an instant baby.
- Sneak-feed an animal to build familiarity. Breeding, milking and shearing need it.
- The Barnyard Inspector shows an animal's sex, size, age, weight, fertility, familiarity, love, pregnancy and milk. Looking at an animal shows a short card above it.
