package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.block.BlockDispenser;
import net.minecraft.block.BlockSourceImpl;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityMooshroom;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.oredict.OreDictionary;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Origin;
import net.modcrafters.minecraft.barnyardromance.familiarity.Refusals;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import net.modcrafters.minecraft.barnyardromance.herd.HerdStatus;
import net.modcrafters.minecraft.barnyardromance.milk.Lactation;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.milk.MilkContent;
import net.modcrafters.minecraft.barnyardromance.pregnancy.MateTask;
import net.modcrafters.minecraft.barnyardromance.shear.ShearActions;
import net.modcrafters.minecraft.barnyardromance.shear.ShearRules;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.milk.MilkSlices.LACTATION;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.forceBirth;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.assertFamiliarity;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.clock;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.withFamiliarity;
import static net.modcrafters.minecraft.barnyardromance.shear.ShearSlices.LAST_SHEARED;

// Milk by the day, Dairy Mash and once-a-day shearing on 1.12.2: the newer versions' ProductGameTests, CareGameTests and
// FoodGameTests for them. 1.12.2 has no goats, so there's no goat milk.
public final class MilkScenarios {
    private MilkScenarios() {
    }

    // --- ProductGameTests ---

    @Scenario
    public static void birthStartsMilk(ScenarioHelper helper) {
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        MateTask.breed(mother, father);
        forceBirth(helper, mother);
        Lactation lactation = traits(helper, mother).get(LACTATION);
        long now = helper.world().getTotalWorldTime();
        helper.check(!AnimalStore.pregnancy(mother).isPresent(), "the mother is still pregnant");
        helper.check(lactation.hasMilk(now, keep()), "the mother has no milk after a birth");
        helper.check(lactation.youngUntil() > now, "the calf is not counted as young");
        helper.succeed();
    }

    @Scenario
    public static void freshMotherCowGivesMilk(ScenarioHelper helper) {
        assertMilks(helper, mother(helper, EntityCow.class, 0.5), Items.MILK_BUCKET);
        helper.succeed();
    }

    @Scenario
    public static void largeCowMilksTwiceADay(ScenarioHelper helper) {
        EntityCow cow = mother(helper, EntityCow.class, 0.7);
        assertMilks(helper, cow, Items.MILK_BUCKET);
        assertMilks(helper, cow, Items.MILK_BUCKET);
        assertMilks(helper, cow, Items.BUCKET);
        helper.succeed();
    }

    @Scenario
    public static void sheepGivesSheepMilk(ScenarioHelper helper) {
        assertMilks(helper, mother(helper, EntitySheep.class, 0.5), MilkContent.SHEEP_MILK_BUCKET);
        helper.succeed();
    }

    @Scenario
    public static void wildCowGetsOneMilkWindow(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        MilkActions.onJoin(cow);
        Lactation first = traits(helper, cow).get(LACTATION);
        helper.check(first.hasMilk(helper.world().getTotalWorldTime(), keep()), "a wild cow got no milk window");
        MilkActions.onJoin(cow);
        helper.checkEquals(first, traits(helper, cow).get(LACTATION), "the lactation after a second join");
        helper.succeed();
    }

    // A male, a dry female and a small female already milked today all keep the empty bucket.
    @Scenario
    public static void refusedMilkingKeepsTheBucket(ScenarioHelper helper) {
        long now = helper.world().getTotalWorldTime();
        EntityCow bull = male(helper, EntityCow.class);
        AnimalStore.set(bull, traits(helper, bull).with(LACTATION, Lactation.NONE.afterBirth(now, now + 24_000L, 72_000L)));
        EntityCow dry = female(helper, EntityCow.class);
        EntityCow small = mother(helper, EntityCow.class, 0.1);
        AnimalTraits smallTraits = traits(helper, small);
        AnimalStore.set(small, smallTraits.with(LACTATION, smallTraits.get(LACTATION).milked(now, helper.world().getWorldTime(), 72_000L)));
        for (EntityCow cow : Arrays.asList(bull, dry, small)) {
            Lactation before = traits(helper, cow).get(LACTATION);
            assertMilks(helper, cow, Items.BUCKET);
            helper.checkEquals(before, traits(helper, cow).get(LACTATION), "the lactation after a refused milking");
        }
        helper.succeed();
    }

