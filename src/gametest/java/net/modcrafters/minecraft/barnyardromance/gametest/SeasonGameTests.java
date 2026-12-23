package net.modcrafters.minecraft.barnyardromance.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsFeature;
import net.modcrafters.minecraft.barnyardromance.eggs.api.Laying;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonItems;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.sheep.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Constitution;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.AnimalPhase;
import net.modcrafters.minecraft.barnyardromance.core.AnimalTicks;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.event.AnimalEvent;
import net.modcrafters.minecraft.barnyardromance.core.event.Events;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonState;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.barnyardromance.stats.LiveFacts;
import net.modcrafters.minecraft.barnyardromance.stats.api.AnimalFacts;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatsApi;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.gametest.BreedingGameTests.female;
import static net.modcrafters.minecraft.barnyardromance.gametest.BreedingGameTests.forceBirth;
import static net.modcrafters.minecraft.barnyardromance.gametest.BreedingGameTests.male;
import static net.modcrafters.minecraft.barnyardromance.gametest.BreedingGameTests.traits;

// In-game checks for what the seasons do to animals. Each test sets Hearth Lib's test season and warmth for the moment
// it needs them and puts back what was there before (tests run side by side), so tests beside it never see a season. A
// test that ticks for a while holds seasons on (holdSeasonsOn) with no season anywhere, which changes no other test's
// animals.
public final class SeasonGameTests {
    public static final List<BreedingGameTests.Case> CASES = List.of(
            new BreedingGameTests.Case("winter_calf_in_the_cold_is_chilled", 20, SeasonGameTests::winterCalfInTheColdIsChilled),
            new BreedingGameTests.Case("winter_calf_in_a_warm_barn_is_not_chilled", 20, SeasonGameTests::winterCalfInAWarmBarnIsNotChilled),
            new BreedingGameTests.Case("winter_chick_hatched_cold_is_chilled", 20, SeasonGameTests::winterChickHatchedColdIsChilled),
            new BreedingGameTests.Case("early_summer_calf_is_summer_born", 20, SeasonGameTests::earlySummerCalfIsSummerBorn),
            new BreedingGameTests.Case("no_seasons_mod_no_marks", 20, SeasonGameTests::noSeasonsModNoMarks),
            new BreedingGameTests.Case("switched_off_species_is_never_chilled", 20, SeasonGameTests::switchedOffSpeciesIsNeverChilled),
            new BreedingGameTests.Case("chilled_calf_grows_slower", 400, SeasonGameTests::chilledCalfGrowsSlower),
            new BreedingGameTests.Case("winter_shearing_in_the_cold_chills", 40, SeasonGameTests::winterShearingInTheColdChills),
            new BreedingGameTests.Case("winter_shearing_in_a_warm_barn_does_not_chill", 20, SeasonGameTests::winterShearingInAWarmBarnDoesNotChill),
            new BreedingGameTests.Case("shearing_chill_wears_off_when_wool_grows_back", 40, SeasonGameTests::shearingChillWearsOffWhenWoolGrowsBack),
            new BreedingGameTests.Case("chill_lifts_when_seasons_switch_off", 40, SeasonGameTests::chillLiftsWhenSeasonsSwitchOff),
            new BreedingGameTests.Case("spring_wool_factor_reaches_the_drops", 20, SeasonGameTests::springWoolFactorReachesTheDrops),
            new BreedingGameTests.Case("every_stack_of_a_spring_shearing_gets_the_bonus", 20, SeasonGameTests::everyStackOfASpringShearingGetsTheBonus),
            new BreedingGameTests.Case("warming_tonic_crafts", 20, SeasonGameTests::warmingTonicCrafts),
            new BreedingGameTests.Case("three_tonic_days_cure_a_chilled_calf", 20, SeasonGameTests::threeTonicDaysCureAChilledCalf),
            new BreedingGameTests.Case("tonic_refused_when_not_chilled", 20, SeasonGameTests::tonicRefusedWhenNotChilled),
            new BreedingGameTests.Case("second_tonic_same_day_refused", 20, SeasonGameTests::secondTonicSameDayRefused),
            new BreedingGameTests.Case("chilled_kid_grows_up_frail", 20, SeasonGameTests::chilledKidGrowsUpFrail),
            new BreedingGameTests.Case("cured_kid_grows_up_plain", 20, SeasonGameTests::curedKidGrowsUpPlain),
            new BreedingGameTests.Case("summer_born_kid_grows_up_hardy", 20, SeasonGameTests::summerBornKidGrowsUpHardy),
            new BreedingGameTests.Case("frail_parents_have_unmarked_young", 20, SeasonGameTests::frailParentsHaveUnmarkedYoung),
            new BreedingGameTests.Case("frail_size_step_reaches_applied_size", 20, SeasonGameTests::frailSizeStepReachesAppliedSize),
            new BreedingGameTests.Case("winter_refusal_skips_love_until_midnight", 20, SeasonGameTests::winterRefusalSkipsLoveUntilMidnight),
            new BreedingGameTests.Case("a_refusal_from_yesterday_is_forgotten", 20, SeasonGameTests::aRefusalFromYesterdayIsForgotten),
            new BreedingGameTests.Case("no_refusal_outside_winter", 20, SeasonGameTests::noRefusalOutsideWinter),
            new BreedingGameTests.Case("cold_hen_skips_winter_day", 20, SeasonGameTests::coldHenSkipsWinterDay),
            new BreedingGameTests.Case("lit_coop_keeps_winter_eggs", 20, SeasonGameTests::litCoopKeepsWinterEggs),
            new BreedingGameTests.Case("autumn_rut_makes_males_fight_more_and_mate_cheaper", 20, SeasonGameTests::autumnRutMakesMalesFightMoreAndMateCheaper),
            new BreedingGameTests.Case("spring_eggs_hatch_sooner_and_more_often", 20, SeasonGameTests::springEggsHatchSoonerAndMoreOften),
            new BreedingGameTests.Case("herd_book_shows_frail", 20, SeasonGameTests::herdBookShowsFrail),
            new BreedingGameTests.Case("spring_bonus_comes_back_next_spring", 20, SeasonGameTests::springBonusComesBackNextSpring),
            new BreedingGameTests.Case("a_sheared_mooshrooms_cow_is_not_chilled", 20, SeasonGameTests::aShearedMooshroomsCowIsNotChilled),
            new BreedingGameTests.Case("a_kid_grown_up_without_seasons_loses_its_chill", 20, SeasonGameTests::aKidGrownUpWithoutSeasonsLosesItsChill),
            new BreedingGameTests.Case("a_locked_summer_born_calf_stays_a_baby", 40, SeasonGameTests::aLockedSummerBornCalfStaysABaby)
    );

