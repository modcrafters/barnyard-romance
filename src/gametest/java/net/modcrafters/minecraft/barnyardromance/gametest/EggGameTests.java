package net.modcrafters.minecraft.barnyardromance.gametest;

import java.util.stream.IntStream;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.inventory.ContainerInput;
import net.modcrafters.minecraft.hearthlib.util.Jdk;
import net.modcrafters.minecraft.hearthlib.data.ItemData;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.barnyardromance.core.config.Range;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEggs;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEgg;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.eggs.EggData;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.Hatching;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggOutlook;
import net.modcrafters.minecraft.barnyardromance.eggs.FertilizedEggItem;
import net.modcrafters.minecraft.barnyardromance.eggs.ThrownEggs;
import net.modcrafters.minecraft.barnyardromance.eggs.api.Laying;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsFeature;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.barnyardromance.herd.HerdComponents;
import net.modcrafters.minecraft.barnyardromance.herd.HerdItems;
import net.modcrafters.minecraft.barnyardromance.mixin.MobGoalsAccessor;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsBlocks;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsComponents;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsItems;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxBlockEntity;
import net.modcrafters.minecraft.barnyardromance.eggs.LayInNestGoal;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxMenu;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.vigour.Vigour;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyFeature;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.breeding.api.BreedingApi;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.SimpleContainer;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityTypes;
//? if >=1.21.2
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.chicken.Chicken;
import net.minecraft.world.entity.decoration.LeashFenceKnotEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownEgg;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.HopperBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
//? if >=1.21.5 {
import net.minecraft.world.entity.animal.chicken.ChickenVariants;
//?}

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