    // Grass grows the wool back, but the shears wait for the next day, which starts at midnight.
    @Scenario
    public static void sheepShearOnceADay(ScenarioHelper helper) {
        EntitySheep sheep = female(helper, EntitySheep.class);
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        helper.check(sheep.getSheared(), "a familiar sheep was not sheared");

        sheep.setSheared(false);
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        helper.check(!sheep.getSheared(), "a sheep was sheared twice in one day");

        AnimalTraits traits = traits(helper, sheep);
        AnimalStore.set(sheep, traits.with(LAST_SHEARED, traits.get(LAST_SHEARED) - GameDay.TICKS));
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        helper.check(sheep.getSheared(), "a sheep sheared yesterday was not sheared today");
        helper.succeed();
    }

    // An empty config list is still a list: the bucket does nothing on the cow, and vanilla's milking doesn't answer.
    @Scenario
    public static void anEmptyMilkListStopsACowGivingMilk(ScenarioHelper helper) {
        helper.useConfig("{\"species\":{\"minecraft:cow\":{\"milk\":[]}}}");
        assertBucketDoesNothing(helper, mother(helper, EntityCow.class, 0.5));
        helper.succeed();
    }

    // A config list replaces the built-in one: the empty bucket the cow's list no longer has does nothing at all.
    @Scenario
    public static void aMilkingItemNotOnTheListDoesNothing(ScenarioHelper helper) {
        helper.useConfig("{\"species\":{\"minecraft:cow\":{\"milk\":"
                + "[{\"bucket\":\"minecraft:glass_bottle\",\"result\":\"minecraft:experience_bottle\"}]}}}");
        assertBucketDoesNothing(helper, mother(helper, EntityCow.class, 0.5));
        helper.succeed();
    }

    // The mod's cake recipe takes either milk, and hands every bucket back.
    @Scenario
    public static void cakeTakesEveryMilk(ScenarioHelper helper) {
        for (Item milk : Arrays.asList(Items.MILK_BUCKET, MilkContent.SHEEP_MILK_BUCKET)) {
            InventoryCrafting grid = grid(milk, milk, milk, Items.SUGAR, Items.EGG, Items.SUGAR, Items.WHEAT, Items.WHEAT, Items.WHEAT);
            IRecipe recipe = CraftingManager.findMatchingRecipe(grid, helper.world());
            helper.check(recipe != null, "no recipe takes " + milk.getRegistryName());
            helper.checkEquals(Items.CAKE, recipe.getCraftingResult(grid).getItem(), "what " + milk.getRegistryName() + " crafts");
            NonNullList<ItemStack> remaining = recipe.getRemainingItems(grid);
            int buckets = 0;
            for (ItemStack stack : remaining) {
                buckets += stack.getItem() == Items.BUCKET ? stack.getCount() : 0;
            }
            helper.checkEquals(3, buckets, "buckets left by " + milk.getRegistryName());
        }
        helper.succeed();
    }

    // 1.12.2 has no item tags: the mod's milk is in the tag table's milk_buckets and under Pam's listAllmilk.
    @Scenario
    public static void milkBucketsAreInTheCommonTag(ScenarioHelper helper) {
        ItemStack milk = new ItemStack(MilkContent.SHEEP_MILK_BUCKET);
        boolean listed = false;
        for (int ore : OreDictionary.getOreIDs(milk)) {
            listed |= OreDictionary.getOreName(ore).equals("listAllmilk");
        }
        helper.check(listed, "sheep milk isn't listAllmilk");
        helper.check(FoodData.sources().tags().matches("barnyard_romance:milk_buckets", "barnyard_romance:sheep_milk_bucket", 0,
                Collections.<String>emptyList()), "sheep milk isn't in barnyard_romance:milk_buckets");
        helper.succeed();
    }

    @Scenario
    public static void oldTraitsLoadWithoutLactation(ScenarioHelper helper) {
        AnimalTraits saved = AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.fed(0.5, 10L));
        NBTTagCompound tag = TraitsNbt.write(saved);
        tag.removeTag("lactation");
        helper.checkEquals(Lactation.NONE, TraitsNbt.read(tag).get(LACTATION), "an old record's lactation");