    private SeasonGameTests() {
    }

    public static void winterCalfInTheColdIsChilled(GameTestHelper helper) {
        Animal calf = bornIn(helper, Optional.of(SubSeason.MID_WINTER), false);
        SeasonState state = state(helper, calf);
        helper.assertTrue(state.chill().cause() == SeasonState.Cause.BIRTH, "a winter calf in the cold isn't chilled: " + state);
        helper.assertTrue(state.bornIn().equals(Optional.of(SubSeason.MID_WINTER)), "born in " + state.bornIn());
        helper.succeed();
    }

    public static void winterCalfInAWarmBarnIsNotChilled(GameTestHelper helper) {
        Animal calf = bornIn(helper, Optional.of(SubSeason.MID_WINTER), true);
        SeasonState state = state(helper, calf);
        helper.assertTrue(!state.chilled(), "a winter calf in a warm barn is chilled: " + state);
        helper.assertTrue(state.bornIn().equals(Optional.of(SubSeason.MID_WINTER)), "born in " + state.bornIn());
        helper.succeed();
    }

    public static void winterChickHatchedColdIsChilled(GameTestHelper helper) {
        Animal chick = GameTestCompat.spawn(helper, EntityTypes.CHICKEN, 3, 1, 3);
        chick.setBaby(true);
        Services.DATA.set(chick, AnimalTraits.of(Sex.FEMALE, 1.0));
        withSeason(Optional.of(SubSeason.EARLY_WINTER), false, () -> Events.post(
                new AnimalEvent.Hatched(helper.getLevel(), chick, null, AnimalEvent.Hatch.NEST)));
        helper.assertTrue(state(helper, chick).chill().cause() == SeasonState.Cause.BIRTH, "a winter chick in the cold isn't chilled: " + state(helper, chick));
        helper.succeed();
    }

    public static void earlySummerCalfIsSummerBorn(GameTestHelper helper) {
        Animal calf = bornIn(helper, Optional.of(SubSeason.EARLY_SUMMER), false);
        SeasonState state = state(helper, calf);
        helper.assertTrue(state.bornIn().equals(Optional.of(SubSeason.EARLY_SUMMER)) && !state.chilled(), "an early summer calf: " + state);
        withSeason(Optional.empty(), false, () -> {
            double factor = FeaturesRepository.get(SeasonsApi.class).growthFactor(calf);
            helper.assertTrue(Math.abs(factor - 0.75) < 1.0e-9, "a summer-born calf grows at " + factor);
        });
        helper.succeed();
    }

    public static void noSeasonsModNoMarks(GameTestHelper helper) {
        Animal calf = birth(helper);
        helper.assertTrue(state(helper, calf).equals(SeasonState.NONE), "with no seasons a calf has " + state(helper, calf));
        helper.succeed();
    }