import static net.modcrafters.minecraft.barnyardromance.gametest.BreedingGameTests.traits;
import static net.modcrafters.minecraft.barnyardromance.gametest.CareGameTests.clock;
import static net.modcrafters.minecraft.barnyardromance.gametest.FoodGameTests.holding;
import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// In-game checks for egg layers. Days are driven by setting the overworld clock and ticking the hen by hand,
// then setting the clock back, all within one tick.
public final class EggGameTests {
    static final BlockPos BOX = new BlockPos(2, 2, 2);
    // A box brings its countdowns up to date once a second; this is long enough for a nearly done egg to hatch.
    static final int COUNT_AND_HATCH = 30;
    // Ticks for a freshly spawned chicken to land: a mob in the air can't plan a path.
    static final int LANDED = 10;
    static final TagKey<Item> COMMON_EGGS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "eggs"));

    public static final List<BreedingGameTests.Case> CASES = List.of(
            new BreedingGameTests.Case("hen_lays_her_daily_eggs_on_the_ground", 20, EggGameTests::henLaysHerDailyEggsOnTheGround),
            new BreedingGameTests.Case("large_happy_hen_plans_three", 20, EggGameTests::largeHappyHenPlansThree),
            new BreedingGameTests.Case("hungry_hen_plans_none", 20, EggGameTests::hungryHenPlansNone),
            new BreedingGameTests.Case("rooster_and_chick_lay_nothing", 20, EggGameTests::roosterAndChickLayNothing),
            new BreedingGameTests.Case("vanilla_egg_timer_is_off", 20, EggGameTests::vanillaEggTimerIsOff),
            new BreedingGameTests.Case("other_layers_walk_to_a_box", 20, EggGameTests::otherLayersWalkToABox),
            new BreedingGameTests.Case("seeds_never_breed_chickens", 20, EggGameTests::seedsNeverBreedChickens),
            new BreedingGameTests.Case("old_chicken_pregnancy_is_cleared", 20, EggGameTests::oldChickenPregnancyIsCleared),
            new BreedingGameTests.Case("excluded_chickens_lay_like_vanilla", 20, EggGameTests::excludedChickensLayLikeVanilla),
            new BreedingGameTests.Case("fertilized_eggs_do_not_stack", 20, EggGameTests::fertilizedEggsDoNotStack),
            new BreedingGameTests.Case("fertilized_egg_is_an_egg", 20, EggGameTests::fertilizedEggIsAnEgg),
            new BreedingGameTests.Case("thrown_plain_egg_never_hatches", 20, EggGameTests::thrownPlainEggNeverHatches),
            new BreedingGameTests.Case("thrown_fertilized_egg_hatches_tainted", 20, EggGameTests::thrownFertilizedEggHatchesTainted),
            new BreedingGameTests.Case("thrown_fertilized_egg_uses_the_chance", 20, EggGameTests::thrownFertilizedEggUsesTheChance),
            new BreedingGameTests.Case("excluded_chickens_thrown_eggs_hatch", 20, EggGameTests::excludedChickensThrownEggsHatch),
            new BreedingGameTests.Case("box_takes_sixteen_eggs", 20, EggGameTests::boxTakesSixteenEggs),
            new BreedingGameTests.Case("plain_eggs_stack_in_one_slot", 20, EggGameTests::plainEggsStackInOneSlot),
            new BreedingGameTests.Case("plain_eggs_cannot_be_put_in", 20, EggGameTests::plainEggsCannotBePutIn),
            new BreedingGameTests.Case("hopper_pulls_only_plain_eggs", 20, EggGameTests::hopperPullsOnlyPlainEggs),
            new BreedingGameTests.Case("a_shift_clicked_egg_goes_wild", 80, EggGameTests::aShiftClickedEggGoesWild),
            new BreedingGameTests.Case("an_egg_taken_by_hand_goes_wild", 20, EggGameTests::anEggTakenByHandGoesWild),
            new BreedingGameTests.Case("an_egg_swapped_out_goes_wild", 20, EggGameTests::anEggSwappedOutGoesWild),
            new BreedingGameTests.Case("wild_eggs_of_a_kind_stack", 20, EggGameTests::wildEggsOfAKindStack),
            new BreedingGameTests.Case("a_wild_egg_put_back_starts_afresh", 20, EggGameTests::aWildEggPutBackStartsAfresh),
            new BreedingGameTests.Case("wild_eggs_go_in_one_to_a_nest", 20, EggGameTests::wildEggsGoInOneToANest),
            new BreedingGameTests.Case("a_wild_egg_hatches_a_chick_with_no_parents", 40, EggGameTests::aWildEggHatchesAChickWithNoParents),
            new BreedingGameTests.Case("a_thrown_wild_egg_hatches_tainted", 20, EggGameTests::aThrownWildEggHatchesTainted),
            new BreedingGameTests.Case("only_a_box_egg_warns_about_taking_it_out", 20, EggGameTests::onlyABoxEggWarnsAboutTakingItOut),
            new BreedingGameTests.Case("a_fertilized_egg_says_its_species", 20, EggGameTests::aFertilizedEggSaysItsSpecies),
            new BreedingGameTests.Case("box_drops_eggs_when_broken", 20, EggGameTests::boxDropsEggsWhenBroken),
            new BreedingGameTests.Case("box_recipe", 20, EggGameTests::boxRecipe),
            new BreedingGameTests.Case("egg_hatches_in_the_box", 40, EggGameTests::eggHatchesInTheBox),
            new BreedingGameTests.Case("hatched_chick_inherits", 20, EggGameTests::hatchedChickInherits),
            new BreedingGameTests.Case("hatched_chick_joins_mothers_book", 20, EggGameTests::hatchedChickJoinsMothersBook),
            new BreedingGameTests.Case("an_egg_laid_in_an_old_range_hatches_in_the_new", 20, EggGameTests::anEggLaidInAnOldRangeHatchesInTheNew),
            new BreedingGameTests.Case("an_egg_without_a_range_takes_one_in_the_box", 20, EggGameTests::anEggWithoutARangeTakesOneInTheBox),
            new BreedingGameTests.Case("an_excluded_egg_without_a_range_is_left_alone", 20, EggGameTests::anExcludedEggWithoutARangeIsLeftAlone),
            new BreedingGameTests.Case("blocked_front_hatches_on_top", 20, EggGameTests::blockedFrontHatchesOnTop),
            new BreedingGameTests.Case("hatching_catches_up_after_unload", 20, EggGameTests::hatchingCatchesUpAfterUnload),
            new BreedingGameTests.Case("time_skip_counts_eggs_down", 20, EggGameTests::timeSkipCountsEggsDown),
            new BreedingGameTests.Case("late_hatch_is_born_when_due", 20, EggGameTests::lateHatchIsBornWhenDue),
            new BreedingGameTests.Case("failed_hatch_keeps_the_egg", 20, EggGameTests::failedHatchKeepsTheEgg),
            new BreedingGameTests.Case("a_box_is_only_saved_when_its_eggs_change", 20, EggGameTests::aBoxIsOnlySavedWhenItsEggsChange),
            new BreedingGameTests.Case("skipped_eggs_are_not_laid", 20, EggGameTests::skippedEggsAreNotLaid),
            new BreedingGameTests.Case("old_laying_counts_every_egg_as_laid", 20, EggGameTests::oldLayingCountsEveryEggAsLaid),
            new BreedingGameTests.Case("hen_lays_into_a_nearby_box", 400, EggGameTests::henLaysIntoANearbyBox),
            new BreedingGameTests.Case("hen_uses_a_box_with_a_fence_on_top", 400, EggGameTests::henUsesABoxWithAFenceOnTop),
            new BreedingGameTests.Case("box_egg_is_fertilized_with_a_fed_rooster", 400, EggGameTests::boxEggIsFertilizedWithAFedRooster),
            new BreedingGameTests.Case("heavy_hen_egg_hatches_sooner", 20, EggGameTests::heavyHenEggHatchesSooner),
            new BreedingGameTests.Case("closest_rooster_is_the_father", 20, EggGameTests::closestRoosterIsTheFather),
            new BreedingGameTests.Case("each_fertilized_egg_costs_the_rooster_15", 400, EggGameTests::eachFertilizedEggCostsTheRooster15),
            new BreedingGameTests.Case("a_hen_unloaded_on_her_way_keeps_her_eggs", 400, EggGameTests::aHenUnloadedOnHerWayKeepsHerEggs),
            new BreedingGameTests.Case("a_hen_back_with_no_box_lays_on_the_ground", 40, EggGameTests::aHenBackWithNoBoxLaysOnTheGround),
            new BreedingGameTests.Case("a_spent_rooster_lays_plain", 40, EggGameTests::aSpentRoosterLaysPlain),
            new BreedingGameTests.Case("a_rooster_runs_out_mid_sitting", 400, EggGameTests::aRoosterRunsOutMidSitting),
            new BreedingGameTests.Case("a_rooster_in_another_pen_does_not_fertilize", 100, EggGameTests::aRoosterInAnotherPenDoesNotFertilize),
            new BreedingGameTests.Case("ground_eggs_cost_the_rooster_nothing", 40, EggGameTests::groundEggsCostTheRoosterNothing),
            new BreedingGameTests.Case("a_hungry_rooster_pays_health_per_egg", 400, EggGameTests::aHungryRoosterPaysHealthPerEgg),
            new BreedingGameTests.Case("ground_eggs_are_plain_with_a_rooster", 20, EggGameTests::groundEggsArePlainWithARooster),
            new BreedingGameTests.Case("far_box_is_ignored", 20, EggGameTests::farBoxIsIgnored),
            new BreedingGameTests.Case("second_hen_does_not_share_a_box", 40, EggGameTests::secondHenDoesNotShareABox),
            new BreedingGameTests.Case("unreachable_box_gives_up", 200, EggGameTests::unreachableBoxGivesUp),
            new BreedingGameTests.Case("sitting_hen_reserves_her_slot", 20, EggGameTests::sittingHenReservesHerSlot),
            new BreedingGameTests.Case("hen_in_box_stays_in_herd_book", 20, EggGameTests::henInBoxStaysInHerdBook),
            new BreedingGameTests.Case("breaking_box_releases_hen_and_eggs", 20, EggGameTests::breakingBoxReleasesHenAndEggs),
            new BreedingGameTests.Case("a_hen_who_cannot_come_out_stays_in_the_dropped_box", 20, EggGameTests::aHenWhoCannotComeOutStaysInTheDroppedBox),
            new BreedingGameTests.Case("box_survives_save_with_hen", 20, EggGameTests::boxSurvivesSaveWithHen),
            new BreedingGameTests.Case("hen_sits_longer_for_more_eggs", 20, EggGameTests::henSitsLongerForMoreEggs),
            new BreedingGameTests.Case("box_takes_every_egg_of_a_sitting", 20, EggGameTests::boxTakesEveryEggOfASitting),
            new BreedingGameTests.Case("eggs_that_do_not_fit_come_out_with_her", 20, EggGameTests::eggsThatDoNotFitComeOutWithHer),
            new BreedingGameTests.Case("due_eggs_are_laid_together", 20, EggGameTests::dueEggsAreLaidTogether),
            new BreedingGameTests.Case("egg_due_while_sitting_is_laid_after", 20, EggGameTests::eggDueWhileSittingIsLaidAfter),
            new BreedingGameTests.Case("walking_hen_keeps_her_next_egg", 40, EggGameTests::walkingHenKeepsHerNextEgg),
            new BreedingGameTests.Case("leashed_hen_lays_on_the_ground", 100, EggGameTests::leashedHenLaysOnTheGround),
            new BreedingGameTests.Case("hen_comes_out_despite_a_copy", 20, EggGameTests::henComesOutDespiteACopy),
            new BreedingGameTests.Case("herd_book_shows_fertilized_eggs", 20, EggGameTests::herdBookShowsFertilizedEggs),
            new BreedingGameTests.Case("herd_book_says_why_eggs_are_plain", 20, EggGameTests::herdBookSaysWhyEggsArePlain),
            new BreedingGameTests.Case("herd_book_shows_no_eggs_for_an_unfed_hen", 20, EggGameTests::herdBookShowsNoEggsForAnUnfedHen),
            new BreedingGameTests.Case("herd_book_shows_no_eggs_for_roosters", 20, EggGameTests::herdBookShowsNoEggsForRoosters)
            //? if >=1.21.5 {
            , new BreedingGameTests.Case("warm_hen_lays_brown_eggs", 20, EggGameTests::warmHenLaysBrownEggs)
            //?}
    );

    private EggGameTests() {
    }

    public static void henLaysHerDailyEggsOnTheGround(GameTestHelper helper) {
        Animal hen = hen(helper, mediumHen(), 0.0);

        Laying planned = tickAt(helper, hen, afterMidnight(10L));
        helper.assertTrue(planned.day() == 10L && planned.times().size() == 1, "an M hen planned " + planned);
        Laying after = tickAt(helper, hen, at(10L, Jdk.first(planned.times())));

        helper.assertTrue(after.next() == 1 && after.laid() == 1, "the egg wasn't counted: " + after);
        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 1, "an M hen laid " + eggsNear(helper, hen, Items.EGG) + " eggs");
        helper.succeed();
    }

    // An egg due while she wasn't loaded is skipped: behind her, but not laid, so the stat sheet doesn't count it.
    public static void skippedEggsAreNotLaid(GameTestHelper helper) {
        Animal hen = hen(helper, mediumHen(), 0.0);
        long day = 10L;
        Services.DATA.set(hen, EggsFeature.LAYING, new Laying(day, List.of(7_000, 9_000), 0, 0));

        Laying after = tickAt(helper, hen, at(day, 9_000));

        helper.assertTrue(after.next() == 2 && after.laid() == 1, "one skipped and one laid, but " + after);
        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 1, "she laid " + eggsNear(helper, hen, Items.EGG) + " eggs");
        helper.succeed();
    }

    // Saves from before laid was kept counted every egg behind the hen as laid.
    public static void oldLayingCountsEveryEggAsLaid(GameTestHelper helper) {
        JsonObject saved = JsonParser.parseString("{\"day\": 3, \"times\": [7000, 9000], \"next\": 2}").getAsJsonObject();

        Laying laying = Laying.CODEC.parse(JsonOps.INSTANCE, saved).getOrThrow();

        helper.assertTrue(laying.laid() == 2, "an old save's laid eggs: " + laying);
        helper.succeed();
    }

    public static void largeHappyHenPlansThree(GameTestHelper helper) {
        Animal hen = hen(helper, largeHen(), 0.5);

        Laying planned = tickAt(helper, hen, afterMidnight(10L));

        helper.assertTrue(planned.times().size() == 3, "an XL happy hen planned " + planned);
        helper.succeed();
    }

    public static void hungryHenPlansNone(GameTestHelper helper) {
        Animal hen = hen(helper, largeHen(), 0.5);
        Services.DATA.set(hen, traits(helper, hen).with(CARE, traits(helper, hen).get(CARE).withHunger(new Hunger(10L, -1L, 9L))));

        Laying planned = tickAt(helper, hen, afterMidnight(10L));

        helper.assertTrue(planned.times().isEmpty(), "a hen that went hungry yesterday planned " + planned);
        helper.succeed();
    }

    public static void roosterAndChickLayNothing(GameTestHelper helper) {
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, 3);
        Animal chick = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 5);
        chick.setBaby(true);

        Laying roosterPlan = tickAt(helper, rooster, afterMidnight(10L));
        Laying chickPlan = tickAt(helper, chick, afterMidnight(10L));

        helper.assertTrue(roosterPlan.times().isEmpty(), "a rooster planned " + roosterPlan);
        helper.assertTrue(chickPlan.times().isEmpty(), "a chick planned " + chickPlan);
        helper.succeed();
    }

    // The nesting box isn't only for chickens: any species with eggs switched on walks to one. Only the pig's own
    // config changes, and it's put back before the tick ends, so tests running beside this one never see it.
    public static void otherLayersWalkToABox(GameTestHelper helper) {
        Animal pig = GameTestCompat.spawn(helper, EntityTypes.PIG, 1, 1, 4);
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:pig\": {\"eggs\": {\"enabled\": true}}}}"));
            helper.assertTrue(LayInNestGoal.walks(pig), "a pig that lays should walk to a box");
        } finally {
            BarnyardConfig.set(config);
        }
        helper.assertTrue(!LayInNestGoal.walks(pig), "a pig that doesn't lay has no reason to walk to a box");
        helper.assertTrue(((MobGoalsAccessor) pig).barnyardromance$goalSelector().getAvailableGoals().stream()
                .anyMatch(goal -> goal.getGoal() instanceof LayInNestGoal), "the pig has no nesting goal");
        helper.succeed();
    }

    public static void vanillaEggTimerIsOff(GameTestHelper helper) {
        Chicken hen = (Chicken) hen(helper, mediumHen(), 0.0);
        hen.eggTime = 1;

        hen.aiStep();

        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 0, "vanilla's egg timer laid an egg");
        helper.succeed();
    }

    public static void seedsNeverBreedChickens(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 1.0, 3);
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 1.0, 5);

        FamiliarityActions.interact(hen, holding(helper, Items.WHEAT_SEEDS), InteractionHand.MAIN_HAND);
        FamiliarityActions.interact(rooster, holding(helper, Items.WHEAT_SEEDS), InteractionHand.MAIN_HAND);
        hen.setInLove(null);

        helper.assertTrue(!hen.isInLove() && !rooster.isInLove(), "seeds put chickens in love");
        helper.assertTrue(traits(helper, hen).get(CARE).lastFedTick() >= 0L, "seeds didn't feed the hen");
        helper.succeed();
    }

    public static void oldChickenPregnancyIsCleared(GameTestHelper helper) {
        Animal hen = hen(helper, mediumHen(), 0.5);
        Services.DATA.set(hen, PregnancyFeature.PREGNANCY, Pregnancy.builder(0L, 1L, "minecraft:chicken", 1.2).motherFamiliarity(0.5).build());

        EggLaying.serverTick(hen, helper.getLevel());

        helper.assertTrue(Services.DATA.get(hen, PregnancyFeature.PREGNANCY).isEmpty(), "a hen kept her pregnancy");
        helper.succeed();
    }

    // Vanilla only starts love for a real server player, which a mock player isn't, so love is set directly:
    // the mod's love gate is what's being checked.
    public static void excludedChickensLayLikeVanilla(GameTestHelper helper) {
        Chicken hen = (Chicken) hen(helper, mediumHen(), 0.0);
        Chicken other = (Chicken) chicken(helper, Sex.MALE, 1.2, 1.0, 5);
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"exclude\": [\"minecraft:chicken\"]}"));
            hen.eggTime = 1;
            hen.aiStep();
            hen.setInLove(null);
            other.setInLove(null);
        } finally {
            BarnyardConfig.set(config);
        }

        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 1, "an excluded chicken didn't lay by vanilla's timer");
        helper.assertTrue(hen.isInLove() && other.isInLove(), "excluded chickens couldn't fall in love");
        helper.succeed();
    }

    //? if >=1.21.5 {
    public static void warmHenLaysBrownEggs(GameTestHelper helper) {
        Chicken hen = (Chicken) hen(helper, mediumHen(), 0.0);
        hen.setVariant(helper.getLevel().registryAccess().lookupOrThrow(Registries.CHICKEN_VARIANT).getOrThrow(ChickenVariants.WARM));

        Laying planned = tickAt(helper, hen, afterMidnight(10L));
        tickAt(helper, hen, at(10L, Jdk.first(planned.times())));

        helper.assertTrue(eggsNear(helper, hen, Items.BROWN_EGG) == 1, "a warm hen didn't lay a brown egg");
        helper.succeed();
    }
    //?}

    public static void fertilizedEggsDoNotStack(GameTestHelper helper) {
        ItemStack first = FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L));
        ItemStack second = FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L));
        SimpleContainer container = new SimpleContainer(2);

        container.addItem(first);
        container.addItem(second);

        helper.assertTrue(first.getMaxStackSize() == 1, "a fertilized egg stacks to " + first.getMaxStackSize());
        helper.assertTrue(container.getItem(0).getCount() == 1 && container.getItem(1).getCount() == 1, "two fertilized eggs shared a slot");
        helper.succeed();
    }

    public static void fertilizedEggIsAnEgg(GameTestHelper helper) {
        ItemStack egg = FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L));
        CraftingInput input = CraftingInput.of(3, 3, List.of(
                new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET), new ItemStack(Items.MILK_BUCKET),
                new ItemStack(Items.SUGAR), egg, new ItemStack(Items.SUGAR),
                new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT), new ItemStack(Items.WHEAT)
        ));

        Optional<RecipeHolder<CraftingRecipe>> recipe = GameTestCompat.craftingRecipe(helper, input);

        helper.assertTrue(egg.is(COMMON_EGGS), "a fertilized egg isn't in c:eggs");
        helper.assertTrue(recipe.isPresent(), "cake doesn't take a fertilized egg");
        helper.succeed();
    }

    public static void thrownPlainEggNeverHatches(GameTestHelper helper) {
        for (int i = 0; i < 64; i++) {
            throwAndLand(helper, new ItemStack(Items.EGG));
        }

        helper.assertTrue(chickensIn(helper) == 0, "a thrown plain egg hatched " + chickensIn(helper) + " chickens");
        helper.succeed();
    }

    public static void thrownFertilizedEggHatchesTainted(GameTestHelper helper) {
        EggData data = eggData(largeHen(), 0.7, 1_000L);

        Animal chick = ThrownEggs.hatchTainted(helper.getLevel(), helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)), data, helper.getLevel().getRandom())
                .orElseThrow(() -> GameTestCompat.failure(helper, "no chick hatched"));

        AnimalTraits traits = traits(helper, chick);
        SizeClass size = SizeClasses.of(traits.sex(), traits.scale(), BarnyardConfig.current().sizeFor("minecraft:chicken"));
        helper.assertTrue(chick.isBaby(), "a tainted chick was born grown");
        helper.assertTrue(size == SizeClass.S || size == SizeClass.M, "a tainted chick is " + size);
        helper.assertTrue(traits.weight() == 0.25, "a tainted chick weighs " + traits.weight());
        helper.assertTrue(traits.lineage().equals(Lineage.UNKNOWN), "a tainted chick knows its parents: " + traits.lineage());
        helper.assertTrue(traits.bornTick() >= 0L, "a tainted chick has no birth time");
        assertStampedInTheChickenRange(helper, traits);
        helper.succeed();
    }

    public static void thrownFertilizedEggUsesTheChance(GameTestHelper helper) {
        BarnyardConfig config = BarnyardConfig.current();
        int always;
        int never;
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"thrownHatchChance\": 1.0}}}}"));
            throwAndLand(helper, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
            always = chickensIn(helper);
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"thrownHatchChance\": 0.0}}}}"));
            throwAndLand(helper, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
            never = chickensIn(helper) - always;
        } finally {
            BarnyardConfig.set(config);
        }

        helper.assertTrue(always == 1, "a sure fertilized egg hatched " + always + " chicks");
        helper.assertTrue(never == 0, "a fertilized egg that can't hatch made " + never + " chicks");
        helper.succeed();
    }

    public static void excludedChickensThrownEggsHatch(GameTestHelper helper) {
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"exclude\": [\"minecraft:chicken\"]}"));
            for (int i = 0; i < 64; i++) {
                throwAndLand(helper, new ItemStack(Items.EGG));
            }
        } finally {
            BarnyardConfig.set(config);
        }

        helper.assertTrue(chickensIn(helper) > 0, "64 eggs thrown with chickens excluded hatched nothing");
        helper.succeed();
    }

    public static void boxTakesSixteenEggs(GameTestHelper helper) {
        NestingBoxBlockEntity fertile = box(helper, BOX);
        NestingBoxBlockEntity plain = box(helper, BOX.east(2));

        for (int i = 0; i < NestingBoxBlockEntity.SLOTS; i++) {
            helper.assertTrue(fertile.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L))), "fertilized egg " + (i + 1) + " didn't fit");
        }
        boolean seventeenth = fertile.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        for (int i = 0; i < NestingBoxBlockEntity.SLOTS * 16; i++) {
            helper.assertTrue(plain.placeEgg(new ItemStack(Items.EGG)), "plain egg " + (i + 1) + " didn't fit");
        }
        boolean extra = plain.placeEgg(new ItemStack(Items.EGG));

        helper.assertTrue(NestingBoxBlockEntity.SLOTS == 16, "the box has " + NestingBoxBlockEntity.SLOTS + " nests");
        helper.assertTrue(!seventeenth, "a seventeenth fertilized egg fit");
        helper.assertTrue(!extra, "a 257th plain egg fit");
        helper.succeed();
    }

    public static void plainEggsStackInOneSlot(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);

        for (int i = 0; i < 3; i++) {
            box.placeEgg(new ItemStack(Items.EGG));
        }

        helper.assertTrue(box.getItem(0).getCount() == 3 && box.getItem(1).isEmpty(), "three plain eggs: " + box.getItem(0) + ", " + box.getItem(1));
        helper.succeed();
    }

    public static void plainEggsCannotBePutIn(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.placeEgg(new ItemStack(Items.EGG));
        Player player = holding(helper, Items.EGG);
        NestingBoxMenu menu = new NestingBoxMenu(1, player.getInventory(), box);
        ItemStack fertile = FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L));

        boolean plainAllowed = menu.getSlot(0).mayPlace(new ItemStack(Items.EGG));
        boolean fertileAllowed = menu.getSlot(1).mayPlace(fertile);
        boolean ontoAnEgg = menu.getSlot(0).mayPlace(fertile);
        //? if >=1.21.5 {
        int held = menu.slots.size() - 9 + player.getInventory().getSelectedSlot();
        //?} else
        //int held = menu.slots.size() - 9 + player.getInventory().selected;
        menu.quickMoveStack(player, held);

        helper.assertTrue(!plainAllowed, "a plain egg can be put in a nest by hand");
        helper.assertTrue(fertileAllowed, "a fertilized egg can't be put in an empty nest");
        helper.assertTrue(!ontoAnEgg, "a fertilized egg can be put on top of another egg");
        helper.assertTrue(box.getItem(0).getCount() == 1 && box.getItem(1).isEmpty(), "shift-clicking moved a plain egg into the box");
        helper.succeed();
    }

    public static void hopperPullsOnlyPlainEggs(GameTestHelper helper) {
        helper.setBlock(BOX.below(), Blocks.HOPPER.defaultBlockState());
        NestingBoxBlockEntity box = box(helper, BOX);
        box.placeEgg(new ItemStack(Items.EGG, 2));
        box.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        HopperBlockEntity hopper = (HopperBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BOX.below()));

        for (int i = 0; i < 4; i++) {
            HopperBlockEntity.suckInItems(helper.getLevel(), hopper);
        }

        helper.assertTrue(box.getItem(0).isEmpty(), "the hopper left plain eggs: " + box.getItem(0));
        helper.assertTrue(box.getItem(1).is(EggsItems.FERTILIZED_EGG), "the hopper took the fertilized egg");
        helper.succeed();
    }

    // The box counts its eggs down; a shift-clicked egg goes wild: no parents and no countdown.
    public static void aShiftClickedEggGoesWild(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        Player player = holding(helper, Items.STICK);
        NestingBoxMenu menu = new NestingBoxMenu(1, player.getInventory(), box);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));

        helper.runAfterDelay(25, () -> {
            long inBox = FertilizedEggItem.data(box.getItem(0)).orElseThrow().remainingTicks();
            helper.assertTrue(inBox < 1_000L, "an egg in the box didn't count down: " + inBox + " left");
            menu.quickMoveStack(player, 0);
            assertWild(helper, carriedEgg(helper, player), "a shift-clicked egg");
            helper.assertTrue(box.getItem(0).isEmpty(), "the shift-clicked egg is still in the box");
            helper.runAfterDelay(25, () -> {
                helper.assertTrue(WildEggs.remainingTicks(carriedEgg(helper, player)).isEmpty(), "a wild egg counts down outside the box");
                helper.succeed();
            });
        });
    }

    public static void anEggTakenByHandGoesWild(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        Player player = holding(helper, ItemStack.EMPTY.getItem());
        NestingBoxMenu menu = new NestingBoxMenu(1, player.getInventory(), box);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));

        menu.clicked(0, 0, ContainerInput.PICKUP, player);

        assertWild(helper, menu.getCarried(), "an egg picked up from its nest");
        helper.assertTrue(box.getItem(0).isEmpty(), "the picked-up egg is still in the box");
        helper.succeed();
    }

    // A hotbar key swaps the egg out without taking it from the box's slot the usual way.
    public static void anEggSwappedOutGoesWild(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        Player player = holding(helper, ItemStack.EMPTY.getItem());
        player.getInventory().setItem(8, ItemStack.EMPTY);
        NestingBoxMenu menu = new NestingBoxMenu(1, player.getInventory(), box);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));

        menu.clicked(0, 8, ContainerInput.SWAP, player);

        assertWild(helper, player.getInventory().getItem(8), "an egg swapped out with a hotbar key");
        helper.succeed();
    }

    public static void wildEggsOfAKindStack(GameTestHelper helper) {
        ItemStack first = WildEggs.taint(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        ItemStack second = WildEggs.taint(FertilizedEggItem.create(eggData(mediumHen(), 0.7, 20_000L)));
        EggData duck = new EggData("naturalist:duck", UUID.randomUUID(), UUID.randomUUID(), largeHen(), Growth.wild(), 0.5, 0.5,
                1.2, Growth.wild(), 0.5, "", 1_000L, 1_000L);
        ItemStack third = WildEggs.taint(FertilizedEggItem.create(duck));

        //? if >=1.20.5 {
        helper.assertTrue(ItemStack.isSameItemSameComponents(first, second), "two wild hen's eggs differ: " + first.getComponents() + " / " + second.getComponents());
        //?} else
        //helper.assertTrue(ItemStack.isSameItemSameComponents(first, second), "two wild hen's eggs differ: " + first.getTag() + " / " + second.getTag());
        helper.assertTrue(first.getMaxStackSize() == 16, "a wild egg stacks to " + first.getMaxStackSize());
        helper.assertTrue(!ItemStack.isSameItemSameComponents(first, third), "a wild duck egg stacks with a hen's");
        helper.assertTrue(first.is(COMMON_EGGS), "a wild egg isn't in c:eggs");
        helper.succeed();
    }

    // Put back in a nest by hand, a wild egg gets a fresh countdown from its species' hatch range.
    public static void aWildEggPutBackStartsAfresh(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        Player player = holding(helper, ItemStack.EMPTY.getItem());
        NestingBoxMenu menu = new NestingBoxMenu(1, player.getInventory(), box);
        ItemStack wild = WildEggs.taint(FertilizedEggItem.create(eggData(largeHen(), 1.2, 5L)));

        menu.getSlot(0).setByPlayer(wild);
        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);

        WildEgg egg = ItemData.get(box.getItem(0), EggsComponents.WILD_EGG);
        Range range = BarnyardConfig.current().eggsFor("minecraft:chicken").hatchTicks();
        helper.assertTrue(egg != null && egg.started(), "the wild egg has no countdown in the box: " + egg);
        helper.assertTrue(egg.totalTicks() >= range.min() && egg.totalTicks() <= range.max(), "a wild egg's countdown is " + egg.totalTicks());
        helper.succeed();
    }

    // Shift-clicked in, a stack of wild eggs takes one nest per egg.
    public static void wildEggsGoInOneToANest(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        ItemStack wild = WildEggs.taint(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        wild.setCount(3);
        Player player = holding(helper, ItemStack.EMPTY.getItem());
        player.getInventory().setItem(0, wild);
        NestingBoxMenu menu = new NestingBoxMenu(1, player.getInventory(), box);
        int hotbar = menu.slots.size() - 9;

        menu.clicked(hotbar, 0, ContainerInput.QUICK_MOVE, player);

        long nests = IntStream.range(0, NestingBoxBlockEntity.SLOTS).filter(slot -> box.getItem(slot).getCount() == 1 && WildEggs.wild(box.getItem(slot))).count();
        helper.assertTrue(nests == 3, "three wild eggs filled " + nests + " nests");
        helper.succeed();
    }

    public static void aWildEggHatchesAChickWithNoParents(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        ItemStack wild = WildEggs.taint(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        ItemData.set(wild, EggsComponents.WILD_EGG, ItemData.get(wild, EggsComponents.WILD_EGG).withTicks(5L));
        box.setItem(0, wild);

        onceHatched(helper, chick -> {
            helper.assertTrue(box.getItem(0).isEmpty(), "the wild egg is still in the box: " + box.getItem(0));
            AnimalTraits traits = traits(helper, chick);
            helper.assertTrue(traits.lineage().equals(Lineage.UNKNOWN), "a wild egg's chick knows its parents: " + traits.lineage());
            helper.assertTrue(traits.bornTick() >= 0L, "a wild egg's chick has no birth time");
            assertStampedInTheChickenRange(helper, traits);
            helper.succeed();
        });
    }

    public static void aThrownWildEggHatchesTainted(GameTestHelper helper) {
        WildEgg egg = WildEgg.of("minecraft:chicken", "");

        Animal chick = ThrownEggs.hatchTainted(helper.getLevel(), helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)), egg, helper.getLevel().getRandom())
                .orElseThrow(() -> GameTestCompat.failure(helper, "no chick hatched"));

        AnimalTraits traits = traits(helper, chick);
        SizeClass size = SizeClasses.of(traits.sex(), traits.scale(), BarnyardConfig.current().sizeFor("minecraft:chicken"));
        helper.assertTrue(chick.isBaby() && size == SizeClass.S, "a thrown wild egg's chick is " + size);
        helper.assertTrue(traits.weight() == 0.25 && traits.lineage().equals(Lineage.UNKNOWN), "a thrown wild egg's chick is " + traits);
        assertStampedInTheChickenRange(helper, traits);
        helper.succeed();
    }

    // A chick from a thrown or wild egg is saved with the range it was sized in, so it keeps its band when the range changes.
    private static void assertStampedInTheChickenRange(GameTestHelper helper, AnimalTraits traits) {
        SizeSettings current = BarnyardConfig.current().sizeFor("minecraft:chicken");
        helper.assertTrue(traits.sizeRange().equals(Optional.of(current)), "the chick was saved in " + traits.sizeRange() + ", not " + current);
    }

    public static void onlyABoxEggWarnsAboutTakingItOut(GameTestHelper helper) {
        Text warning = Text.of("item.barnyard_romance.fertilized_egg.taking_out");
        Text unknown = Text.of("item.barnyard_romance.fertilized_egg.parents_unknown");
        ItemStack inBox = FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L));
        ItemStack wild = WildEggs.taint(inBox.copy());

        helper.assertTrue(FertilizedEggItem.lines(inBox).contains(warning), "a box egg doesn't warn: " + FertilizedEggItem.lines(inBox));
        helper.assertTrue(!FertilizedEggItem.lines(wild).contains(warning), "a wild egg still warns");
        helper.assertTrue(FertilizedEggItem.lines(wild).contains(unknown), "a wild egg's tooltip is " + FertilizedEggItem.lines(wild));
        helper.succeed();
    }

    // Box and wild eggs both open with whose egg it is, since every bird's egg looks alike in the box.
    public static void aFertilizedEggSaysItsSpecies(GameTestHelper helper) {
        Text chicken = Text.of("item.barnyard_romance.fertilized_egg.species", Text.of("entity.minecraft.chicken"));
        ItemStack inBox = FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L));
        ItemStack wild = WildEggs.taint(inBox.copy());

        helper.assertTrue(Jdk.first(FertilizedEggItem.lines(inBox)).equals(chicken), "a box egg's tooltip is " + FertilizedEggItem.lines(inBox));
        helper.assertTrue(FertilizedEggItem.lines(wild).equals(List.of(chicken, Text.of("item.barnyard_romance.fertilized_egg.parents_unknown"))),
                "a wild egg's tooltip is " + FertilizedEggItem.lines(wild));
        helper.succeed();
    }

    static void assertWild(GameTestHelper helper, ItemStack egg, String what) {
        helper.assertTrue(egg.is(EggsItems.FERTILIZED_EGG), what + " is " + egg);
        helper.assertTrue(FertilizedEggItem.data(egg).isEmpty(), what + " still knows its parents");
        WildEgg wild = ItemData.get(egg, EggsComponents.WILD_EGG);
        helper.assertTrue(wild != null && !wild.started() && wild.species().equals("minecraft:chicken"), what + " isn't wild: " + wild);
    }

    static ItemStack carriedEgg(GameTestHelper helper, Player player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            if (player.getInventory().getItem(slot).is(EggsItems.FERTILIZED_EGG)) {
                return player.getInventory().getItem(slot);
            }
        }
        throw GameTestCompat.failure(helper, "the egg didn't reach the player's inventory");
    }

    public static void boxDropsEggsWhenBroken(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.placeEgg(new ItemStack(Items.EGG, 3));
        box.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));

        helper.destroyBlock(BOX);

        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2.0));
        int plain = dropped.stream().filter(item -> item.getItem().is(Items.EGG)).mapToInt(item -> item.getItem().getCount()).sum();
        List<ItemStack> fertile = dropped.stream().map(ItemEntity::getItem).filter(item -> item.is(EggsItems.FERTILIZED_EGG)).toList();
        helper.assertTrue(plain == 3, "breaking the box dropped " + plain + " plain eggs");
        helper.assertTrue(fertile.size() == 1, "breaking the box dropped fertilized eggs " + fertile);
        assertWild(helper, Jdk.first(fertile), "an egg dropped from a broken box");
        helper.succeed();
    }

    public static void boxRecipe(GameTestHelper helper) {
        ItemStack plank = new ItemStack(Items.OAK_PLANKS);
        CraftingInput input = CraftingInput.of(3, 3, List.of(
                plank.copy(), ItemStack.EMPTY, plank.copy(),
                plank.copy(), new ItemStack(Items.WHEAT), plank.copy(),
                plank.copy(), plank.copy(), plank.copy()
        ));

        Optional<RecipeHolder<CraftingRecipe>> recipe = GameTestCompat.craftingRecipe(helper, input);

        helper.assertTrue(recipe.isPresent(), "planks round wheat craft nothing");
        //? if >=1.21.2 {
        ItemStack result = recipe.get().value().assemble(input);
        //?} else
        //ItemStack result = recipe.get().value().assemble(input, helper.getLevel().registryAccess());
        helper.assertTrue(result.is(EggsBlocks.NESTING_BOX_ITEM), "planks round wheat craft " + result);
        helper.succeed();
    }

    public static void eggHatchesInTheBox(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 5L)));

        onceHatched(helper, chick -> {
            helper.assertTrue(box.getItem(0).isEmpty(), "the egg is still in the box: " + box.getItem(0));
            helper.succeed();
        });
    }

    public static void hatchedChickInherits(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        EggData data = new EggData("minecraft:chicken", UUID.randomUUID(), UUID.randomUUID(), largeHen(), Growth.wild(), 1.0, 0.5,
                1.3, Growth.wild(), 1.0, "", 1_000L, 0L);
        box.setItem(0, FertilizedEggItem.create(data));

        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);

        Animal chick = chickIn(helper, BOX.north());
        AnimalTraits traits = traits(helper, chick);
        SizeClass size = SizeClasses.of(traits.sex(), traits.scale(), BarnyardConfig.current().sizeFor("minecraft:chicken"));
        helper.assertTrue(traits.lineage().equals(new Lineage(data.mother(), data.father())), "the chick's parents are " + traits.lineage());
        helper.assertTrue(traits.bornTick() == helper.getLevel().getGameTime(), "the chick was born at " + traits.bornTick());
        helper.assertTrue(traits.get(CARE).familiarity() == Familiarity.inherited(0.5), "the chick starts at familiarity " + traits.get(CARE).familiarity());
        helper.assertTrue(size != SizeClass.S, "two XL parents hatched an S chick");
        helper.succeed();
    }

    public static void hatchedChickJoinsMothersBook(GameTestHelper helper) {
        Animal mother = hen(helper, largeHen(), 0.5);
        ItemStack book = new ItemStack(HerdItems.HERD_BOOK);
        HerdBooks.register(book, mother);
        UUID bookId = ItemData.get(book, HerdComponents.HERD_BOOK);
        UUID motherId = mother.getUUID();
        mother.remove(Entity.RemovalReason.UNLOADED_TO_CHUNK);
        NestingBoxBlockEntity box = box(helper, BOX);
        EggData data = new EggData("minecraft:chicken", motherId, null, largeHen(), Growth.wild(), 0.5, 0.5,
                1.2, Growth.wild(), 0.5, "", 1_000L, 0L);
        box.setItem(0, FertilizedEggItem.create(data));

        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);

        Animal chick = chickIn(helper, BOX.north());
        HerdBookData herd = HerdBookData.get(helper.getLevel().getServer());
        helper.assertTrue(herd.ledger().isMember(bookId, chick.getUUID()), "the chick didn't join its mother's book");
        helper.succeed();
    }

    // An egg laid before the size range was edited: both parents are moved to the same spot in the new range before
    // the chick inherits from them. With no improvement or spread, each parent sits three quarters up its sex's span,
    // so the chick does too; left in the old range the father would read as the top of the new one.
    public static void anEggLaidInAnOldRangeHatchesInTheNew(GameTestHelper helper) {
        SizeSettings old = new SizeSettings(0.8, 1.2, 0.1);
        EggData data = new EggData("minecraft:chicken", UUID.randomUUID(), UUID.randomUUID(), 0.85, Growth.wild(), 0.5, 0.5,
                1.25, Growth.wild(), 0.5, "", 1_000L, 0L, old);
        BarnyardConfig config = BarnyardConfig.current();
        AnimalTraits traits;
        SizeSettings current;
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"femaleScale\": 0.87, \"maleScale\": 1.13, \"scaleVariation\": 0.1,"
                    + " \"tuning\": {\"improveStep\": 0.0, \"inheritSpread\": 0.0}}"));
            current = BarnyardConfig.current().sizeFor("minecraft:chicken");
            Animal chick = Hatching.hatch(helper.getLevel(), data, helper.absoluteVec(new Vec3(4.5, 2.0, 4.5)), helper.getLevel().getGameTime())
                    .orElseThrow(() -> GameTestCompat.failure(helper, "the egg didn't hatch"));
            traits = traits(helper, chick);
        } finally {
            BarnyardConfig.set(config);
        }
        double base = SizeRanges.base(traits.sex(), current);
        helper.assertTrue(current.equals(new SizeSettings(0.87, 1.13, 0.1)), "the test config wasn't read: " + current);
        helper.assertTrue(traits.sizeRange().equals(Optional.of(current)), "the chick was saved in " + traits.sizeRange());
        helper.assertTrue(Math.abs(traits.scale() - base) <= current.variation() + 1.0e-9,
                "a " + traits.sex() + " chick of " + traits.scale() + " is outside the new range");
        helper.assertTrue(Math.abs(traits.scale() - (base + 0.05)) < 1.0e-9,
                "the parents weren't moved into the new range: a " + traits.sex() + " chick of " + traits.scale());
        helper.succeed();
    }

    // A fertilized egg from before ranges were saved takes the chicken's range when a nesting box first counts it,
    // so it keeps that range if the numbers are edited before it hatches.
    public static void anEggWithoutARangeTakesOneInTheBox(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.setItem(0, FertilizedEggItem.create(eggData(mediumHen(), 1.2, 1_000L)));
        BarnyardConfig config = BarnyardConfig.current();
        SizeSettings current;
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"femaleScale\": 0.87, \"maleScale\": 1.13, \"scaleVariation\": 0.1,"
                    + " \"species\": {\"minecraft:chicken\": {\"femaleScale\": 0.7, \"maleScale\": 1.3}}}"));
            current = BarnyardConfig.current().sizeFor("minecraft:chicken");
            NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        } finally {
            BarnyardConfig.set(config);
        }

        helper.assertTrue(current.equals(new SizeSettings(0.7, 1.3, 0.1)), "the test config wasn't read: " + current);
        Optional<EggData> data = FertilizedEggItem.data(box.getItem(0));
        helper.assertTrue(data.isPresent() && current.equals(data.get().sizeRange()), "the egg in the box has " + data);
        helper.succeed();
    }

    // With chickens excluded, an egg from before ranges were saved is left as it was, like an excluded mother's
    // pregnancy, so it takes the range in force when chickens are switched back on rather than today's.
    public static void anExcludedEggWithoutARangeIsLeftAlone(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.setItem(0, FertilizedEggItem.create(eggData(mediumHen(), 1.2, 1_000L)));
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"exclude\": [\"minecraft:chicken\"]}"));
            NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        } finally {
            BarnyardConfig.set(config);
        }

        Optional<EggData> data = FertilizedEggItem.data(box.getItem(0));
        helper.assertTrue(data.isPresent() && data.get().sizeRange() == null, "the excluded chicken's egg has " + data);
        helper.succeed();
    }

    public static void blockedFrontHatchesOnTop(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        helper.setBlock(BOX.north(), Blocks.STONE.defaultBlockState());
        box.setItem(0, FertilizedEggItem.create(new EggData("minecraft:chicken", UUID.randomUUID(), null, largeHen(), Growth.wild(), 0.5, 0.5,
                1.2, Growth.wild(), 0.5, "", 1_000L, 0L)));

        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);

        chickIn(helper, BOX.above());
        helper.succeed();
    }

    // A box saved long ago counts the time it was unloaded on its first tick back, and an egg that ran out hatches.
    public static void hatchingCatchesUpAfterUnload(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        CompoundTag saved = GameTestCompat.saved(helper, box);
        saved.putLong("lastCounted", helper.getLevel().getGameTime() - 50_000L);
        helper.getLevel().removeBlockEntity(helper.absolutePos(BOX));

        NestingBoxBlockEntity loaded = (NestingBoxBlockEntity) GameTestCompat.loaded(helper, helper.absolutePos(BOX), helper.getBlockState(BOX), saved);
        helper.getLevel().setBlockEntity(loaded);
        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), loaded);

        helper.assertTrue(loaded.getItem(0).isEmpty(), "an egg that ran out while unloaded didn't hatch: " + FertilizedEggItem.data(loaded.getItem(0))
                + ", saved lastCounted " + saved.get("lastCounted") + ", now " + helper.getLevel().getGameTime());
        chickIn(helper, BOX.north());
        helper.succeed();
    }

    // A box that was unloaded when its egg ran out dates the chick from then, and it has grown since.
    public static void lateHatchIsBornWhenDue(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        CompoundTag saved = GameTestCompat.saved(helper, box);
        saved.putLong("lastCounted", helper.getLevel().getGameTime() - 5_000L);
        helper.getLevel().removeBlockEntity(helper.absolutePos(BOX));

        NestingBoxBlockEntity loaded = (NestingBoxBlockEntity) GameTestCompat.loaded(helper, helper.absolutePos(BOX), helper.getBlockState(BOX), saved);
        helper.getLevel().setBlockEntity(loaded);
        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), loaded);

        Animal chick = chickIn(helper, BOX.north());
        AnimalTraits traits = traits(helper, chick);
        long hatched = helper.getLevel().getGameTime() - 4_000L;
        helper.assertTrue(traits.bornTick() == hatched, "the chick was born at " + traits.bornTick() + ", not " + hatched);
        helper.assertTrue(chick.getAge() == -(traits.growthTicks() - 4_000), "the chick hasn't grown since it hatched: age " + chick.getAge()
                + " of " + traits.growthTicks());
        helper.succeed();
    }

    // An egg whose animal doesn't exist (its mod was removed, say) stays in its nest instead of vanishing.
    public static void failedHatchKeepsTheEgg(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        EggData data = new EggData("barnyard_romance:no_such_bird", UUID.randomUUID(), null, largeHen(), Growth.wild(), 0.5, 0.5,
                1.2, Growth.wild(), 0.5, "", 1_000L, 0L);
        box.setItem(0, FertilizedEggItem.create(data));

        for (int i = 0; i < 3; i++) {
            NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        }

        helper.assertTrue(FertilizedEggItem.data(box.getItem(0)).isPresent(), "the egg that couldn't hatch is gone: " + box.getItem(0));
        helper.assertTrue(chickensIn(helper) == 0, "something hatched from it");
        helper.succeed();
    }

    // The countdowns are brought up to date once a second. In between nothing in the box changes, so its chunk has
    // nothing new to save and comparators have nothing to look at.
    public static void aBoxIsOnlySavedWhenItsEggsChange(GameTestHelper helper) {
        BlockPos at = helper.absolutePos(BOX);
        box(helper, BOX);
        int[] changes = {0};
        NestingBoxBlockEntity box = new NestingBoxBlockEntity(at, helper.getBlockState(BOX)) {
            @Override
            public void setChanged() {
                changes[0]++;
            }
        };
        box.setLevel(helper.getLevel());
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        NestingBoxBlockEntity.serverTick(helper.getLevel(), at, helper.getBlockState(BOX), box);
        changes[0] = 0;

        NestingBoxBlockEntity.serverTick(helper.getLevel(), at, helper.getBlockState(BOX), box);

        helper.assertTrue(changes[0] == 0, "a tick that counted nothing marked the box changed");
        helper.succeed();
    }

    // /time add and sleeping move the overworld clock without the game time; eggs in a box count that time too. The
    // clock is put back within the tick so the other tests' days stay where they were.
    public static void timeSkipCountsEggsDown(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.setItem(0, FertilizedEggItem.create(eggData(largeHen(), 1.2, 20_000L)));
        NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        long before = helper.getLevel().getOverworldClockTime();
        try {
            GameTestCompat.setOverworldClock(helper, before + GameDay.TICKS);
            NestingBoxBlockEntity.serverTick(helper.getLevel(), helper.absolutePos(BOX), helper.getBlockState(BOX), box);
        } finally {
            GameTestCompat.setOverworldClock(helper, before);
        }

        helper.assertTrue(box.getItem(0).isEmpty(), "a day went by and the egg didn't hatch: " + FertilizedEggItem.data(box.getItem(0)));
        chickIn(helper, BOX.north());
        helper.succeed();
    }

    public static void henLaysIntoANearbyBox(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 2));
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), () -> {
            NestingBoxBlockEntity box = placed[0];
            box.finishSitting();
            helper.assertTrue(box.getItem(0).is(Items.EGG) && box.getItem(0).getCount() == 2, "the box holds " + box.getItem(0));
            helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 0, "she laid on the ground too");
            helper.assertTrue(!box.occupied(), "she's still in the box");
            helper.succeed();
        });
    }

    // A box set into a pen's fence, with fence on top so no one hops out over it: the hen walks up to it instead of
    // trying to stand on it.
    public static void henUsesABoxWithAFenceOnTop(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            helper.getLevel().setBlockAndUpdate(placed[0].getBlockPos().above(), Blocks.OAK_FENCE.defaultBlockState());
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));
            helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 0, "she laid on the ground instead of heading for the box");
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), helper::succeed);
    }

    public static void boxEggIsFertilizedWithAFedRooster(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, 5);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), () -> {
            NestingBoxBlockEntity box = placed[0];
            box.finishSitting();
            EggData egg = FertilizedEggItem.data(box.getItem(0)).orElseThrow(() -> GameTestCompat.failure(helper, "the box egg is " + box.getItem(0)));
            helper.assertTrue(rooster.getUUID().equals(egg.father()), "the father is " + egg.father());
            helper.assertTrue(hen.getUUID().equals(egg.mother()), "the mother is " + egg.mother());
            helper.succeed();
        });
    }

    public static void heavyHenEggHatchesSooner(GameTestHelper helper) {
        Animal heavy = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal light = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 3);
        chicken(helper, Sex.MALE, 1.2, 0.5, 5);
        Services.DATA.set(heavy, traits(helper, heavy).withWeight(1.0));
        Services.DATA.set(light, traits(helper, light).withWeight(0.0));
        BarnyardConfig config = BarnyardConfig.current();
        long heavyTotal = 0L;
        long lightTotal = 0L;
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"hatchTicksMin\": 100, \"hatchTicksMax\": 200}}}}"));
            for (int i = 0; i < 20; i++) {
                heavyTotal += fertile(helper, heavy).totalTicks();
                lightTotal += fertile(helper, light).totalTicks();
            }
        } finally {
            BarnyardConfig.set(config);
        }

        helper.assertTrue(heavyTotal < lightTotal, "heavy hens' eggs take " + heavyTotal + " ticks, light hens' " + lightTotal);
        helper.succeed();
    }

    public static void closestRoosterIsTheFather(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal near = chicken(helper, Sex.MALE, 1.2, 0.5, 4);
        chicken(helper, Sex.MALE, 1.2, 0.5, 8);

        EggData egg = fertile(helper, hen);

        helper.assertTrue(near.getUUID().equals(egg.father()), "the father isn't the closest rooster");
        helper.succeed();
    }

    public static void eachFertilizedEggCostsTheRooster15(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = rooster(helper, 1.0, 5);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 2));
            CourtshipGameTests.assertVigour(helper, rooster, 0.7);
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), () -> {
            placed[0].finishSitting();
            helper.assertTrue(boxEggs(placed[0], EggsItems.FERTILIZED_EGG) == 2, "the box holds " + boxEggs(placed[0], EggsItems.FERTILIZED_EGG) + " fertilized eggs");
            helper.succeed();
        });
    }

    // She unloads halfway to the box, with her eggs already counted and paid for by the rooster. Loaded again, she sets
    // off with the same eggs, and he doesn't pay twice.
    public static void aHenUnloadedOnHerWayKeepsHerEggs(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        UUID id = hen.getUUID();
        Animal rooster = rooster(helper, 1.0, 5);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 2));
            helper.assertTrue(LayInNestGoal.target(hen).isPresent(), "she never set off");
            Animal back = unloadedAndBack(helper, hen);
            inPen(() -> EggLaying.serverTick(back, helper.getLevel()));
            helper.assertTrue(LayInNestGoal.target(back).isPresent(), "she forgot the eggs she was taking to the box");
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), () -> {
            placed[0].finishSitting();
            helper.assertTrue(boxEggs(placed[0], EggsItems.FERTILIZED_EGG) == 2, "the box holds " + boxEggs(placed[0], EggsItems.FERTILIZED_EGG) + " fertilized eggs");
            CourtshipGameTests.assertVigour(helper, rooster, 0.7);
            Animal out = (Animal) helper.getLevel().getEntity(id);
            inPen(() -> EggLaying.serverTick(out, helper.getLevel()));
            helper.assertTrue(LayInNestGoal.target(out).isEmpty(), "she set off again with eggs she has laid");
            helper.succeed();
        });
    }

    // The box is gone by the time she's back, so she lays where she is, once.
    public static void aHenBackWithNoBoxLaysOnTheGround(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);

        helper.runAfterDelay(LANDED, () -> {
            NestingBoxBlockEntity box = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 2));
            helper.getLevel().removeBlock(box.getBlockPos(), false);
            Animal back = unloadedAndBack(helper, hen);
            inPen(() -> {
                EggLaying.serverTick(back, helper.getLevel());
                EggLaying.serverTick(back, helper.getLevel());
            });
            helper.assertTrue(eggsNear(helper, back, Items.EGG) == 2, "she laid " + eggsNear(helper, back, Items.EGG) + " of her 2 eggs");
            helper.succeed();
        });
    }

    // The animal saved with its chunk and loaded again, as a new entity.
    static <T extends Animal> T unloadedAndBack(GameTestHelper helper, T animal) {
        T back = GameTestCompat.reloaded(helper, animal);
        animal.discard();
        helper.getLevel().addFreshEntity(back);
        return back;
    }

    public static void aSpentRoosterLaysPlain(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        rooster(helper, 0.1, 5);

        helper.runAfterDelay(LANDED, () -> {
            Optional<ItemStack>[] egg = new Optional[1];
            inPen(() -> egg[0] = EggLaying.fertilizedEgg(hen, helper.getLevel()));
            helper.assertTrue(egg[0].isEmpty(), "a rooster with 10% Vigour fertilized an egg");
            helper.succeed();
        });
    }

    public static void aRoosterRunsOutMidSitting(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = rooster(helper, 0.15, 5);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 2));
            CourtshipGameTests.assertVigour(helper, rooster, 0.0);
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), () -> {
            placed[0].finishSitting();
            helper.assertTrue(boxEggs(placed[0], EggsItems.FERTILIZED_EGG) == 1 && boxEggs(placed[0], Items.EGG) == 1,
                    "the box holds " + boxEggs(placed[0], EggsItems.FERTILIZED_EGG) + " fertilized and " + boxEggs(placed[0], Items.EGG) + " plain eggs");
            helper.succeed();
        });
    }

    // Checked once both birds have landed: a rooster in the air has no path, and that alone doesn't rule him out.
    public static void aRoosterInAnotherPenDoesNotFertilize(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = rooster(helper, 1.0, 5);
        boolean[] fenced = {false};

        once(helper, rooster::onGround, () -> {
            CourtshipGameTests.fenceAround(helper, rooster);
            fenced[0] = true;
        });
        once(helper, () -> fenced[0] && hen.onGround() && rooster.onGround(), () -> {
            Optional<ItemStack>[] egg = new Optional[1];
            inPen(() -> egg[0] = EggLaying.fertilizedEgg(hen, helper.getLevel()));
            helper.assertTrue(egg[0].isEmpty(), "a rooster behind a fence fertilized an egg: the rooster at "
                    + helper.relativePos(rooster.blockPosition()) + ", the hen at " + helper.relativePos(hen.blockPosition()));
            helper.succeed();
        });
    }

    public static void groundEggsCostTheRoosterNothing(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = rooster(helper, 1.0, 3);

        helper.runAfterDelay(LANDED, () -> {
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));
            helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 1, "no plain egg on the ground");
            CourtshipGameTests.assertVigour(helper, rooster, 1.0);
            helper.succeed();
        });
    }

    // Never fed, so each egg also costs him half a heart.
    public static void aHungryRoosterPaysHealthPerEgg(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, 5);
        rooster.setHealth(4.0F);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 2));
            helper.assertTrue(Math.abs(rooster.getHealth() - 2.0F) < 1.0e-4F, "the rooster's health is " + rooster.getHealth());
            CourtshipGameTests.assertVigour(helper, rooster, 0.7);
        });

        once(helper, () -> placed[0] != null && placed[0].occupied(), helper::succeed);
    }

    public static void groundEggsArePlainWithARooster(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        chicken(helper, Sex.MALE, 1.2, 0.5, 3);

        inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));

        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 1, "no plain egg on the ground");
        helper.assertTrue(eggsNear(helper, hen, EggsItems.FERTILIZED_EGG) == 0, "a fertilized egg on the ground");
        helper.succeed();
    }

    public static void farBoxIsIgnored(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        boxBeside(helper, hen, 5);
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 3}}}}"));
            EggLaying.layDue(hen, helper.getLevel(), 1);
        } finally {
            BarnyardConfig.set(config);
        }

        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 1, "a hen went for a box out of range");
        helper.succeed();
    }

    public static void secondHenDoesNotShareABox(GameTestHelper helper) {
        Animal first = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal second = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 3);
        Animal third = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 4);

        helper.runAfterDelay(LANDED, () -> {
            NestingBoxBlockEntity taken = boxBeside(helper, second, 4);
            NestingBoxBlockEntity free = boxAt(helper, penFloor(helper, second, 7, 7));
            helper.assertTrue(taken.enter(first, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime()), "the first hen couldn't get in");
            inPen(() -> EggLaying.layDue(second, helper.getLevel(), 1));
            BlockPos chosen = LayInNestGoal.target(second).orElse(null);
            helper.getLevel().removeBlock(free.getBlockPos(), false);
            inPen(() -> EggLaying.layDue(third, helper.getLevel(), 1));

            helper.assertTrue(free.getBlockPos().equals(chosen), "the second hen headed for " + chosen + ", not the free box at " + free.getBlockPos());
            helper.assertTrue(eggsNear(helper, third, Items.EGG) == 1 && LayInNestGoal.target(third).isEmpty(), "a hen with only a taken box didn't lay on the ground");
            helper.succeed();
        });
    }

    public static void unreachableBoxGivesUp(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);

        helper.runAfterDelay(LANDED, () -> {
            BlockPos at = boxBeside(helper, hen, 5).getBlockPos();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                helper.getLevel().setBlockAndUpdate(at.relative(side), Blocks.STONE.defaultBlockState());
                helper.getLevel().setBlockAndUpdate(at.relative(side).above(), Blocks.STONE.defaultBlockState());
            }
            helper.getLevel().setBlockAndUpdate(at.above(), Blocks.STONE.defaultBlockState());
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));
        });

        once(helper, () -> eggsNear(helper, hen, Items.EGG) == 1, () -> {
            helper.assertTrue(LayInNestGoal.target(hen).isEmpty(), "she's still heading for the walled-in box");
            helper.succeed();
        });
    }

    public static void sittingHenReservesHerSlot(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        for (int i = 0; i < NestingBoxBlockEntity.SLOTS - 1; i++) {
            box.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        }
        Animal hen = hen(helper, mediumHen(), 0.5);
        box.enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
        NestingBoxMenu menu = new NestingBoxMenu(1, holding(helper, Items.STICK).getInventory(), box);

        boolean playerFits = menu.getSlot(NestingBoxBlockEntity.SLOTS - 1).mayPlace(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        boolean boxFits = box.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));

        helper.assertTrue(!playerFits && !boxFits, "the sitting hen's nest was taken");
        helper.succeed();
    }

    public static void henInBoxStaysInHerdBook(GameTestHelper helper) {
        Animal hen = hen(helper, mediumHen(), 0.6);
        hen.setCustomName(net.minecraft.network.chat.Component.literal("Henrietta"));
        HerdBooks.register(new ItemStack(HerdItems.HERD_BOOK), hen);
        UUID id = hen.getUUID();
        NestingBoxBlockEntity box = box(helper, BOX);
        HerdBookData herd = HerdBookData.get(helper.getLevel().getServer());

        box.enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
        boolean aliveInside = herd.record(id).alive() && herd.ledger().node(id).alive();
        box.finishSitting();

        Entity back = helper.getLevel().getEntity(id);
        helper.assertTrue(aliveInside, "the herd book thinks the hen in the box died");
        helper.assertTrue(back instanceof Animal, "the hen didn't come back out");
        helper.assertTrue(back.getCustomName() != null && back.getCustomName().getString().equals("Henrietta"), "the hen lost her name");
        helper.assertTrue(traits(helper, (Animal) back).get(CARE).familiarity() == 0.6, "the hen lost her familiarity");
        helper.succeed();
    }

    public static void breakingBoxReleasesHenAndEggs(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        box.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        Animal hen = hen(helper, mediumHen(), 0.5);
        UUID id = hen.getUUID();
        box.enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());

        helper.destroyBlock(BOX);

        helper.assertTrue(helper.getLevel().getEntity(id) instanceof Animal, "breaking the box didn't let the hen out");
        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2.0));
        helper.assertTrue(dropped.stream().anyMatch(item -> item.getItem().is(EggsItems.FERTILIZED_EGG)), "breaking the box lost its egg");
        helper.assertTrue(dropped.stream().anyMatch(item -> item.getItem().is(Items.EGG)), "breaking the box lost the sitting hen's egg");
        helper.succeed();
    }

    // Her animal's mod is gone, or another mod won't let her join the world: breaking the box mustn't lose her. The box
    // drops as an item that still holds her, and placed again it has her in it, ready to try again.
    public static void aHenWhoCannotComeOutStaysInTheDroppedBox(GameTestHelper helper) {
        helper.setBlock(BOX.below(), Blocks.STONE.defaultBlockState());
        NestingBoxBlockEntity box = box(helper, BOX);
        box.enter(hen(helper, mediumHen(), 0.5), List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
        CompoundTag saved = box.occupant().hen();
        saved.putString("id", "barnyard_romance:no_such_bird");

        helper.destroyBlock(BOX);

        List<ItemEntity> dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2.0));
        ItemStack held = dropped.stream().map(ItemEntity::getItem).filter(stack -> stack.is(EggsBlocks.NESTING_BOX_ITEM)).findFirst()
                .orElseThrow(() -> GameTestCompat.failure(helper, "the hen was lost with her box: " + dropped));
        Player player = GameTestCompat.mockPlayer(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, held.copy());
        BlockPos floor = helper.absolutePos(BOX.below());
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atBottomCenterOf(floor.above()), Direction.UP, floor, false)));
        NestingBoxBlockEntity placed = (NestingBoxBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(BOX));
        helper.assertTrue(placed != null && placed.occupied() && placed.occupant().hen().equals(saved), "the placed box doesn't hold the hen");
        helper.assertTrue(placed.occupant().eggs().isEmpty(), "her eggs dropped and are in the box too");
        helper.succeed();
    }

    public static void boxSurvivesSaveWithHen(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        Animal hen = hen(helper, mediumHen(), 0.5);
        UUID id = hen.getUUID();
        box.enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
        CompoundTag saved = GameTestCompat.saved(helper, box);
        helper.getLevel().removeBlockEntity(helper.absolutePos(BOX));

        BlockEntity loaded = GameTestCompat.loaded(helper, helper.absolutePos(BOX), helper.getBlockState(BOX), saved);
        helper.getLevel().setBlockEntity(loaded);
        ((NestingBoxBlockEntity) loaded).finishSitting();

        helper.assertTrue(helper.getLevel().getEntity(id) instanceof Animal, "the hen was lost when the box was saved");
        helper.assertTrue(((NestingBoxBlockEntity) loaded).getItem(0).is(Items.EGG), "the saved box lost her egg");
        helper.succeed();
    }

    // However many eggs she has, she lays them in one sitting: a quarter of an in-game hour, five minutes more for each
    // egg after the first.
    public static void henSitsLongerForMoreEggs(GameTestHelper helper) {
        NestingBoxBlockEntity one = box(helper, BOX);
        NestingBoxBlockEntity three = box(helper, BOX.east(2));
        long now = helper.getLevel().getGameTime();

        one.enter(hen(helper, mediumHen(), 0.5), List.of(new ItemStack(Items.EGG)), now);
        three.enter(hen(helper, mediumHen(), 0.5), List.of(new ItemStack(Items.EGG), new ItemStack(Items.EGG), new ItemStack(Items.EGG)), now);

        helper.assertTrue(one.occupant() != null && one.occupant().exitAt() == now + 250L, "with one egg she sits until " + one.occupant());
        helper.assertTrue(three.occupant() != null && three.occupant().exitAt() == now + 416L, "with three eggs she sits until " + three.occupant());
        helper.succeed();
    }

    public static void boxTakesEveryEggOfASitting(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        List<ItemStack> eggs = List.of(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)),
                FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)), FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        box.enter(hen(helper, mediumHen(), 0.5), eggs, helper.getLevel().getGameTime());

        box.finishSitting();

        for (int slot = 0; slot < 3; slot++) {
            helper.assertTrue(box.getItem(slot).is(EggsItems.FERTILIZED_EGG), "nest " + (slot + 1) + " holds " + box.getItem(slot));
        }
        helper.assertTrue(!box.occupied(), "she's still in the box");
        helper.succeed();
    }

    // A box with room for only some of her eggs still takes her; the rest are left in front of it as they are.
    public static void eggsThatDoNotFitComeOutWithHer(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        for (int i = 0; i < NestingBoxBlockEntity.SLOTS - 1; i++) {
            box.placeEgg(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        }
        List<ItemStack> eggs = List.of(FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)), FertilizedEggItem.create(eggData(largeHen(), 1.2, 1_000L)));
        boolean took = box.enter(hen(helper, mediumHen(), 0.5), eggs, helper.getLevel().getGameTime());

        box.finishSitting();

        int outside = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(BOX)).inflate(2.0)).stream()
                .filter(item -> item.getItem().is(EggsItems.FERTILIZED_EGG))
                .mapToInt(item -> item.getItem().getCount())
                .sum();
        helper.assertTrue(took, "a box with one free nest turned her away");
        helper.assertTrue(box.getItem(NestingBoxBlockEntity.SLOTS - 1).is(EggsItems.FERTILIZED_EGG), "the last nest holds " + box.getItem(NestingBoxBlockEntity.SLOTS - 1));
        helper.assertTrue(outside == 1, outside + " fertilized eggs were left outside, not 1");
        helper.succeed();
    }

    // When her time comes she lays the rest of the day's eggs together, even from an older save's spread-out plan.
    public static void dueEggsAreLaidTogether(GameTestHelper helper) {
        Animal hen = hen(helper, mediumHen(), 0.0);
        long day = 10L;
        long before = helper.getLevel().getOverworldClockTime();
        BarnyardConfig config = BarnyardConfig.current();
        Laying after;
        try {
            GameTestCompat.setOverworldClock(helper, at(day, 10_000));
            Services.DATA.set(hen, EggsFeature.LAYING, new Laying(day, List.of(10_000, 12_000, 15_000), 0));
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 0, \"roosterRange\": 0}}}}"));
            EggLaying.serverTick(hen, helper.getLevel());
            after = Services.DATA.get(hen, EggsFeature.LAYING).orElseThrow();
        } finally {
            BarnyardConfig.set(config);
            GameTestCompat.setOverworldClock(helper, before);
        }

        helper.assertTrue(eggsNear(helper, hen, Items.EGG) == 3, "she laid " + eggsNear(helper, hen, Items.EGG) + " of her 3 eggs");
        helper.assertTrue(after.next() == 3, "her day isn't done: " + after);
        helper.succeed();
    }

    // Box and rooster ranges small enough that other tests' pens, laid out alongside, are out of reach. Swapped in
    // and back within the tick, like every config change in these tests.
    static void inPen(Runnable action) {
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 8, \"roosterRange\": 4}}}}"));
            action.run();
        } finally {
            BarnyardConfig.set(config);
        }
    }

    // An egg that came due while the hen sat in a box is laid when she comes out, not skipped.
    public static void eggDueWhileSittingIsLaidAfter(GameTestHelper helper) {
        Animal hen = hen(helper, mediumHen(), 0.0);
        UUID id = hen.getUUID();
        NestingBoxBlockEntity box = box(helper, BOX);
        long day = 10L;
        long clock = at(day, 10_000);
        long before = helper.getLevel().getOverworldClockTime();
        BarnyardConfig config = BarnyardConfig.current();
        Animal back;
        try {
            GameTestCompat.setOverworldClock(helper, clock);
            Services.DATA.set(hen, EggsFeature.LAYING, new Laying(day, List.of(9_500, 15_000), 0));
            box.enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
            box.finishSitting();
            back = (Animal) helper.getLevel().getEntity(id);
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 0, \"roosterRange\": 0}}}}"));
            EggLaying.serverTick(back, helper.getLevel());
        } finally {
            BarnyardConfig.set(config);
            GameTestCompat.setOverworldClock(helper, before);
        }

        helper.assertTrue(eggsNear(helper, back, Items.EGG) == 2, "she laid " + eggsNear(helper, back, Items.EGG) + " of the 2 eggs left after sitting");
        helper.succeed();
    }

    // A second egg coming due on the way to a box waits; it doesn't send her off on a new trip or vanish.
    public static void walkingHenKeepsHerNextEgg(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.0, 2);

        helper.runAfterDelay(LANDED, () -> {
            BlockPos box = boxBeside(helper, hen, 5).getBlockPos();
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));
            long day = 10L;
            long before = helper.getLevel().getOverworldClockTime();
            Laying after;
            try {
                GameTestCompat.setOverworldClock(helper, at(day, 10_000));
                Services.DATA.set(hen, EggsFeature.LAYING, new Laying(day, List.of(10_000, 15_000), 0));
                inPen(() -> EggLaying.serverTick(hen, helper.getLevel()));
                after = Services.DATA.get(hen, EggsFeature.LAYING).orElseThrow();
            } finally {
                GameTestCompat.setOverworldClock(helper, before);
            }

            helper.assertTrue(box.equals(LayInNestGoal.target(hen).orElse(null)), "her trip changed to " + LayInNestGoal.target(hen));
            helper.assertTrue(after.next() == 0, "the egg due on the way was used up: " + after);
            helper.succeed();
        });
    }

    // A hen on a lead doesn't go into a box: leashed on her way, she gives up and lays on the ground.
    public static void leashedHenLaysOnTheGround(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.0, 2);
        NestingBoxBlockEntity[] placed = new NestingBoxBlockEntity[1];

        helper.runAfterDelay(LANDED, () -> {
            placed[0] = boxBeside(helper, hen, 5);
            inPen(() -> EggLaying.layDue(hen, helper.getLevel(), 1));
            helper.assertTrue(LayInNestGoal.target(hen).isPresent(), "she didn't set off for the box");
            BlockPos post = hen.blockPosition().north();
            helper.getLevel().setBlockAndUpdate(post, Blocks.OAK_FENCE.defaultBlockState());
            hen.setLeashedTo(LeashFenceKnotEntity.getOrCreateKnot(helper.getLevel(), post), true);
            boolean took = placed[0].enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
            helper.assertTrue(!took, "the box took a leashed hen");
        });

        once(helper, () -> eggsNear(helper, hen, Items.EGG) == 1, () -> {
            helper.assertTrue(LayInNestGoal.target(hen).isEmpty() && !placed[0].occupied(), "a leashed hen still went for the box");
            helper.succeed();
        });
    }

    // Another entity with her id (a copied box, /clone) can't keep her in: she comes out under a new id.
    public static void henComesOutDespiteACopy(GameTestHelper helper) {
        NestingBoxBlockEntity box = box(helper, BOX);
        Animal hen = hen(helper, mediumHen(), 0.5);
        UUID id = hen.getUUID();
        box.enter(hen, List.of(new ItemStack(Items.EGG)), helper.getLevel().getGameTime());
        //? if >=1.21.2 {
        Animal twin = EntityTypes.CHICKEN.create(helper.getLevel(), EntitySpawnReason.TRIGGERED);
        //?} else
        //Animal twin = EntityTypes.CHICKEN.create(helper.getLevel());
        twin.setUUID(id);
        twin.setPos(helper.absoluteVec(new Vec3(5.5, 1.0, 6.5)));
        helper.getLevel().addFreshEntity(twin);
        int before = chickensIn(helper);

        box.finishSitting();

        helper.assertTrue(chickensIn(helper) == before + 1, "the hen didn't come out: " + before + " chickens before, " + chickensIn(helper) + " after");
        helper.assertTrue(!box.occupied(), "the hen is still in the box");
        helper.succeed();
    }

    // A fed, familiar hen with a fed rooster and a box with room nearby lays fertilized eggs tomorrow.
    public static void herdBookShowsFertilizedEggs(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, 4);
        FamiliarityCare.markEaten(hen);
        FamiliarityCare.markEaten(rooster);
        box(helper, BOX);

        HerdEntry entry = bookEntry(helper, hen);

        helper.assertTrue(entry.eggs().equals(Optional.of(EggOutlook.Kind.FERTILIZED)), "the book shows " + entry.eggs());
        helper.assertTrue(entry.eggTip().equals(TextComponents.of(new EggOutlook(EggOutlook.Kind.FERTILIZED, 2, List.of()).tooltip())),
                "the icon's tooltip is " + entry.eggTip());
        helper.succeed();
    }

    public static void herdBookSaysWhyEggsArePlain(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        FamiliarityCare.markEaten(hen);
        box(helper, BOX);

        HerdEntry entry = bookEntry(helper, hen);

        helper.assertTrue(entry.eggs().equals(Optional.of(EggOutlook.Kind.PLAIN)), "the book shows " + entry.eggs());
        helper.assertTrue(entry.lines().stream().anyMatch(line -> line.kind() == StatKind.EGGS), "her page has no eggs line");
        helper.assertTrue(entry.lines().stream().anyMatch(line -> line.text().equals(TextComponents.of(EggOutlook.Reason.NO_ROOSTER.text()))),
                "her page doesn't say there's no rooster");
        helper.succeed();
    }

    public static void herdBookShowsNoEggsForAnUnfedHen(GameTestHelper helper) {
        Animal hen = chicken(helper, Sex.FEMALE, mediumHen(), 0.5, 2);
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, 4);
        FamiliarityCare.markEaten(rooster);
        box(helper, BOX);

        HerdEntry entry = bookEntry(helper, hen);

        helper.assertTrue(entry.eggs().equals(Optional.of(EggOutlook.Kind.NO_EGGS)), "the book shows " + entry.eggs());
        helper.succeed();
    }

    public static void herdBookShowsNoEggsForRoosters(GameTestHelper helper) {
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, 4);
        FamiliarityCare.markEaten(rooster);

        HerdEntry entry = bookEntry(helper, rooster);

        helper.assertTrue(entry.eggs().isEmpty(), "a rooster has an egg icon: " + entry.eggs());
        helper.succeed();
    }

    // The animal's entry in a new herd book, worked out with ranges that stay inside this test's pen.
    static HerdEntry bookEntry(GameTestHelper helper, Animal animal) {
        ItemStack book = new ItemStack(HerdItems.HERD_BOOK);
        List<HerdEntry>[] entries = new List[1];
        inPen(() -> {
            HerdBooks.register(book, animal);
            entries[0] = HerdBooks.entries(helper.getLevel().getServer(), ItemData.get(book, HerdComponents.HERD_BOOK), helper.getLevel().getGameTime());
        });
        return entries[0].stream().filter(entry -> entry.id().equals(animal.getUUID())).findFirst()
                .orElseThrow(() -> GameTestCompat.failure(helper, "the animal isn't in the book"));
    }

    // A grown rooster fed today and yesterday (so not hungry), with the given Vigour today.
    static Animal rooster(GameTestHelper helper, double vigour, int x) {
        Animal rooster = chicken(helper, Sex.MALE, 1.2, 0.5, x);
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        Services.DATA.set(rooster, traits(helper, rooster).with(CARE, traits(helper, rooster).get(CARE).withHunger(new Hunger(today, today, -1L))).with(VIGOUR, new Vigour(vigour, today, -1L)));
        return rooster;
    }

    static int boxEggs(NestingBoxBlockEntity box, Item egg) {
        int count = 0;
        for (int slot = 0; slot < box.getContainerSize(); slot++) {
            if (box.getItem(slot).is(egg)) {
                count += box.getItem(slot).getCount();
            }
        }
        return count;
    }

    static EggData fertile(GameTestHelper helper, Animal hen) {
        return EggLaying.fertilizedEgg(hen, helper.getLevel()).flatMap(FertilizedEggItem::data)
                .orElseThrow(() -> GameTestCompat.failure(helper, "no fertilized egg"));
    }

    // A box on the floor the hen stands on, east of where she was put in the pen (x 2, z 4), its hole towards her.
    // It goes by her spawn point, not where she has wandered to, so it always lands inside the pen.
    static NestingBoxBlockEntity boxBeside(GameTestHelper helper, Animal hen, int blocks) {
        return boxAt(helper, penFloor(helper, hen, 2 + blocks, 4));
    }

    static BlockPos penFloor(GameTestHelper helper, Animal hen, int x, int z) {
        return helper.absolutePos(new BlockPos(x, 0, z)).atY(hen.getBlockY());
    }

    static NestingBoxBlockEntity boxAt(GameTestHelper helper, BlockPos absolute) {
        helper.getLevel().setBlockAndUpdate(absolute, EggsBlocks.NESTING_BOX.defaultBlockState().setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
        return (NestingBoxBlockEntity) helper.getLevel().getBlockEntity(absolute);
    }

    // Runs then once, on the first tick when is true.
    // The chick the box at BOX hatches, taken the tick it turns up in front of the hole (or below it: the test box
    // stands a block above the floor), as it soon walks off. It must have hatched by COUNT_AND_HATCH.
    static void onceHatched(GameTestHelper helper, Consumer<Chicken> then) {
        boolean[] done = {false};
        helper.onEachTick(() -> {
            if (done[0]) {
                return;
            }
            List<Chicken> chicks = helper.getLevel().getEntitiesOfClass(Chicken.class, new AABB(helper.absolutePos(BOX.north())).expandTowards(0.0, -2.0, 0.0));
            if (!chicks.isEmpty() || helper.getTick() >= COUNT_AND_HATCH) {
                done[0] = true;
                helper.assertTrue(chicks.size() == 1 && Jdk.first(chicks).isBaby(), "in front of the hole: " + chicks);
                then.accept(Jdk.first(chicks));
            }
        });
    }

    static void once(GameTestHelper helper, BooleanSupplier is, Runnable then) {
        boolean[] done = {false};
        helper.onEachTick(() -> {
            if (!done[0] && is.getAsBoolean()) {
                done[0] = true;
                then.run();
            }
        });
    }

    static Animal chickIn(GameTestHelper helper, BlockPos pos) {
        List<Chicken> chicks = helper.getLevel().getEntitiesOfClass(Chicken.class, new AABB(helper.absolutePos(pos)));
        if (chicks.size() != 1) {
            throw GameTestCompat.failure(helper, "expected one chick at " + pos + ", found " + chicks.size());
        }
        return Jdk.first(chicks);
    }

    static NestingBoxBlockEntity box(GameTestHelper helper, BlockPos pos) {
        helper.setBlock(pos, EggsBlocks.NESTING_BOX.defaultBlockState());
        return (NestingBoxBlockEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos));
    }

    // An egg dropped onto the pen's floor and ticked by hand until it breaks, all within this tick.
    static void throwAndLand(GameTestHelper helper, ItemStack stack) {
        Vec3 at = helper.absoluteVec(new Vec3(4.5, 3.0, 4.5));
        //? if >=1.21.2 {
        ThrownEgg egg = new ThrownEgg(helper.getLevel(), at.x, at.y, at.z, stack);
        //?} else {
        /*ThrownEgg egg = new ThrownEgg(helper.getLevel(), at.x, at.y, at.z);
        egg.setItem(stack);
        *///?}
        egg.setDeltaMovement(0.0, -1.0, 0.0);
        helper.getLevel().addFreshEntity(egg);
        for (int i = 0; i < 40 && !egg.isRemoved(); i++) {
            egg.tick();
        }
    }

    static int chickensIn(GameTestHelper helper) {
        AABB pen = new AABB(helper.absoluteVec(Vec3.ZERO), helper.absoluteVec(new Vec3(9.0, 5.0, 9.0)));
        return helper.getLevel().getEntitiesOfClass(Chicken.class, pen).size();
    }

    static EggData eggData(double motherScale, double fatherScale, long ticks) {
        return new EggData("minecraft:chicken", UUID.randomUUID(), UUID.randomUUID(), motherScale, Growth.wild(), 0.5, 0.5,
                fatherScale, Growth.wild(), 0.5, "", ticks, ticks);
    }

    // An M hen, three tenths up the chicken range in the config.
    static double mediumHen() {
        return henAt(0.3);
    }

    // An XL hen, at the top of the chicken range in the config.
    static double largeHen() {
        return henAt(1.0);
    }

    private static double henAt(double point) {
        return FeaturesRepository.get(BreedingApi.class).scaleAt(Sex.FEMALE, BarnyardConfig.current().sizeFor("minecraft:chicken"), point);
    }

    static Animal hen(GameTestHelper helper, double scale, double familiarity) {
        return chicken(helper, Sex.FEMALE, scale, familiarity, 3);
    }

    // A test chicken has no eggs of her own due today, so only what a test does makes her lay.
    static Animal chicken(GameTestHelper helper, Sex sex, double scale, double familiarity, int x) {
        Animal chicken = GameTestCompat.spawn(helper, EntityTypes.CHICKEN, x, 1, 4);
        Services.DATA.set(chicken, AnimalTraits.of(sex, scale).with(CARE, FamiliarityState.NONE.fed(familiarity, -1L)));
        Services.DATA.set(chicken, EggsFeature.LAYING, new Laying(GameDay.of(helper.getLevel().getOverworldClockTime()), List.of(), 0));
        return chicken;
    }

    // One tick of the hen's day at the given overworld clock time: hunger is settled first, as the real tick does.
    // No boxes or roosters in reach, so a due egg is laid on the ground at once.
    static Laying tickAt(GameTestHelper helper, Animal hen, long clock) {
        long before = helper.getLevel().getOverworldClockTime();
        BarnyardConfig config = BarnyardConfig.current();
        try {
            GameTestCompat.setOverworldClock(helper, clock);
            FamiliarityCare.settle(hen, clock);
            BarnyardConfig.set(BarnyardConfig.parse("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 0, \"roosterRange\": 0}}}}"));
            EggLaying.serverTick(hen, helper.getLevel());
        } finally {
            BarnyardConfig.set(config);
            GameTestCompat.setOverworldClock(helper, before);
        }
        return Services.DATA.get(hen, EggsFeature.LAYING).orElse(Laying.NONE);
    }

    static long afterMidnight(long day) {
        return at(day, 1);
    }

    // The overworld clock time on a day, given in ticks since that day's midnight.
    static long at(long day, int sinceMidnight) {
        return clock(day) - (GameDay.TICKS - 18_000L) + sinceMidnight;
    }

    static int eggsNear(GameTestHelper helper, Animal animal, Item egg) {
        return helper.getLevel().getEntitiesOfClass(ItemEntity.class, animal.getBoundingBox().inflate(4.0)).stream()
                .filter(item -> item.getItem().is(egg))
                .mapToInt(item -> item.getItem().getCount())
                .sum();
    }
}
