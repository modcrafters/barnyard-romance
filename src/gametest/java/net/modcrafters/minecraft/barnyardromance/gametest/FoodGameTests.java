package net.modcrafters.minecraft.barnyardromance.gametest;

import net.modcrafters.minecraft.barnyardromance.vigour.VigourActions;
import net.modcrafters.minecraft.barnyardromance.vigour.Vigour;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.core.compat.VersionCompat;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.familiarity.Origin;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.food.api.Feed;
import net.modcrafters.minecraft.barnyardromance.food.FoodFile;
import net.modcrafters.minecraft.barnyardromance.food.FoodJson;
import net.modcrafters.minecraft.barnyardromance.food.FoodScanRunner;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.herd.HerdItems;
import net.modcrafters.minecraft.barnyardromance.herd.HerdStick;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyItems;
import net.modcrafters.minecraft.barnyardromance.milk.MilkItems;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourItems;
import net.modcrafters.minecraft.barnyardromance.command.BarnyardCommands;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyFeature;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCodecs;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
//? if >=1.20.5 {
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.ItemLore;
//?} else {
/*import net.minecraft.advancements.Advancement;
import net.minecraft.world.item.TooltipFlag;
*///?}
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.GameType;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import java.util.HashSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.milk.MilkSlices.LACTATION;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// In-game checks for diets, food files and superfoods, run by each loader's game test server.
public final class FoodGameTests {
    private static final TagKey<Item> CONTAINS_MEAT = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "contains_meat"));
    private static final TagKey<Item> CONTAINS_FISH = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(Constants.MOD_ID, "contains_fish"));

    public static final List<BreedingGameTests.Case> CASES = List.of(
            new BreedingGameTests.Case("built_in_diets_load", 20, FoodGameTests::builtInDietsLoad),
            //? if <1.21.2
            //new BreedingGameTests.Case("fed_animals_make_their_eating_sound", 20, FoodGameTests::fedAnimalsMakeTheirEatingSound),
            new BreedingGameTests.Case("group_tag_holds_vanilla_meat", 20, FoodGameTests::groupTagHoldsVanillaMeat),
            new BreedingGameTests.Case("grazers_refuse_meat", 20, FoodGameTests::grazersRefuseMeat),
            new BreedingGameTests.Case("diet_food_feeds", 20, FoodGameTests::dietFoodFeeds),
            new BreedingGameTests.Case("carnivores_get_little_from_salad", 20, FoodGameTests::carnivoresGetLittleFromSalad),
            new BreedingGameTests.Case("hurt_animals_heal_from_food_any_time", 20, FoodGameTests::hurtAnimalsHealFromFoodAnyTime),
            new BreedingGameTests.Case("horses_heal_like_vanilla", 20, FoodGameTests::horsesHealLikeVanilla),
            new BreedingGameTests.Case("old_pregnancy_loads_without_care", 20, FoodGameTests::oldPregnancyLoadsWithoutCare),
            new BreedingGameTests.Case("pregnancy_care_saves_and_syncs", 20, FoodGameTests::pregnancyCareSavesAndSyncs),
            new BreedingGameTests.Case("breeders_mash_speeds_a_pregnancy", 20, FoodGameTests::breedersMashSpeedsAPregnancy),
            new BreedingGameTests.Case("golden_bran_feeds_the_litter", 20, FoodGameTests::goldenBranFeedsTheLitter),
            new BreedingGameTests.Case("superfoods_need_a_pregnant_mother", 20, FoodGameTests::superfoodsNeedAPregnantMother),
            new BreedingGameTests.Case("superfood_recipes_load", 20, FoodGameTests::superfoodRecipesLoad),
            new BreedingGameTests.Case("every_recipe_unlocks_in_the_recipe_book", 20, FoodGameTests::everyRecipeUnlocksInTheRecipeBook),
            new BreedingGameTests.Case("dairy_mash_starts_milk", 20, FoodGameTests::dairyMashStartsMilk),
            new BreedingGameTests.Case("ordinary_food_can_start_milk", 20, FoodGameTests::ordinaryFoodCanStartMilk),
            new BreedingGameTests.Case("a_known_answer_follows_a_food_file_reload", 20, FoodGameTests::aKnownAnswerFollowsAFoodFileReload),
            new BreedingGameTests.Case("a_known_answer_follows_a_config_change", 20, FoodGameTests::aKnownAnswerFollowsAConfigChange),
            new BreedingGameTests.Case("dairy_mash_is_refused_by_a_milking_cow", 20, FoodGameTests::dairyMashIsRefusedByAMilkingCow),
            new BreedingGameTests.Case("dairy_mash_is_refused_by_a_bull", 20, FoodGameTests::dairyMashIsRefusedByABull),
            new BreedingGameTests.Case("stud_mash_restores_half_the_vigour", 20, FoodGameTests::studMashRestoresHalfTheVigour),
            new BreedingGameTests.Case("stud_mash_does_not_count_as_a_meal", 20, FoodGameTests::studMashDoesNotCountAsAMeal),
            new BreedingGameTests.Case("stud_mash_skips_the_daily_rule", 20, FoodGameTests::studMashSkipsTheDailyRule),
            new BreedingGameTests.Case("stud_mash_is_refused_by_females_and_young", 20, FoodGameTests::studMashIsRefusedByFemalesAndYoung),
            new BreedingGameTests.Case("stud_mash_tops_out_at_full", 20, FoodGameTests::studMashTopsOutAtFull),
            new BreedingGameTests.Case("dairy_mash_needs_familiarity", 20, FoodGameTests::dairyMashNeedsFamiliarity),
            new BreedingGameTests.Case("food_scan_reads_real_recipes", 100, FoodGameTests::foodScanReadsRealRecipes),
            new BreedingGameTests.Case("a_second_food_scan_clears_the_first", 100, FoodGameTests::aSecondFoodScanClearsTheFirst),
            new BreedingGameTests.Case("our_creative_tab_holds_every_item", 20, FoodGameTests::ourCreativeTabHoldsEveryItem)
    );

    private FoodGameTests() {
    }

    public static void builtInDietsLoad(GameTestHelper helper) {
        String cow = FoodData.dietFor("minecraft:cow").map(Map.Entry::getKey).orElse("none");
        String wolf = FoodData.dietFor("minecraft:wolf").map(Map.Entry::getKey).orElse("none");
        String cat = FoodData.dietFor("minecraft:cat").map(Map.Entry::getKey).orElse("none");
        helper.assertTrue(cow.equals("barnyard_romance:grazer"), "a cow eats as " + cow);
        helper.assertTrue(wolf.equals("barnyard_romance:carnivore"), "a wolf eats as " + wolf);
        helper.assertTrue(cat.equals("barnyard_romance:feline"), "a cat eats as " + cat);
        helper.succeed();
    }

    public static void groupTagHoldsVanillaMeat(GameTestHelper helper) {
        for (Item item : List.of(Items.RABBIT_STEW, Items.BEEF, Items.COD)) {
            helper.assertTrue(new ItemStack(item).is(CONTAINS_MEAT), item + " is not in contains_meat");
        }
        helper.assertTrue(!new ItemStack(Items.WHEAT).is(CONTAINS_MEAT), "wheat is in contains_meat");
        helper.assertTrue(new ItemStack(Items.COD).is(CONTAINS_FISH), "cod is not in contains_fish");
        helper.assertTrue(!new ItemStack(Items.BEEF).is(CONTAINS_FISH), "beef is in contains_fish");
        helper.succeed();
    }

    public static void grazersRefuseMeat(GameTestHelper helper) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        AnimalTraits before = BreedingGameTests.traits(helper, cow);
        Player player = holding(helper, Items.BEEF);

        InteractionResult result = FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(result == InteractionResult.CONSUME, "offering beef gave " + result);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the cow ate the beef");
        helper.assertTrue(BreedingGameTests.traits(helper, cow).equals(before), "refused beef changed the cow");
        helper.succeed();
    }

    // A carrot isn't cow food in vanilla, but grazers eat vegetables.
    public static void dietFoodFeeds(GameTestHelper helper) {
        Animal cow = withFamiliarity(helper, BreedingGameTests.female(helper, EntityTypes.COW), 0.4);

        FamiliarityActions.interact(cow, holding(helper, Items.CARROT), InteractionHand.MAIN_HAND);

        assertFamiliarity(helper, cow, 0.6);
        helper.succeed();
    }

    public static void carnivoresGetLittleFromSalad(GameTestHelper helper) {
        // Below the threshold, so the feed doesn't also tame it, which would lift it to the taming grace.
        Animal wolf = withFamiliarity(helper, BreedingGameTests.female(helper, EntityTypes.WOLF), 0.1);

        Player player = holding(helper, Items.CARROT);
        player.setShiftKeyDown(true);
        FamiliarityActions.interact(wolf, player, InteractionHand.MAIN_HAND);

        assertFamiliarity(helper, wolf, 0.15);
        helper.succeed();
    }

    public static void hurtAnimalsHealFromFoodAnyTime(GameTestHelper helper) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        long fedAt = helper.getLevel().getOverworldClockTime();
        Services.DATA.set(cow, BreedingGameTests.traits(helper, cow).with(CARE, BreedingGameTests.traits(helper, cow).get(CARE).fed(0.4, fedAt)));
        cow.setHealth(cow.getMaxHealth() - 4.0F);
        Player player = holding(helper, Items.CARROT);

        FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);

        float expected = cow.getMaxHealth() - 2.5F;
        helper.assertTrue(Math.abs(cow.getHealth() - expected) < 1.0e-4F, "the cow has " + cow.getHealth() + " health, not " + expected);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the hurt cow did not eat");
        assertFamiliarity(helper, cow, 0.4);
        helper.assertTrue(BreedingGameTests.traits(helper, cow).get(CARE).lastFedTick() == fedAt, "healing reset the feed clock");
        helper.succeed();
    }

    public static void horsesHealLikeVanilla(GameTestHelper helper) {
        Animal horse = BreedingGameTests.female(helper, EntityTypes.HORSE);
        horse.setHealth(horse.getMaxHealth() - 5.0F);

        FamiliarityActions.interact(horse, holding(helper, Items.WHEAT), InteractionHand.MAIN_HAND);

        float expected = horse.getMaxHealth() - 3.0F;
        helper.assertTrue(Math.abs(horse.getHealth() - expected) < 1.0e-4F, "the horse has " + horse.getHealth() + " health, not " + expected);
        helper.succeed();
    }

    public static Player holding(GameTestHelper helper, Item item) {
        Player player = GameTestCompat.mockPlayer(helper, GameType.SURVIVAL);
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    static Animal withFamiliarity(GameTestHelper helper, Animal animal, double familiarity) {
        // Farm-raised, so feeding it on isn't held at the wild-caught cap.
        Services.DATA.set(animal, BreedingGameTests.traits(helper, animal).with(CARE, BreedingGameTests.traits(helper, animal).get(CARE).fed(familiarity, -1L).withOrigin(Origin.FARM)));
        return animal;
    }

    static void assertFamiliarity(GameTestHelper helper, Animal animal, double expected) {
        double familiarity = BreedingGameTests.traits(helper, animal).get(CARE).familiarity();
        helper.assertTrue(Math.abs(familiarity - expected) < 1.0e-6, animal.getType() + " familiarity is " + familiarity + ", not " + expected);
    }

    // A pregnancy saved before Stage 4 has no care and carries on as before.
    public static void oldPregnancyLoadsWithoutCare(GameTestHelper helper) {
        Pregnancy saved = Pregnancy.builder(10L, 24_000L, "minecraft:cow", 1.0).motherFamiliarity(0.5).build();
        CompoundTag tag = (CompoundTag) PregnancyCodecs.CODEC.encodeStart(NbtOps.INSTANCE, saved).getOrThrow();
        tag.remove("care");

        Pregnancy loaded = PregnancyCodecs.CODEC.parse(NbtOps.INSTANCE, tag).getOrThrow();

        helper.assertTrue(loaded.care().equals(PregnancyCare.NONE), "an old pregnancy loaded with " + loaded.care());
        helper.assertTrue(loaded.conceivedAt() == 10L && loaded.durationTicks() == 24_000L, "an old pregnancy lost its clock");
        helper.succeed();
    }

    public static void pregnancyCareSavesAndSyncs(GameTestHelper helper) {
        PregnancyCare care = PregnancyCare.NONE.boost(100L, 2.0, 24_000L).progress(24_000L, -0.1).improve(0.25);
        Pregnancy pregnancy = Pregnancy.builder(10L, 24_000L, "minecraft:cow", 1.0).motherFamiliarity(0.5).care(care).build();

        Pregnancy saved = PregnancyCodecs.CODEC.parse(NbtOps.INSTANCE, PregnancyCodecs.CODEC.encodeStart(NbtOps.INSTANCE, pregnancy).getOrThrow()).getOrThrow();
        ByteBuf buffer = Unpooled.buffer();
        PregnancyCodecs.STREAM_CODEC.encode(buffer, pregnancy);
        Pregnancy synced = PregnancyCodecs.STREAM_CODEC.decode(buffer);

        helper.assertTrue(saved.care().equals(care), "saved care came back as " + saved.care());
        helper.assertTrue(synced.care().equals(care), "synced care came back as " + synced.care());
        helper.succeed();
    }

    public static void breedersMashSpeedsAPregnancy(GameTestHelper helper) {
        Animal cow = pregnantCow(helper, 0.5);
        Player player = holding(helper, PregnancyItems.BREEDERS_MASH);
        player.getMainHandItem().setCount(2);
        long now = helper.getLevel().getGameTime();

        InteractionResult first = FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);
        InteractionResult second = FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);

        PregnancyCare care = BreedingGameTests.pregnancy(helper, cow).care();
        helper.assertTrue(first == VersionCompat.SUCCESS_SERVER, "the first mash gave " + first);
        helper.assertTrue(care.boosting(now) && care.boostFactor() == 2.0, "the mash did not boost the pregnancy: " + care);
        helper.assertTrue(second == InteractionResult.CONSUME, "the second mash gave " + second);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the second mash was eaten");
        helper.succeed();
    }

    public static void goldenBranFeedsTheLitter(GameTestHelper helper) {
        Animal cow = pregnantCow(helper, 0.5);

        FamiliarityActions.interact(cow, holding(helper, PregnancyItems.GOLDEN_BRAN), InteractionHand.MAIN_HAND);

        double bonus = BreedingGameTests.pregnancy(helper, cow).care().nutritionBonus();
        helper.assertTrue(Math.abs(bonus - 0.25) < 1.0e-9, "golden bran gave a nutrition bonus of " + bonus);
        helper.succeed();
    }

    public static void superfoodsNeedAPregnantMother(GameTestHelper helper) {
        Animal bull = BreedingGameTests.male(helper, EntityTypes.COW);
        Player player = holding(helper, PregnancyItems.BREEDERS_MASH);

        InteractionResult result = FamiliarityActions.interact(bull, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(result == InteractionResult.CONSUME, "mash for a bull gave " + result);
        helper.assertTrue(player.getMainHandItem().getCount() == 1, "the bull ate the mash");
        helper.succeed();
    }

    // A dry, familiar cow given Dairy Mash has milk for the short window, and it counts as her meal.
    public static void dairyMashStartsMilk(GameTestHelper helper) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        Player player = holding(helper, MilkItems.DAIRY_MASH);

        FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(Items.BOWL), "feeding the dairy mash left " + player.getMainHandItem() + " in hand, not its bowl");
        AnimalTraits traits = BreedingGameTests.traits(helper, cow);
        long now = helper.getLevel().getGameTime();
        helper.assertTrue(traits.get(LACTATION).milkUntil() == now + BarnyardConfig.current().tuning().milkKeepsFlowingTicks(),
                "the dairy mash gave milk until " + traits.get(LACTATION).milkUntil());
        helper.assertTrue(traits.get(CARE).hunger().lastAteDay() == GameDay.of(helper.getLevel().getOverworldClockTime()), "the dairy mash didn't count as eating");
        ProductGameTests.assertMilks(helper, cow, Items.MILK_BUCKET);
        helper.succeed();
    }

    // Any food can start milk: a pack's food file with startsMilk, eaten as an ordinary meal.
    public static void ordinaryFoodCanStartMilk(GameTestHelper helper) {
        Animal cow = withFamiliarity(helper, BreedingGameTests.female(helper, EntityTypes.COW), 0.5);
        List<FoodFile> foods = FoodData.foods();
        try {
            List<FoodFile> withMilk = new ArrayList<>(foods);
            withMilk.add(FoodJson.foodFile("{ \"species\": [\"minecraft:cow\"], \"items\": \"carrot\", \"effects\": { \"startsMilk\": true } }"));
            FoodData.replaceFoods(withMilk);

            FamiliarityActions.interact(cow, holding(helper, Items.CARROT), InteractionHand.MAIN_HAND);
        } finally {
            FoodData.replaceFoods(foods);
        }

        AnimalTraits traits = BreedingGameTests.traits(helper, cow);
        helper.assertTrue(traits.get(LACTATION).hasMilk(helper.getLevel().getGameTime(), BarnyardConfig.current().tuning().milkKeepsFlowingTicks()),
                "a carrot with startsMilk didn't start the cow's milk");
        helper.succeed();
    }

    // What a species makes of an item is remembered (FeedCache), so it must be worked out again once the food files change.
    public static void aKnownAnswerFollowsAFoodFileReload(GameTestHelper helper) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        ItemStack torch = new ItemStack(Items.TORCH);
        List<FoodFile> foods = FoodData.foods();
        helper.assertTrue(FoodData.resolve(cow, torch) == Feed.NOT_FOOD, "a cow eats torches before any pack says so");
        try {
            List<FoodFile> withTorch = new ArrayList<>(foods);
            withTorch.add(FoodJson.foodFile("{ \"species\": [\"minecraft:cow\"], \"items\": \"torch\" }"));
            FoodData.replaceFoods(withTorch);
            helper.assertTrue(FoodData.resolve(cow, torch) instanceof Feed.Eaten, "a food file for torches didn't make a cow eat them");
        } finally {
            FoodData.replaceFoods(foods);
        }
        helper.assertTrue(FoodData.resolve(cow, torch) == Feed.NOT_FOOD, "a cow still eats torches once the food file is gone");
        helper.succeed();
    }

    public static void aKnownAnswerFollowsAConfigChange(GameTestHelper helper) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        ItemStack wheat = new ItemStack(Items.WHEAT);
        BarnyardConfig config = BarnyardConfig.current();
        helper.assertTrue(FoodData.resolve(cow, wheat) instanceof Feed.Eaten, "a cow doesn't eat wheat");
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"exclude\": [\"minecraft:cow\"]}"));
            helper.assertTrue(FoodData.resolve(cow, wheat) == Feed.NOT_FOOD, "an excluded cow's food is still checked by the mod");
        } finally {
            BarnyardConfig.set(config);
        }
        helper.assertTrue(FoodData.resolve(cow, wheat) instanceof Feed.Eaten, "a cow doesn't eat wheat once the config is back");
        helper.succeed();
    }

    public static void dairyMashIsRefusedByAMilkingCow(GameTestHelper helper) {
        Animal cow = ProductGameTests.mother(helper, EntityTypes.COW, 0.5);
        Player player = holding(helper, MilkItems.DAIRY_MASH);

        FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(MilkItems.DAIRY_MASH), "a cow that has milk ate the dairy mash");
        helper.succeed();
    }

    // A familiar bull at 10% gets half his Vigour back. It's no meal: his feeding day and familiarity stay as they were.
    public static void studMashRestoresHalfTheVigour(GameTestHelper helper) {
        Animal bull = withVigourToday(helper, BreedingGameTests.male(helper, EntityTypes.COW), 0.1);
        AnimalTraits before = BreedingGameTests.traits(helper, bull);
        Player player = holding(helper, VigourItems.STUD_MASH);

        FamiliarityActions.interact(bull, player, InteractionHand.MAIN_HAND);

        CourtshipGameTests.assertVigour(helper, bull, 0.6);
        AnimalTraits after = BreedingGameTests.traits(helper, bull);
        helper.assertTrue(after.get(CARE).hunger().lastAteDay() == before.get(CARE).hunger().lastAteDay(), "the stud mash counted as a meal");
        helper.assertTrue(after.get(CARE).familiarity() == before.get(CARE).familiarity(), "the stud mash changed his familiarity to " + after.get(CARE).familiarity());
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the stud mash wasn't eaten");
        helper.succeed();
    }

    public static void studMashDoesNotCountAsAMeal(GameTestHelper helper) {
        Animal bull = BreedingGameTests.male(helper, EntityTypes.COW);
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        Services.DATA.set(bull, BreedingGameTests.traits(helper, bull).with(CARE, BreedingGameTests.traits(helper, bull).get(CARE).withHunger(new Hunger(today, today - 2L, today - 1L)))
                .with(VIGOUR, new Vigour(0.2, today, -1L)));

        FamiliarityActions.interact(bull, holding(helper, VigourItems.STUD_MASH), InteractionHand.MAIN_HAND);

        helper.assertTrue(VigourActions.hungry(bull), "a stud mash saved the bull from a hungry day");
        CourtshipGameTests.assertVigour(helper, bull, 0.7);
        helper.succeed();
    }

    public static void studMashSkipsTheDailyRule(GameTestHelper helper) {
        Animal bull = BreedingGameTests.male(helper, EntityTypes.COW);
        FamiliarityActions.interact(bull, holding(helper, Items.WHEAT), InteractionHand.MAIN_HAND);
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        Services.DATA.set(bull, BreedingGameTests.traits(helper, bull).with(VIGOUR, new Vigour(0.4, today, -1L)));
        Player player = holding(helper, VigourItems.STUD_MASH);

        FamiliarityActions.interact(bull, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().isEmpty(), "a bull fed today turned down the stud mash");
        CourtshipGameTests.assertVigour(helper, bull, 0.9);
        helper.succeed();
    }

    public static void studMashIsRefusedByFemalesAndYoung(GameTestHelper helper) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        Player forCow = holding(helper, VigourItems.STUD_MASH);
        FamiliarityActions.interact(cow, forCow, InteractionHand.MAIN_HAND);
        helper.assertTrue(forCow.getMainHandItem().is(VigourItems.STUD_MASH), "a cow ate the stud mash");

        Animal calf = BreedingGameTests.male(helper, EntityTypes.COW);
        calf.setBaby(true);
        Player forCalf = holding(helper, VigourItems.STUD_MASH);
        FamiliarityActions.interact(calf, forCalf, InteractionHand.MAIN_HAND);
        helper.assertTrue(forCalf.getMainHandItem().is(VigourItems.STUD_MASH), "a calf ate the stud mash");
        helper.succeed();
    }

    public static void studMashTopsOutAtFull(GameTestHelper helper) {
        Animal bull = withVigourToday(helper, BreedingGameTests.male(helper, EntityTypes.COW), 1.0);
        Player player = holding(helper, VigourItems.STUD_MASH);

        FamiliarityActions.interact(bull, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(VigourItems.STUD_MASH), "a bull at full Vigour ate the stud mash");
        CourtshipGameTests.assertVigour(helper, bull, 1.0);
        helper.succeed();
    }

    // Fed yesterday and today, so his Vigour stays where it's put.
    private static Animal withVigourToday(GameTestHelper helper, Animal male, double vigour) {
        long today = GameDay.of(helper.getLevel().getOverworldClockTime());
        Services.DATA.set(male, BreedingGameTests.traits(helper, male).with(CARE, BreedingGameTests.traits(helper, male).get(CARE).withHunger(new Hunger(today, today, -1L))).with(VIGOUR, new Vigour(vigour, today, -1L)));
        return male;
    }

    public static void dairyMashIsRefusedByABull(GameTestHelper helper) {
        Animal bull = BreedingGameTests.male(helper, EntityTypes.COW);
        Player player = holding(helper, MilkItems.DAIRY_MASH);

        FamiliarityActions.interact(bull, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(MilkItems.DAIRY_MASH), "a bull ate the dairy mash");
        helper.assertTrue(!BreedingGameTests.traits(helper, bull).get(LACTATION).hasMilk(helper.getLevel().getGameTime(), 72_000L), "a bull has milk");
        helper.succeed();
    }

    public static void dairyMashNeedsFamiliarity(GameTestHelper helper) {
        Animal cow = withFamiliarity(helper, BreedingGameTests.female(helper, EntityTypes.COW), 0.1);
        Player player = holding(helper, MilkItems.DAIRY_MASH);
        player.setShiftKeyDown(true);

        FamiliarityActions.interact(cow, player, InteractionHand.MAIN_HAND);

        helper.assertTrue(player.getMainHandItem().is(MilkItems.DAIRY_MASH), "an unfamiliar cow ate the dairy mash");
        helper.succeed();
    }

    public static void superfoodRecipesLoad(GameTestHelper helper) {
        for (String name : List.of("breeders_mash", "golden_bran", "dairy_mash")) {
            //? if >=1.21.2 {
            ResourceKey<Recipe<?>> key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
            //?} else
            //Identifier key = Identifier.fromNamespaceAndPath(Constants.MOD_ID, name);
            helper.assertTrue(helper.getLevel().getServer().getRecipeManager().byKey(key).isPresent(), "the " + name + " recipe is missing");
        }
        // Crafted stacks carry the tooltip too, because it is the item's default lore. Dairy Mash writes its effect
        // line itself, from the config.
        for (Item item : List.of(PregnancyItems.BREEDERS_MASH, PregnancyItems.GOLDEN_BRAN, MilkItems.DAIRY_MASH)) {
            int lines = item == MilkItems.DAIRY_MASH ? 1 : 2;
            //? if >=1.20.5 {
            ItemLore lore = new ItemStack(item).get(DataComponents.LORE);
            helper.assertTrue(lore != null && lore.lines().size() == lines, item + " has no tooltip");
            //?} else {
            /*// No lore component before 1.20.5: the item writes its lines into the tooltip (hearthlib.legacy.LoreItem).
            List<Component> tooltip = new ArrayList<>();
            item.appendHoverText(new ItemStack(item), helper.getLevel(), tooltip, TooltipFlag.NORMAL);
            helper.assertTrue(tooltip.size() >= lines, item + " has no tooltip");
            *///?}
        }
        helper.succeed();
    }

    // Each of the mod's recipes is handed out by an advancement, as vanilla's are, so it shows in the recipe book.
    public static void everyRecipeUnlocksInTheRecipeBook(GameTestHelper helper) {
        MinecraftServer server = helper.getLevel().getServer();
        Set<String> unlocked = new HashSet<>();
        //? if >=1.20.5 {
        for (AdvancementHolder advancement : server.getAdvancements().getAllAdvancements()) {
            advancement.value().rewards().recipes().forEach(recipe -> unlocked.add(modId(recipe.toString())));
        }
        //?} else {
        /*for (Advancement advancement : server.getAdvancements().getAllAdvancements()) {
            for (Identifier recipe : advancement.getRewards().getRecipes()) {
                unlocked.add(modId(recipe.toString()));
            }
        }
        *///?}
        int recipes = 0;
        //? if >=1.20.5 {
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            String id = modId(holder.id().toString());
            boolean special = holder.value().isSpecial();
        //?} else {
        /*for (Recipe<?> recipe : server.getRecipeManager().getRecipes()) {
            String id = modId(recipe.getId().toString());
            boolean special = recipe.isSpecial();
        *///?}
            // Special recipes, such as copying a herd book, never show in the recipe book, so nothing unlocks them.
            if (!id.isEmpty() && !special) {
                recipes++;
                helper.assertTrue(unlocked.contains(id), "nothing unlocks the " + id + " recipe");
            }
        }
        helper.assertTrue(recipes >= 12, "only " + recipes + " of the mod's recipes loaded");
        helper.succeed();
    }

    // The mod's id in a recipe key's text: a ResourceKey on 26.3 and a plain id on 1.21.1 print it differently.
    private static String modId(String text) {
        Matcher match = Pattern.compile(Constants.MOD_ID + ":[a-z0-9_/]+").matcher(text);
        return match.find() ? match.group() : "";
    }

    static Animal pregnantCow(GameTestHelper helper, double motherFamiliarity) {
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        Services.DATA.set(cow, PregnancyFeature.PREGNANCY, Pregnancy.builder(helper.getLevel().getGameTime(), 66_000L, "minecraft:cow", 1.0).motherFamiliarity(motherFamiliarity).build());
        return cow;
    }

    // The shipped meat tag already holds vanilla's only meat dish, so a test-only sugar group checks real recipes.
    public static void foodScanReadsRealRecipes(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("barnyard_scan");
            FoodScanRunner.ScanSummary summary = FoodScanRunner.run(
                    helper.getLevel().getServer(),
                    Map.of("barnyard_romance:test_sugar", Set.of("minecraft:sugar")),
                    folder
            );
            // Tag folders still have their plural names on 1.20.1.
            //? if >=1.20.5 {
            Path tag = folder.resolve(FoodScanRunner.PACK).resolve("data/barnyard_romance/tags/item/test_sugar.json");
            //?} else
            //Path tag = folder.resolve(FoodScanRunner.PACK).resolve("data/barnyard_romance/tags/items/test_sugar.json");
            String written = Files.readString(tag);

            helper.assertTrue(summary.recipes() > 1000, "only " + summary.recipes() + " recipes were read");
            helper.assertTrue(written.contains("minecraft:cake") && written.contains("minecraft:pumpkin_pie"), "the scan missed sweet foods: " + written);
            helper.assertTrue(!written.contains("\"minecraft:sugar\""), "the scan wrote sugar itself: " + written);
            helper.assertTrue(!written.contains("minecraft:fermented_spider_eye"), "the scan wrote a non-food: " + written);
            helper.assertTrue(Files.exists(folder.resolve("report.json")), "no report.json");
            helper.assertTrue(Files.exists(folder.resolve(FoodScanRunner.PACK).resolve("pack.mcmeta")), "no pack.mcmeta");
            try (Stream<Path> files = Files.walk(folder)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        } catch (IOException exception) {
            throw GameTestCompat.failure(helper, "the scan could not write: " + exception.getMessage());
        }
        helper.succeed();
    }

    // A tag the last scan wrote and this one has nothing for would go on tagging its items. Files the scan didn't write
    // are the pack maker's, and stay.
    public static void aSecondFoodScanClearsTheFirst(GameTestHelper helper) {
        try {
            Path folder = Files.createTempDirectory("barnyard_scan");
            FoodScanRunner.run(helper.getLevel().getServer(), Map.of("barnyard_romance:test_sugar", Set.of("minecraft:sugar")), folder);
            //? if >=1.20.5 {
            Path tags = folder.resolve(FoodScanRunner.PACK).resolve("data/barnyard_romance/tags/item");
            //?} else
            //Path tags = folder.resolve(FoodScanRunner.PACK).resolve("data/barnyard_romance/tags/items");
            helper.assertTrue(Files.exists(tags.resolve("test_sugar.json")), "the first scan wrote no tag");
            Path own = Files.writeString(tags.resolve("my_own.json"), "{\"values\": []}");

            FoodScanRunner.run(helper.getLevel().getServer(), Map.of("barnyard_romance:test_wheat", Set.of("minecraft:wheat")), folder);

            helper.assertTrue(!Files.exists(tags.resolve("test_sugar.json")), "the first scan's tag is still there");
            helper.assertTrue(Files.exists(tags.resolve("test_wheat.json")), "the second scan wrote no tag");
            helper.assertTrue(Files.exists(own), "the scan deleted a file it didn't write");
            try (Stream<Path> files = Files.walk(folder)) {
                for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        } catch (IOException exception) {
            throw GameTestCompat.failure(helper, "the scan could not write: " + exception.getMessage());
        }
        helper.succeed();
    }

    public static void ourCreativeTabHoldsEveryItem(GameTestHelper helper) {
        //? if >=1.21.2 {
        CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.getValue(BarnyardTab.ID);
        //?} else
        //CreativeModeTab tab = BuiltInRegistries.CREATIVE_MODE_TAB.get(BarnyardTab.ID);
        helper.assertTrue(tab != null, "the Barnyard Romance tab is not registered");
        //? if >=1.20.5 {
        tab.buildContents(new CreativeModeTab.ItemDisplayParameters(helper.getLevel().enabledFeatures(), true, helper.getLevel().registryAccess()));
        for (Item item : List.of(HerdItems.HERD_BOOK, PregnancyItems.BREEDERS_MASH, PregnancyItems.GOLDEN_BRAN)) {
            helper.assertTrue(tab.getDisplayItems().stream().anyMatch(stack -> stack.is(item)), item + " is not in the Barnyard Romance tab");
        }
        //?} else {
        /*// Forge 1.20.1 fills a creative tab through a client-only hook, so a server can't build one: this checks what the
        // tab is given to show instead.
        for (Item item : List.of(HerdItems.HERD_BOOK, PregnancyItems.BREEDERS_MASH, PregnancyItems.GOLDEN_BRAN)) {
            helper.assertTrue(BarnyardTab.contents().stream().anyMatch(stack -> stack.is(item)), item + " is not in the Barnyard Romance tab");
        }
        *///?}
        // The sticks follow the herdSticks option. Both settings are given here, so the global config stays alone.
        helper.assertTrue(HerdStick.tabStacks(true).stream().anyMatch(stack -> stack.is(HerdItems.HERD_STICK)), "the tab has no sticks with herdSticks on");
        helper.assertTrue(HerdStick.tabStacks(false).stream().noneMatch(stack -> stack.is(HerdItems.HERD_STICK)), "the tab has sticks with herdSticks off");
        helper.assertTrue(BarnyardTab.contents().stream().anyMatch(stack -> stack.is(HerdItems.HERD_BOOK)), "the tab lost the herd book");
        // The tab asks herd for its sticks each time it is filled, so they follow the config loaded now.
        helper.assertTrue(BarnyardTab.contents().stream().anyMatch(stack -> stack.is(HerdItems.HERD_STICK)) == BarnyardConfig.current().herdSticks(),
                "the tab's sticks don't follow the loaded herdSticks");
        com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> on = new com.mojang.brigadier.CommandDispatcher<>();
        com.mojang.brigadier.CommandDispatcher<net.minecraft.commands.CommandSourceStack> off = new com.mojang.brigadier.CommandDispatcher<>();
        BarnyardCommands.register(on, true);
        BarnyardCommands.register(off, false);
        for (String literal : List.of("familiarity", "pregnancy")) {
            helper.assertTrue(on.getRoot().getChild("barnyard").getChild(literal) != null, "/barnyard " + literal + " is missing with herdSticks on");
            helper.assertTrue(off.getRoot().getChild("barnyard").getChild(literal) == null, "/barnyard " + literal + " exists with herdSticks off");
        }
        helper.assertTrue(off.getRoot().getChild("barnyard").getChild("foods") != null, "/barnyard foods went with the sticks");
        helper.succeed();
    }

    //? if <1.21.2 {
    /*// 1.21.1 has no shared eating sound, so VersionCompat picks the sound each animal makes when vanilla feeds it.
    public static void fedAnimalsMakeTheirEatingSound(GameTestHelper helper) {
        ItemStack food = new ItemStack(Items.WHEAT);
        Animal cat = BreedingGameTests.female(helper, EntityTypes.CAT);
        Animal fox = BreedingGameTests.male(helper, EntityTypes.FOX);
        Animal cow = BreedingGameTests.female(helper, EntityTypes.COW);
        helper.assertTrue(VersionCompat.eatingSound(cat, food) == net.minecraft.sounds.SoundEvents.CAT_EAT, "a cat ate silently");
        helper.assertTrue(VersionCompat.eatingSound(fox, food) == net.minecraft.sounds.SoundEvents.FOX_EAT, "a fox ate silently");
        helper.assertTrue(VersionCompat.eatingSound(cow, food) == null, "a cow made an eating sound vanilla doesn't give it");
        helper.succeed();
    }
    *///?}
}