    public static void switchedOffSpeciesIsNeverChilled(GameTestHelper helper) {
        BarnyardConfig config = BarnyardConfig.current();
        BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:cow\": {\"seasons\": false}}}"));
        try {
            Animal calf = bornIn(helper, Optional.of(SubSeason.MID_WINTER), false);
            helper.assertTrue(state(helper, calf).equals(SeasonState.NONE), "a cow with seasons off has " + state(helper, calf));
        } finally {
            BarnyardConfig.set(config);
        }
        helper.succeed();
    }

    // Seasons on but no season anywhere, so only the chill this test gives one calf slows it: it grows two ticks in three.
    public static void chilledCalfGrowsSlower(GameTestHelper helper) {
        Animal chilled = calf(helper, 2);
        Animal plain = calf(helper, 6);
        Services.DATA.set(chilled, traits(helper, chilled).with(SeasonSlices.SEASONS, SeasonState.NONE.withChill(
                new SeasonState.Chill(SeasonState.Cause.BIRTH, helper.getLevel().getGameTime(), 0, -1L))));
        int chilledStart = chilled.getAge();
        int plainStart = plain.getAge();
        Runnable release = holdSeasonsOn();
        helper.runAfterDelay(300, () -> {
            release.run();
            int chilledGrew = chilled.getAge() - chilledStart;
            int plainGrew = plain.getAge() - plainStart;
            helper.assertTrue(Math.abs(plainGrew - 300) <= 5, "the plain calf grew " + plainGrew);
            helper.assertTrue(Math.abs(chilledGrew - 200) <= 5, "the chilled calf grew " + chilledGrew + " while the plain one grew " + plainGrew);
            helper.succeed();
        });
    }

    // Sheared in the cold in winter: Chilled, and from the next tick a lot slower.
    public static void winterShearingInTheColdChills(GameTestHelper helper) {
        Sheep sheep = (Sheep) female(helper, EntityTypes.SHEEP);
        withSeason(Optional.of(SubSeason.MID_WINTER), false, () -> GameTestCompat.useOn(sheep, FoodGameTests.holding(helper, Items.SHEARS)));
        helper.assertTrue(sheep.isSheared(), "the sheep wasn't sheared");
        helper.assertTrue(state(helper, sheep).chill().cause() == SeasonState.Cause.SHEARING, "a sheep shorn in the cold isn't chilled: " + state(helper, sheep));
        Runnable release = holdSeasonsOn();
        helper.runAfterDelay(2, () -> {
            release.run();
            double speed = sheep.getAttribute(Attributes.MOVEMENT_SPEED).getValue();
            double base = sheep.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
            helper.assertTrue(Math.abs(speed - 0.6 * base) < 1.0e-6, "a chilled sheep moves at " + speed + " of " + base);
            helper.succeed();
        });
    }

    public static void winterShearingInAWarmBarnDoesNotChill(GameTestHelper helper) {
        Sheep sheep = (Sheep) female(helper, EntityTypes.SHEEP);
        withSeason(Optional.of(SubSeason.MID_WINTER), true, () -> GameTestCompat.useOn(sheep, FoodGameTests.holding(helper, Items.SHEARS)));
        helper.assertTrue(sheep.isSheared(), "the sheep wasn't sheared");
        helper.assertTrue(!state(helper, sheep).chilled(), "a sheep shorn in a warm barn is chilled: " + state(helper, sheep));
        helper.succeed();
    }

    public static void shearingChillWearsOffWhenWoolGrowsBack(GameTestHelper helper) {
        Sheep sheep = (Sheep) female(helper, EntityTypes.SHEEP);
        chill(helper, sheep, SeasonState.Cause.SHEARING);
        sheep.setSheared(false);
        Runnable release = holdSeasonsOn();
        helper.runAfterDelay(2, () -> {
            release.run();
            helper.assertTrue(!state(helper, sheep).chilled(), "a sheep with its wool back is still chilled: " + state(helper, sheep));
            assertSpeed(helper, sheep, 1.0);
            helper.succeed();
        });
    }

    // When seasons stop applying to it the animal isn't slowed, but it stays Chilled for when they apply again. Seasons
    // are switched off for pigs alone (no other season test uses them): the shared test season can't be switched off
    // while tests beside this one hold it.
    public static void chillLiftsWhenSeasonsSwitchOff(GameTestHelper helper) {
        Animal pig = female(helper, EntityTypes.PIG);
        chill(helper, pig, SeasonState.Cause.BIRTH);
        Runnable release = holdSeasonsOn();
        helper.runAfterDelay(2, () -> {
            assertSpeed(helper, pig, 0.6);
            BarnyardConfig config = BarnyardConfig.current();
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:pig\": {\"seasons\": false}}}"));
            helper.runAfterDelay(2, () -> {
                BarnyardConfig.set(config);
                release.run();
                assertSpeed(helper, pig, 1.0);
                helper.assertTrue(state(helper, pig).chilled(), "switching seasons off forgot the chill");
                helper.succeed();
            });
        });
    }

    // A factor of 0 leaves nothing to drop, so the spring factor is seen in the wool itself.
    public static void springWoolFactorReachesTheDrops(GameTestHelper helper) {
        BarnyardConfig config = BarnyardConfig.current();
        BarnyardConfig.set(BarnyardConfig.parse("{\"seasons\": {\"springWoolFactor\": 0}}"));
        try {
            Sheep sheep = (Sheep) female(helper, EntityTypes.SHEEP);
            // Only what this shearing drops: a test beside this one may have dropped wool nearby.
            int before = woolNear(helper, sheep);
            withSeason(Optional.of(SubSeason.MID_SPRING), true, () -> GameTestCompat.useOn(sheep, FoodGameTests.holding(helper, Items.SHEARS)));
            helper.assertTrue(sheep.isSheared(), "the sheep wasn't sheared");
            int wool = woolNear(helper, sheep) - before;
            helper.assertTrue(wool == 0, "spring's first shearing at a factor of 0 dropped " + wool + " wool");
            helper.assertTrue(state(helper, sheep).shornThisSpring(), "the first spring shearing wasn't remembered");
        } finally {
            BarnyardConfig.set(config);
        }
        helper.succeed();
    }

    // The honey bottle's own bottle stays with the tonic: it comes back when an animal drinks it.
    public static void warmingTonicCrafts(GameTestHelper helper) {
        CraftingInput input = CraftingInput.of(3, 1, List.of(new ItemStack(Items.HONEY_BOTTLE), new ItemStack(Items.SWEET_BERRIES), new ItemStack(Items.WHEAT)));
        Optional<RecipeHolder<CraftingRecipe>> recipe = GameTestCompat.craftingRecipe(helper, input);
        helper.assertTrue(recipe.isPresent() && recipe.get().id().toString().contains("barnyard_romance:warming_tonic"),
                "a honey bottle, berries and wheat make " + recipe.map(holder -> holder.id().toString()).orElse("nothing"));
        for (ItemStack left : recipe.get().value().getRemainingItems(input)) {
            helper.assertTrue(left.isEmpty(), "crafting a tonic handed back " + left);
        }
        helper.succeed();
    }

    // The first dose of a course, then the last: two days already given, the third (on any later day) cures.
    public static void threeTonicDaysCureAChilledCalf(GameTestHelper helper) {
        Animal calf = GameTestCompat.spawn(helper, EntityTypes.COW, 3, 1, 3);
        calf.setAge(-20_000);
        Services.DATA.set(calf, AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.fed(1.0, -1L)));
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        chill(helper, calf, SeasonState.Cause.BIRTH);

        Player player = FoodGameTests.holding(helper, SeasonItems.WARMING_TONIC);
        FamiliarityActions.interact(calf, player, InteractionHand.MAIN_HAND);
        SeasonState.Chill first = state(helper, calf).chill();
        helper.assertTrue(first.chilled() && first.doses() == 1 && first.lastDoseDay() == today, "after the first dose: " + first);
        helper.assertTrue(!player.getMainHandItem().is(SeasonItems.WARMING_TONIC), "the tonic wasn't drunk");
        helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 1,
                player.getInventory().countItem(Items.GLASS_BOTTLE) + " bottles came back from the tonic");
        helper.assertTrue(BreedingGameTests.traits(helper, calf).get(CARE).hunger().lastAteDay() == today, "the tonic didn't count as a meal");

        Services.DATA.set(calf, BreedingGameTests.traits(helper, calf).with(SeasonSlices.SEASONS,
                state(helper, calf).withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, first.since(), 2, today - 2L))));
        FamiliarityActions.interact(calf, FoodGameTests.holding(helper, SeasonItems.WARMING_TONIC), InteractionHand.MAIN_HAND);
        helper.assertTrue(!state(helper, calf).chilled(), "three days of tonic didn't cure the calf: " + state(helper, calf));
        helper.succeed();
    }

    public static void tonicRefusedWhenNotChilled(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        Player player = FoodGameTests.holding(helper, SeasonItems.WARMING_TONIC);
        FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a cow that isn't chilled drank the tonic");
        helper.succeed();
    }

    public static void secondTonicSameDayRefused(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        Services.DATA.set(cow, BreedingGameTests.traits(helper, cow).with(SeasonSlices.SEASONS, SeasonState.NONE.withChill(
                new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 1, today))));
        Player player = FoodGameTests.holding(helper, SeasonItems.WARMING_TONIC);
        FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "a second tonic on the same day was drunk");
        helper.assertTrue(state(helper, cow).chill().doses() == 1, "a second tonic on the same day counted: " + state(helper, cow).chill());
        helper.succeed();
    }

    // A shearing may drop its wool as several stacks; each is sized on its own, and all of them are spring's first.
    public static void everyStackOfASpringShearingGetsTheBonus(GameTestHelper helper) {
        Sheep sheep = (Sheep) female(helper, EntityTypes.SHEEP);
        double[] factors = new double[2];
        withSeason(Optional.of(SubSeason.MID_SPRING), true, () -> {
            factors[0] = FeaturesRepository.get(SeasonsApi.class).shearWool(sheep);
            factors[1] = FeaturesRepository.get(SeasonsApi.class).shearWool(sheep);
        });
        helper.assertTrue(factors[0] == 1.5 && factors[1] == 1.5, "the stacks of one spring shearing got " + factors[0] + " and " + factors[1]);
        helper.succeed();
    }

    // An L calf that grows up Chilled is an M Frail cow, with a fifth less health than a plain cow.
    public static void chilledKidGrowsUpFrail(GameTestHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        Animal plain = grownUp(helper, kid(helper, 6, size, SeasonState.NONE));
        Animal calf = kid(helper, 2, size, SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 0, -1L)));
        grownUp(helper, calf);
        AnimalTraits traits = traits(helper, calf);
        SeasonState state = traits.get(SeasonSlices.SEASONS);
        helper.assertTrue(state.mark() == SeasonState.Mark.FRAIL && !state.chilled(), "a calf grown up chilled: " + state);
        helper.assertTrue(traits.get(Constitution.SLICE).factor() == 0.8, "a frail cow's constitution is " + traits.get(Constitution.SLICE));
        helper.assertTrue(SizeClasses.of(Sex.FEMALE, traits.scale(), size) == SizeClass.M, "a frail L calf grew up " + SizeClasses.of(Sex.FEMALE, traits.scale(), size));
        helper.assertTrue(Math.abs(calf.getMaxHealth() - 0.8F * plain.getMaxHealth()) < 1.0e-4F, "a frail cow has " + calf.getMaxHealth() + " of " + plain.getMaxHealth() + " health");
        helper.succeed();
    }

    public static void curedKidGrowsUpPlain(GameTestHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        Animal calf = grownUp(helper, kid(helper, 2, size, SeasonState.NONE.withBornIn(Optional.of(SubSeason.MID_WINTER))));
        AnimalTraits traits = traits(helper, calf);
        helper.assertTrue(traits.get(SeasonSlices.SEASONS).mark() == SeasonState.Mark.NONE, "a cured calf grew up " + traits.get(SeasonSlices.SEASONS));
        helper.assertTrue(traits.get(Constitution.SLICE).equals(Constitution.ONE), "a cured calf's constitution is " + traits.get(Constitution.SLICE));
        helper.assertTrue(Math.abs(traits.scale() - size.femaleScale()) < 1.0e-9, "a cured calf's scale changed to " + traits.scale());
        helper.succeed();
    }

    public static void summerBornKidGrowsUpHardy(GameTestHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        Animal plain = grownUp(helper, kid(helper, 6, size, SeasonState.NONE));
        Animal calf = grownUp(helper, kid(helper, 2, size, SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER))));
        AnimalTraits traits = traits(helper, calf);
        helper.assertTrue(traits.get(SeasonSlices.SEASONS).mark() == SeasonState.Mark.HARDY, "a summer-born calf grew up " + traits.get(SeasonSlices.SEASONS));
        helper.assertTrue(traits.get(Constitution.SLICE).factor() == 1.15, "a hardy cow's constitution is " + traits.get(Constitution.SLICE));
        helper.assertTrue(Math.abs(traits.scale() - size.femaleScale()) < 1.0e-9, "a hardy cow's scale changed to " + traits.scale());
        helper.assertTrue(Math.abs(calf.getMaxHealth() - 1.15F * plain.getMaxHealth()) < 1.0e-3F, "a hardy cow has " + calf.getMaxHealth() + " of " + plain.getMaxHealth() + " health");
        helper.succeed();
    }

    public static void frailParentsHaveUnmarkedYoung(GameTestHelper helper) {
        Animal mother = female(helper, EntityTypes.COW);
        Animal father = male(helper, EntityTypes.COW);
        for (Animal parent : List.of(mother, father)) {
            AnimalTraits traits = traits(helper, parent);
            Services.DATA.set(parent, traits.with(Constitution.SLICE, new Constitution(0.8))
                    .with(SeasonSlices.SEASONS, traits.get(SeasonSlices.SEASONS).withMark(SeasonState.Mark.FRAIL)));
        }
        mother.setInLove(null);
        father.setInLove(null);
        mother.spawnChildFromBreeding(helper.getLevel(), father);
        Animal calf = forceBirth(helper, mother).get(0);
        helper.assertTrue(traits(helper, calf).get(Constitution.SLICE).equals(Constitution.ONE), "a calf of frail parents has " + traits(helper, calf).get(Constitution.SLICE));
        helper.assertTrue(state(helper, calf).mark() == SeasonState.Mark.NONE, "a calf of frail parents is " + state(helper, calf).mark());
        helper.succeed();
    }

    // The smaller scale is the one the body shows (on 1.20.1, the applied size the client reads).
    public static void frailSizeStepReachesAppliedSize(GameTestHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        Animal calf = grownUp(helper, kid(helper, 2, size, SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 0, -1L))));
        double scale = traits(helper, calf).scale();
        helper.assertTrue(Math.abs(scale - (size.femaleScale() - size.variation() / 2.0)) < 1.0e-9, "a frail cow's scale is " + scale);
        helper.assertTrue(Math.abs(AnimalSex.currentScale(calf) - scale) < 1.0e-6, "the body shows " + AnimalSex.currentScale(calf) + ", not " + scale);
        helper.succeed();
    }

    // A calf at the middle of the female range (an L), with the season state given.
    private static Animal kid(GameTestHelper helper, int x, SizeSettings size, SeasonState state) {
        Animal calf = GameTestCompat.spawn(helper, EntityTypes.COW, x, 1, 3);
        calf.setAge(-20_000);
        Services.DATA.set(calf, AnimalTraits.of(Sex.FEMALE, size.femaleScale()).withSizeRange(size).with(SeasonSlices.SEASONS, state));
        return calf;
    }

    // Grows the calf up now, with seasons on (but no season anywhere) while it does.
    private static Animal grownUp(GameTestHelper helper, Animal calf) {
        withSeason(Optional.empty(), false, () -> calf.setAge(0));
        return calf;
    }

    // With every winter female refusing, a fed cow eats but isn't in love, and stays refused for the rest of the day even
    // when the chance is 0.
    public static void winterRefusalSkipsLoveUntilMidnight(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        withConfig("{\"seasons\": {\"winterRefusalChance\": 1}}", () -> withSeason(Optional.of(SubSeason.MID_WINTER), false,
                () -> FamiliarityActions.interact(cow, FoodGameTests.holding(helper, Items.WHEAT), InteractionHand.MAIN_HAND)));
        helper.assertTrue(!cow.isInLove(), "a cow that refused is in love");
        helper.assertTrue(traits(helper, cow).get(CARE).hunger().lastAteDay() == today, "the refused meal didn't count");
        boolean[] refused = new boolean[1];
        withConfig("{\"seasons\": {\"winterRefusalChance\": 0}}", () -> withSeason(Optional.of(SubSeason.MID_WINTER), false,
                () -> refused[0] = FeaturesRepository.get(SeasonsApi.class).refusesLove(cow)));
        helper.assertTrue(refused[0], "a cow that refused today would fall in love before midnight");
        helper.succeed();
    }

    public static void aRefusalFromYesterdayIsForgotten(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        Services.DATA.set(cow, traits(helper, cow).with(SeasonSlices.SEASONS, SeasonState.NONE.withLoveRefusedDay(today - 1L)));
        withConfig("{\"seasons\": {\"winterRefusalChance\": 0}}", () -> withSeason(Optional.of(SubSeason.MID_WINTER), false,
                () -> FamiliarityActions.interact(cow, FoodGameTests.holding(helper, Items.WHEAT), InteractionHand.MAIN_HAND)));
        helper.assertTrue(cow.isInLove(), "yesterday's refusal kept a cow out of love today");
        helper.succeed();
    }

    public static void noRefusalOutsideWinter(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        withConfig("{\"seasons\": {\"winterRefusalChance\": 1}}", () -> withSeason(Optional.of(SubSeason.MID_SPRING), false,
                () -> FamiliarityActions.interact(cow, FoodGameTests.holding(helper, Items.WHEAT), InteractionHand.MAIN_HAND)));
        helper.assertTrue(cow.isInLove(), "a cow refused love in spring");
        helper.succeed();
    }

    public static void coldHenSkipsWinterDay(GameTestHelper helper) {
        Laying laying = henDay(helper, false);
        helper.assertTrue(laying.planned() == 0, "a hen in the cold planned " + laying.planned() + " winter eggs");
        helper.succeed();
    }

    public static void litCoopKeepsWinterEggs(GameTestHelper helper) {
        Laying laying = henDay(helper, true);
        helper.assertTrue(laying.planned() > 0, "a hen in a lit coop planned no winter eggs");
        helper.succeed();
    }

    // A familiar hen's day 10 planned in mid winter, with every cold hen skipping it; no boxes or roosters in reach.
    private static Laying henDay(GameTestHelper helper, boolean warm) {
        Animal hen = EggGameTests.hen(helper, EggGameTests.mediumHen(), 1.0);
        long clock = EggGameTests.afterMidnight(10L);
        long before = helper.getLevel().getOverworldClockTime();
        try {
            GameTestCompat.setOverworldClock(helper, clock);
            FamiliarityCare.settle(hen, clock);
            withConfig("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 0, \"roosterRange\": 0}}}, \"seasons\": {\"winterNoEggChance\": 1}}",
                    () -> withSeason(Optional.of(SubSeason.MID_WINTER), warm, () -> EggLaying.serverTick(hen, helper.getLevel())));
        } finally {
            GameTestCompat.setOverworldClock(helper, before);
        }
        return Services.DATA.get(hen, EggsFeature.LAYING).orElse(Laying.NONE);
    }

    private static void withConfig(String json, Runnable body) {
        BarnyardConfig config = BarnyardConfig.current();
        BarnyardConfig.set(BarnyardConfig.parse(json));
        try {
            body.run();
        } finally {
            BarnyardConfig.set(config);
        }
    }

    // Checked through the factors the fights, matings and eggs read: a season held across ticks would change the fights
    // of the tests running beside this one.
    public static void autumnRutMakesMalesFightMoreAndMateCheaper(GameTestHelper helper) {
        Animal bull = male(helper, EntityTypes.COW);
        double[] f = new double[4];
        SeasonsApi seasons = FeaturesRepository.get(SeasonsApi.class);
        withSeason(Optional.of(SubSeason.MID_AUTUMN), false, () -> {
            f[0] = seasons.fightFactor(bull);
            f[1] = seasons.matingCostFactor(bull);
        });
        withSeason(Optional.of(SubSeason.MID_SPRING), false, () -> {
            f[2] = seasons.fightFactor(bull);
            f[3] = seasons.matingCostFactor(bull);
        });
        helper.assertTrue(f[0] == 1.5 && f[1] == 0.75, "in the autumn rut a bull fights at " + f[0] + " and mates at " + f[1]);
        helper.assertTrue(f[2] == 1.0 && f[3] == 1.0, "in spring a bull fights at " + f[2] + " and mates at " + f[3]);
        helper.succeed();
    }

    public static void springEggsHatchSoonerAndMoreOften(GameTestHelper helper) {
        Animal hen = EggGameTests.hen(helper, EggGameTests.mediumHen(), 1.0);
        double[] f = new double[3];
        SeasonsApi seasons = FeaturesRepository.get(SeasonsApi.class);
        withSeason(Optional.of(SubSeason.MID_SPRING), false, () -> {
            f[0] = seasons.hatchFactor(hen);
            f[1] = seasons.thrownHatchFactor(helper.getLevel(), hen.blockPosition(), "minecraft:chicken");
        });
        withSeason(Optional.of(SubSeason.MID_AUTUMN), false, () -> f[2] = seasons.hatchFactor(hen));
        helper.assertTrue(f[0] == 0.75 && f[1] == 1.5, "in spring a box egg takes " + f[0] + " and a thrown one hatches at " + f[1]);
        helper.assertTrue(f[2] == 1.0, "in autumn a box egg takes " + f[2]);
        helper.succeed();
    }

    // A Frail cow's stat sheet (the herd book, the card and Jade read the same lines) says so.
    public static void herdBookShowsFrail(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        Services.DATA.set(cow, traits(helper, cow).with(SeasonSlices.SEASONS, SeasonState.NONE.withMark(SeasonState.Mark.FRAIL)));
        List<Text> notes = FeaturesRepository.get(SeasonsApi.class).notes(traits(helper, cow), "minecraft:cow");
        helper.assertTrue(notes.equals(List.of(Text.of("gui.barnyard_romance.season.frail"))), "a frail cow's season notes are " + notes);
        AnimalFacts facts = LiveFacts.of(cow, helper.getLevel().getGameTime(), helper.getLevel().getOverworldClockTime()).orElseThrow();
        boolean shown = FeaturesRepository.get(StatsApi.class).lines(facts).stream()
                .anyMatch(line -> line.text().equals(Text.of("gui.barnyard_romance.season.frail")));
        helper.assertTrue(shown, "a frail cow's stat lines don't say Frail");
        helper.succeed();
    }

    // Once she has stood outside spring, last spring's shearing is forgotten, so next spring's first gets the bonus again.
    public static void springBonusComesBackNextSpring(GameTestHelper helper) {
        Sheep sheep = (Sheep) female(helper, EntityTypes.SHEEP);
        sheep.setSheared(true);
        Services.DATA.set(sheep, traits(helper, sheep).with(SeasonSlices.SEASONS, SeasonState.NONE.withSpringShearTick(5L)));
        withSeason(Optional.of(SubSeason.MID_SUMMER), true, () -> AnimalTicks.run(AnimalPhase.SERVER_AI_STEP, sheep, helper.getLevel()));
        helper.assertTrue(state(helper, sheep).springShearTick() == -1L, "last spring's shearing is still remembered in summer: " + state(helper, sheep));
        helper.succeed();
    }

    // A shorn mooshroom becomes a cow, which has no wool to grow back: the shearing chills nothing.
    public static void aShearedMooshroomsCowIsNotChilled(GameTestHelper helper) {
        Animal cow = female(helper, EntityTypes.COW);
        withSeason(Optional.of(SubSeason.MID_WINTER), false, () -> FeaturesRepository.get(SeasonsApi.class).afterShearing(cow));
        helper.assertTrue(!state(helper, cow).chilled(), "a cow was chilled by a shearing: " + state(helper, cow));
        helper.succeed();
    }

    // A kid that grows up while seasons don't apply to it (here: switched off for pigs) loses its birth chill, unmarked.
    public static void aKidGrownUpWithoutSeasonsLosesItsChill(GameTestHelper helper) {
        Animal piglet = GameTestCompat.spawn(helper, EntityTypes.PIG, 2, 1, 3);
        piglet.setAge(-20_000);
        Services.DATA.set(piglet, AnimalTraits.of(Sex.FEMALE, 1.0).with(SeasonSlices.SEASONS, SeasonState.NONE.withChill(
                new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 0, -1L))));
        withConfig("{\"species\": {\"minecraft:pig\": {\"seasons\": false}}}", () -> grownUp(helper, piglet));
        SeasonState state = state(helper, piglet);
        helper.assertTrue(!state.chilled() && state.mark() == SeasonState.Mark.NONE, "a pig grown up without seasons: " + state);
        helper.succeed();
    }

    // A baby a player locked with a golden dandelion stays a baby, Summer-born or not.
    public static void aLockedSummerBornCalfStaysABaby(GameTestHelper helper) {
        //? if >=26.1 {
        Animal calf = GameTestCompat.spawn(helper, EntityTypes.COW, 2, 1, 3);
        calf.setAge(-20_000);
        Services.DATA.set(calf, AnimalTraits.of(Sex.FEMALE, 1.0).with(SeasonSlices.SEASONS, SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER))));
        GameTestCompat.interact(calf, FoodGameTests.holding(helper, Items.GOLDEN_DANDELION));
        helper.assertTrue(calf.isAgeLocked(), "the golden dandelion didn't lock the calf");
        int start = calf.getAge();
        Runnable release = holdSeasonsOn();
        helper.runAfterDelay(30, () -> {
            release.run();
            helper.assertTrue(calf.getAge() == start, "a locked summer-born calf aged from " + start + " to " + calf.getAge());
            helper.succeed();
        });
        //?} else
        //helper.succeed();
    }

    private static int woolNear(GameTestHelper helper, Animal animal) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(animal.blockPosition()).inflate(4.0)).stream()
                .filter(entity -> entity.getItem().is(ItemTags.WOOL))
                .mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static void chill(GameTestHelper helper, Animal animal, SeasonState.Cause cause) {
        Services.DATA.set(animal, traits(helper, animal).with(SeasonSlices.SEASONS, SeasonState.NONE.withChill(
                new SeasonState.Chill(cause, helper.getLevel().getGameTime(), 0, -1L))));
    }

    private static void assertSpeed(GameTestHelper helper, Animal animal, double factor) {
        double speed = animal.getAttribute(Attributes.MOVEMENT_SPEED).getValue();
        double base = animal.getAttribute(Attributes.MOVEMENT_SPEED).getBaseValue();
        helper.assertTrue(Math.abs(speed - factor * base) < 1.0e-6, animal.getType() + " moves at " + speed + " of " + base + ", not " + factor);
    }

    private static Animal calf(GameTestHelper helper, int x) {
        Animal calf = GameTestCompat.spawn(helper, EntityTypes.COW, x, 1, 3);
        calf.setAge(-20_000);
        Services.DATA.set(calf, AnimalTraits.of(Sex.FEMALE, 1.0));
        return calf;
    }

    // A calf born now, with the season and the warmth given.
    private static Animal bornIn(GameTestHelper helper, Optional<SubSeason> season, boolean warm) {
        Animal mother = female(helper, EntityTypes.COW);
        Animal father = male(helper, EntityTypes.COW);
        mother.setInLove(null);
        father.setInLove(null);
        mother.spawnChildFromBreeding(helper.getLevel(), father);
        Animal[] calf = new Animal[1];
        withSeason(season, warm, () -> calf[0] = forceBirth(helper, mother).get(0));
        return calf[0];
    }

    private static Animal birth(GameTestHelper helper) {
        Animal mother = female(helper, EntityTypes.COW);
        Animal father = male(helper, EntityTypes.COW);
        mother.setInLove(null);
        father.setInLove(null);
        mother.spawnChildFromBreeding(helper.getLevel(), father);
        return forceBirth(helper, mother).get(0);
    }

    // Tests that tick for a while each hold seasons on (an empty test season, which changes no other test's animals)
    // until they release it; the test season is put back only once the last of them lets go, as their holds overlap.
    private static int holders;
    @SuppressWarnings("OptionalAssignedToNull")
    private static Optional<SubSeason> beforeHolders;

    static Runnable holdSeasonsOn() {
        if (holders++ == 0) {
            beforeHolders = Seasons.testSeason();
            Seasons.setTestSeason(Optional.empty());
        }
        boolean[] released = new boolean[1];
        return () -> {
            if (!released[0]) {
                released[0] = true;
                if (--holders == 0) {
                    restore(beforeHolders);
                }
            }
        };
    }

    // The season and warmth for the body only; what was set before is put back after.
    static void withSeason(Optional<SubSeason> season, boolean warm, Runnable body) {
        Optional<SubSeason> seasonBefore = Seasons.testSeason();
        Boolean warmBefore = Warmth.testWarm();
        Seasons.setTestSeason(season);
        Warmth.setTestWarm(warm);
        try {
            body.run();
        } finally {
            restore(seasonBefore);
            Warmth.setTestWarm(warmBefore);
        }
    }

    @SuppressWarnings("OptionalAssignedToNull")
    static void restore(Optional<SubSeason> before) {
        if (before == null) {
            Seasons.clearTestSeason();
        } else {
            Seasons.setTestSeason(before);
        }
    }

    static SeasonState state(GameTestHelper helper, Animal animal) {
        return traits(helper, animal).get(SeasonSlices.SEASONS);
    }
}