        Lactation lactation = new Lactation(100L, 200L, 50L, 1, true);
        helper.checkEquals(lactation, TraitsNbt.read(TraitsNbt.write(saved.with(LACTATION, lactation))).get(LACTATION), "a saved lactation");
        helper.succeed();
    }

    // --- FoodGameTests ---

    @Scenario
    public static void dairyMashIsRefusedByABull(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        EntityPlayer player = helper.player();
        helper.rightClick(player, bull, new ItemStack(MilkContent.DAIRY_MASH));
        helper.checkEquals(MilkContent.DAIRY_MASH, player.getHeldItemMainhand().getItem(), "what a bull left of the dairy mash");
        helper.check(!traits(helper, bull).get(LACTATION).hasMilk(helper.world().getTotalWorldTime(), 72_000L), "a bull has milk");
        helper.succeed();
    }

    @Scenario
    public static void dairyMashIsRefusedByAMilkingCow(ScenarioHelper helper) {
        EntityPlayer player = helper.player();
        helper.rightClick(player, mother(helper, EntityCow.class, 0.5), new ItemStack(MilkContent.DAIRY_MASH));
        helper.checkEquals(MilkContent.DAIRY_MASH, player.getHeldItemMainhand().getItem(), "what a cow in milk left of the dairy mash");
        helper.succeed();
    }

    @Scenario
    public static void dairyMashNeedsFamiliarity(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, female(helper, EntityCow.class), 0.1);
        EntityPlayer player = helper.player();
        player.setSneaking(true);
        helper.rightClick(player, cow, new ItemStack(MilkContent.DAIRY_MASH));
        helper.checkEquals(MilkContent.DAIRY_MASH, player.getHeldItemMainhand().getItem(), "what an unfamiliar cow left of the dairy mash");
        helper.succeed();
    }

    // A dry, familiar cow given Dairy Mash has milk for the short window, and it counts as her meal.
    @Scenario
    public static void dairyMashStartsMilk(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(MilkContent.DAIRY_MASH));
        helper.checkEquals(Items.BOWL, player.getHeldItemMainhand().getItem(), "what the dairy mash left in hand");
        AnimalTraits traits = traits(helper, cow);
        helper.checkEquals(helper.world().getTotalWorldTime() + keep(), traits.get(LACTATION).milkUntil(), "the dairy mash's milk end");
        helper.checkEquals(GameDay.of(helper.world().getWorldTime()), traits.get(CARE).hunger().lastAteDay(), "the day the cow last ate");
        assertMilks(helper, cow, Items.MILK_BUCKET);
        helper.succeed();
    }

    // Any food can start milk: a pack's food file with startsMilk, eaten as an ordinary meal.
    @Scenario
    public static void ordinaryFoodCanStartMilk(ScenarioHelper helper) throws IOException {
        EntityCow cow = withFamiliarity(helper, female(helper, EntityCow.class), 0.5);
        Path pack = Files.createTempDirectory("barnyard-pack");
        Files.createDirectories(pack.resolve("foods"));
        Files.write(pack.resolve("foods/milk_carrot.json"),
                "{ \"species\": [\"minecraft:cow\"], \"items\": \"carrot\", \"effects\": { \"startsMilk\": true } }".getBytes(StandardCharsets.UTF_8));
        Path config = Loader.instance().getConfigDir().toPath().resolve(Constants.MOD_ID);
        helper.cleanUp(() -> FoodData.load(config));
        FoodData.load(pack);

        helper.rightClick(helper.player(), cow, new ItemStack(Items.CARROT));

        helper.check(traits(helper, cow).get(LACTATION).hasMilk(helper.world().getTotalWorldTime(), keep()),
                "a carrot with startsMilk didn't start the cow's milk");
        helper.succeed();
    }

    // --- CareGameTests ---

    // Hungry on days 10 and 11, so on day 12 she has no milk, and the herd book agrees.
    @Scenario
    public static void hungryCowGivesNoMilkNextDay(ScenarioHelper helper) {
        EntityCow cow = mother(helper, EntityCow.class, 0.5);
        HerdBooks.register(new ItemStack(HerdContent.HERD_BOOK), cow);
        FamiliarityCare.settle(cow, clock(10L));
        long clock = clock(12L) + 1_000L;
        helper.setClock(clock);
        EntityPlayer player = helper.player();

        helper.rightClick(player, cow, new ItemStack(Items.BUCKET));

        helper.checkEquals(Items.BUCKET, player.getHeldItemMainhand().getItem(), "what a cow that went hungry yesterday gave");
        long now = helper.world().getTotalWorldTime();
        HerdEntry entry = HerdStatus.entry(HerdBooks.capture(cow, now).orElseThrow(AssertionError::new),
                HerdBookData.get(helper.world()).ledger().node(cow.getUniqueID()), now, clock, true);
        int left = -1;
        for (HerdEntry.Line line : entry.lines()) {
            if (line.kind() == StatKind.MILK && line.text() instanceof TextComponentTranslation) {
                Object[] args = ((TextComponentTranslation) line.text()).getFormatArgs();
                // milk_flowing(left, perDay) while she nurses, milk_left(time, left, perDay) after.
                left = ((Number) args[args.length - 2]).intValue();
            }
        }
        helper.checkEquals(0, left, "the milkings the herd book shows left");
        helper.succeed();
    }

    // A hungry day is just a day she isn't milked: it counts towards drying up like any other.
    @Scenario
    public static void hungryDaysCountTowardsDryingUp(ScenarioHelper helper) {
        EntityCow cow = mother(helper, EntityCow.class, 0.5);
        long endsBefore = traits(helper, cow).get(LACTATION).endsAt(keep());
        FamiliarityCare.settle(cow, clock(10L));
        FamiliarityCare.settle(cow, clock(12L));
        helper.checkEquals(endsBefore, traits(helper, cow).get(LACTATION).endsAt(keep()), "her milk's end after two hungry days");
        helper.succeed();
    }

    @Scenario
    public static void largeCowMilkedTwiceCostsTen(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, mother(helper, EntityCow.class, 0.7), 0.8);
        assertMilks(helper, cow, Items.MILK_BUCKET);
        assertMilks(helper, cow, Items.MILK_BUCKET);
        assertFamiliarity(helper, cow, 0.7);
        helper.succeed();
    }

    @Scenario
    public static void milkAndShearRefusalsAreSeparate(ScenarioHelper helper) {
        EntitySheep ewe = withFamiliarity(helper, mother(helper, EntitySheep.class, 0.5), 0.6);
        ShearActions.refuseShearing(ewe, null);
        assertMilks(helper, ewe, MilkContent.SHEEP_MILK_BUCKET);
        helper.succeed();
    }

    @Scenario
    public static void mooshroomRefusalBlocksStew(ScenarioHelper helper) {
        EntityMooshroom mooshroom = withFamiliarity(helper, female(helper, EntityMooshroom.class), 0.8);
        MilkActions.refuseMilking(mooshroom, null);
        EntityPlayer player = helper.player();
        helper.rightClick(player, mooshroom, new ItemStack(Items.BOWL));
        helper.checkEquals(Items.BOWL, player.getHeldItemMainhand().getItem(), "what a mooshroom that refused today gave");
        assertFamiliarity(helper, mooshroom, 0.8);
        helper.succeed();
    }

    @Scenario
    public static void mooshroomStewCostsFamiliarity(ScenarioHelper helper) {
        EntityMooshroom mooshroom = withFamiliarity(helper, female(helper, EntityMooshroom.class), 0.8);
        EntityPlayer player = helper.player();
        helper.rightClick(player, mooshroom, new ItemStack(Items.BOWL));
        helper.checkEquals(Items.MUSHROOM_STEW, player.getHeldItemMainhand().getItem(), "what the mooshroom gave");
        assertFamiliarity(helper, mooshroom, 0.75);
        helper.succeed();
    }

    // At 50% an animal never refuses: fifty tries, each with today's milking given back.
    @Scenario
    public static void noRefusalAtFiftyPercent(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, mother(helper, EntityCow.class, 0.5), 0.5);
        for (int i = 0; i < 50; i++) {
            AnimalTraits traits = traits(helper, cow);
            Lactation lactation = traits.get(LACTATION);
            AnimalStore.set(cow, traits.with(CARE, traits.get(CARE).fed(0.5, traits.get(CARE).lastFedTick()))
                    .with(LACTATION, new Lactation(lactation.milkUntil(), lactation.youngUntil(), -1L, 0, lactation.graceGiven())));
            assertMilks(helper, cow, Items.MILK_BUCKET);
        }
        helper.checkEquals(Refusals.NONE, traits(helper, cow).get(CARE).refusals(), "a cow at 50%'s refusals");
        helper.succeed();
    }

    // A cow with no milk gives the usual reply; a refusal never covers up another reason.
    @Scenario
    public static void refusalNeverRollsForADryCow(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        AnimalTraits traits = traits(helper, cow);
        AnimalStore.set(cow, traits.with(CARE, traits.get(CARE).fed(0.35, -1L).withOrigin(Origin.FARM)).with(LACTATION, Lactation.NONE.withGraceGiven()));
        EntityPlayer player = helper.player();
        for (int i = 0; i < 50; i++) {
            helper.rightClick(player, cow, player.getHeldItemMainhand().isEmpty() ? new ItemStack(Items.BUCKET) : player.getHeldItemMainhand());
        }
        helper.checkEquals(Items.BUCKET, player.getHeldItemMainhand().getItem(), "what a dry cow gave");
        helper.checkEquals(Refusals.NONE, traits(helper, cow).get(CARE).refusals(), "a dry cow's refusals");
        helper.succeed();
    }

    @Scenario
    public static void refusedMilkingCostsNothing(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, mother(helper, EntityCow.class, 0.0), 0.8);
        assertMilks(helper, cow, Items.MILK_BUCKET);
        assertMilks(helper, cow, Items.BUCKET);
        assertFamiliarity(helper, cow, 0.75);
        helper.succeed();
    }

    @Scenario
    public static void refusedShearingSpendsTheDay(ScenarioHelper helper) {
        EntitySheep sheep = withFamiliarity(helper, female(helper, EntitySheep.class), 0.4);
        EntityPlayer player = helper.player();
        ShearActions.refuseShearing(sheep, player);
        helper.rightClick(player, sheep, new ItemStack(Items.SHEARS));
        helper.check(!sheep.getSheared(), "a sheep that refused today was sheared");
        helper.checkEquals(0, player.getHeldItemMainhand().getItemDamage(), "the shears' wear after a refusal");
        assertFamiliarity(helper, sheep, 0.4);
        helper.succeed();
    }

    // The dispenser asks ShearActions.withholds.
    @Scenario
    public static void refusedShearingStopsADispenser(ScenarioHelper helper) {
        EntitySheep sheep = withFamiliarity(helper, female(helper, EntitySheep.class), 0.6);
        ShearActions.refuseShearing(sheep, null);
        helper.check(ShearActions.withholds(sheep, new ItemStack(Items.SHEARS)), "a sheep that refused today isn't withheld from a dispenser");
        dispenseShears(helper, sheep);
        helper.check(!sheep.getSheared(), "a sheep that refused today was sheared by a dispenser");
        helper.succeed();
    }

    @Scenario
    public static void dispenserShearingCostsFamiliarity(ScenarioHelper helper) {
        EntitySheep sheep = withFamiliarity(helper, female(helper, EntitySheep.class), 0.8);
        dispenseShears(helper, sheep);
        helper.check(sheep.getSheared(), "the dispenser didn't shear a familiar sheep");
        assertFamiliarity(helper, sheep, 0.75);
        helper.succeed();
    }

    // Switched off, shearing a mooshroom is vanilla's: it turns into a cow, and nothing is counted. (1.12.2's cow
    // doesn't carry the mooshroom's record, so there's no familiarity to check on it.)
    @Scenario
    public static void shearingSwitchedOffLeavesItToVanilla(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:mooshroom\": {\"shearing\": false}}}");
        EntityMooshroom mooshroom = withFamiliarity(helper, female(helper, EntityMooshroom.class), 0.8);
        shearMooshroom(helper, mooshroom);
        for (EntityCow cow : helper.entities(EntityCow.class)) {
            if (!(cow instanceof EntityMooshroom)) {
                helper.check(!ShearRules.shearedToday(traits(helper, cow).get(LAST_SHEARED), helper.world().getWorldTime()),
                        "the cow counts as sheared today");
            }
        }
        helper.succeed();
    }

    // Under the familiarity threshold the animal would be turned away as not familiar; switched off, it isn't.
    @Scenario
    public static void shearingSwitchedOffNeverAsksForFamiliarity(ScenarioHelper helper) {
        switchedOffMooshroomShears(helper, 0.1);
    }

    // Below refusalBelow, with the roll forced to always refuse: a species switched off for shearing still shears.
    @Scenario
    public static void shearingSwitchedOffRollsNoRefusal(ScenarioHelper helper) {
        switchedOffMooshroomShears(helper, 0.45);
    }

    private static void switchedOffMooshroomShears(ScenarioHelper helper, double familiarity) {
        helper.useConfig("{\"tuning\": {\"refusalBelow\": 0.5, \"refusalChance\": 1.0, \"familiarityThreshold\": 0.3}, "
                + "\"species\": {\"minecraft:mooshroom\": {\"shearing\": false}}}");
        EntityMooshroom mooshroom = withFamiliarity(helper, female(helper, EntityMooshroom.class), familiarity);
        helper.check(!ShearActions.withholds(mooshroom, new ItemStack(Items.SHEARS)), "a mooshroom switched off for shearing is withheld");
        shearMooshroom(helper, mooshroom);
        long today = GameDay.of(helper.world().getWorldTime());
        helper.check(!traits(helper, mooshroom).get(CARE).refusals().refused(Refusable.SHEARING, today), "the shearing was refused");
        helper.succeed();
    }

    private static void shearMooshroom(ScenarioHelper helper, EntityMooshroom mooshroom) {
        EntityPlayer player = helper.playerInWorld();
        helper.rightClick(player, mooshroom, new ItemStack(Items.SHEARS));
        helper.check(mooshroom.isDead, "the mooshroom was not sheared");
    }

    // --- helpers ---

    // A female that just gave birth, sized at a point of her species range: 0 is the smallest, 1 the largest.
    static <T extends EntityAnimal> T mother(ScenarioHelper helper, Class<T> type, double point) {
        T animal = female(helper, type);
        SizeSettings size = BarnyardConfig.current().sizeFor(Species.id(animal));
        double scale = size.femaleScale() - size.variation() + 2.0 * size.variation() * point;
        long now = helper.world().getTotalWorldTime();
        AnimalStore.set(animal, AnimalTraits.of(Sex.FEMALE, scale).with(CARE, FamiliarityState.NONE.fed(1.0, -1L))
                .with(LACTATION, Lactation.NONE.afterBirth(now, now + 24_000L, 72_000L)));
        return animal;
    }

    // An empty bucket on the animal, and what's in the hand after.
    static void assertMilks(ScenarioHelper helper, EntityAnimal animal, Item milk) {
        EntityPlayer player = helper.player();
        helper.rightClick(player, animal, new ItemStack(Items.BUCKET));
        helper.checkEquals(milk, player.getHeldItemMainhand().getItem(), "what a bucket on " + animal.getName() + " became");
    }

    private static void assertBucketDoesNothing(ScenarioHelper helper, EntityCow cow) {
        Lactation before = traits(helper, cow).get(LACTATION);
        assertMilks(helper, cow, Items.BUCKET);
        helper.checkEquals(before, traits(helper, cow).get(LACTATION), "the lactation after the bucket");
    }

    private static long keep() {
        return BarnyardConfig.current().tuning().milkKeepsFlowingTicks();
    }

    // A dispenser beside the animal, facing it, fires shears once.
    private static void dispenseShears(ScenarioHelper helper, EntityAnimal animal) {
        BlockPos target = new BlockPos(animal);
        BlockPos at = target.west();
        helper.world().setBlockState(at, Blocks.DISPENSER.getDefaultState().withProperty(BlockDispenser.FACING, EnumFacing.EAST));
        helper.cleanUp(() -> helper.world().setBlockToAir(at));
        BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.getObject(Items.SHEARS).dispense(new BlockSourceImpl(helper.world(), at), new ItemStack(Items.SHEARS));
    }

    private static InventoryCrafting grid(Item... items) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < items.length; i++) {
            grid.setInventorySlotContents(i, new ItemStack(items[i]));
        }
        return grid;
    }
}
