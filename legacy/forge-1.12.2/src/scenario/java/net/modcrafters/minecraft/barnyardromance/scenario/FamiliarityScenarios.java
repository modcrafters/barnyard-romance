package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.ai.EntityAIAvoidEntity;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.ForgeEventFactory;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityActions;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.FoodTempt;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.familiarity.Origin;
import net.modcrafters.minecraft.barnyardromance.familiarity.WildCaught;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Familiarity on 1.12.2: the newer versions' CareGameTests and FoodGameTests, where they apply, played through real
// right clicks so the event hooks are tested with the rules.
public final class FamiliarityScenarios {
    private static final double EPSILON = 1.0e-9;

    private FamiliarityScenarios() {
    }

    @Scenario
    public static void hungryCowLosesFivePercentADay(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.8);
        AnimalStore.set(cow, traits(helper, cow).with(CARE, care(helper, cow).withHunger(new Hunger(9L, 9L, -1L))));
        FamiliarityCare.settle(cow, clock(10L));
        FamiliarityCare.settle(cow, clock(13L));
        assertFamiliarity(helper, cow, 0.65);
        helper.succeed();
    }

    @Scenario
    public static void feedingMarksTheDayEaten(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.4);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(Items.WHEAT, 2));

        long today = GameDay.of(helper.world().getWorldTime());
        helper.checkEquals(today, care(helper, cow).hunger().lastAteDay(), "the day the cow last ate");
        assertFamiliarity(helper, cow, 0.6);
        helper.checkEquals(1, player.getHeldItemMainhand().getCount(), "wheat left after one meal");
        helper.succeed();
    }

    @Scenario
    public static void aCowFedTodayWaitsUntilTomorrow(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.4);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(Items.WHEAT, 2));
        helper.rightClick(player, cow, player.getHeldItemMainhand());
        assertFamiliarity(helper, cow, 0.6);
        helper.checkEquals(1, player.getHeldItemMainhand().getCount(), "wheat left after a second try the same day");
        helper.succeed();
    }

    @Scenario
    public static void anUnfamiliarCowShiesUnlessYouSneak(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.0);
        EntityPlayer walking = helper.player();
        helper.rightClick(walking, cow, new ItemStack(Items.WHEAT));
        assertFamiliarity(helper, cow, 0.0);
        helper.checkEquals(1, walking.getHeldItemMainhand().getCount(), "wheat left after scaring the cow");

        EntityPlayer sneaking = helper.player();
        sneaking.setSneaking(true);
        helper.rightClick(sneaking, cow, new ItemStack(Items.WHEAT));
        assertFamiliarity(helper, cow, 0.2);
        helper.check(sneaking.getHeldItemMainhand().isEmpty(), "the sneaking player's wheat was eaten");
        helper.succeed();
    }

    @Scenario
    public static void grazersRefuseMeat(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.4);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(Items.BEEF));
        assertFamiliarity(helper, cow, 0.4);
        helper.checkEquals(1, player.getHeldItemMainhand().getCount(), "beef left after a cow turned it down");
        helper.succeed();
    }

    // A carrot is no cow food in vanilla 1.12.2: the grazer diet names #c:foods/vegetable, which the tag table fills.
    @Scenario
    public static void dietFoodFeeds(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.4);
        helper.rightClick(helper.player(), cow, new ItemStack(Items.CARROT));
        assertFamiliarity(helper, cow, 0.6);
        EntityPig pig = withFamiliarity(helper, helper.spawn(EntityPig.class, 2.5, 2.5), 0.4);
        helper.rightClick(helper.player(), pig, new ItemStack(Items.APPLE));
        assertFamiliarity(helper, pig, 0.6);
        helper.succeed();
    }

    @Scenario
    public static void familiarityPutsAnAdultInLove(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, BreedingScenarios.withSex(helper, helper.spawn(EntityCow.class, 4.5, 4.5), Sex.FEMALE), 0.4);
        helper.rightClick(helper.player(), cow, new ItemStack(Items.WHEAT));
        helper.check(cow.isInLove(), "a familiar cow fed wheat isn't in love");
        helper.succeed();
    }

    @Scenario
    public static void wildAdultCowStopsAtFortyPercent(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        feedOnDays(helper, cow, new ItemStack(Items.WHEAT), 3);
        assertFamiliarity(helper, cow, 0.4);
        helper.checkEquals(Origin.WILD, care(helper, cow).origin(), "the cow's origin");
        helper.succeed();
    }

    @Scenario
    public static void calfFedWhileYoungPassesForty(ScenarioHelper helper) {
        EntityCow calf = helper.spawn(EntityCow.class, 4.5, 4.5);
        calf.setGrowingAge(-24000);
        feedOnDays(helper, calf, new ItemStack(Items.WHEAT), 3);
        assertFamiliarity(helper, calf, 0.6);
        helper.checkEquals(Origin.FARM, care(helper, calf).origin(), "the calf's origin");
        helper.succeed();
    }

    @Scenario
    public static void familiarityTamesAWolf(ScenarioHelper helper) {
        EntityWolf wolf = withFamiliarity(helper, helper.spawn(EntityWolf.class, 4.5, 4.5), 0.2);
        EntityPlayer player = helper.player();
        player.setSneaking(true);
        helper.rightClick(player, wolf, new ItemStack(Items.BEEF));
        helper.check(wolf.isTamed(), "a wolf fed past the threshold isn't tamed");
        helper.checkEquals(player.getUniqueID(), wolf.getOwnerId(), "the wolf's owner");
        helper.check(wolf.getAISit().isSitting, "a newly tamed wolf isn't sitting");
        helper.succeed();
    }

    @Scenario
    public static void bonesDoNotTameATrackedWolf(ScenarioHelper helper) {
        EntityWolf wolf = helper.spawn(EntityWolf.class, 4.5, 4.5);
        EntityPlayer player = helper.player();
        for (int i = 0; i < 20; i++) {
            helper.rightClick(player, wolf, new ItemStack(Items.BONE));
        }
        helper.check(!wolf.isTamed(), "bones tamed a tracked wolf");
        helper.succeed();
    }

    @Scenario
    public static void grumpyWolfIgnoresSit(ScenarioHelper helper) {
        EntityPlayer owner = helper.playerInWorld();
        EntityWolf wolf = tamedWolf(helper, owner, 0.1);
        wolf.getAISit().setSitting(false);
        helper.rightClick(owner, wolf, ItemStack.EMPTY);
        helper.check(!wolf.getAISit().isSitting, "a grumpy wolf sat when told to");

        withFamiliarity(helper, wolf, 0.6);
        helper.rightClick(owner, wolf, ItemStack.EMPTY);
        helper.check(wolf.getAISit().isSitting, "a content wolf didn't sit when told to");
        helper.succeed();
    }

    @Scenario
    public static void wolfStandsUpWhenGrumpy(ScenarioHelper helper) {
        EntityPlayer owner = helper.player();
        EntityWolf wolf = tamedWolf(helper, owner, 0.32);
        AnimalStore.set(wolf, traits(helper, wolf).with(CARE, care(helper, wolf).withHunger(new Hunger(9L, 9L, -1L))));
        wolf.getAISit().setSitting(true);
        wolf.setSitting(true);
        FamiliarityCare.settle(wolf, clock(10L));
        FamiliarityCare.settle(wolf, clock(12L));
        helper.check(FamiliarityCare.grumpy(wolf), "a wolf at " + care(helper, wolf).familiarity() + " isn't grumpy");
        helper.check(!wolf.getAISit().isSitting && !wolf.isSitting(), "a wolf that turned grumpy kept sitting");
        helper.succeed();
    }

    @Scenario
    public static void grumpyHorseRefusesRider(ScenarioHelper helper) {
        EntityPlayer owner = helper.playerInWorld();
        EntityHorse horse = withFamiliarity(helper, helper.spawn(EntityHorse.class, 4.5, 4.5), 0.1);
        horse.setTamedBy(owner);
        helper.rightClick(owner, horse, ItemStack.EMPTY);
        helper.check(!horse.isBeingRidden(), "a grumpy horse let its owner on");

        withFamiliarity(helper, horse, 0.6);
        helper.rightClick(owner, horse, ItemStack.EMPTY);
        helper.check(horse.isBeingRidden(), "a content horse wouldn't take its owner");
        owner.dismountRidingEntity();
        helper.succeed();
    }

    @Scenario
    public static void horseTamedByRidingGetsCappedGrace(ScenarioHelper helper) {
        EntityPlayer owner = helper.player();
        EntityHorse horse = helper.spawn(EntityHorse.class, 4.5, 4.5);
        helper.check(!ForgeEventFactory.onAnimalTame(horse, owner), "something cancelled the taming");
        double grace = WildCaught.tamingGrace(WildCaught.tamingGrace(BarnyardConfig.current().tuning()), Origin.UNKNOWN, true,
                BarnyardConfig.current().tuning());
        assertFamiliarity(helper, horse, grace);
        helper.checkEquals(Origin.WILD, care(helper, horse).origin(), "a horse tamed grown's origin");
        helper.succeed();
    }

    @Scenario
    public static void unfamiliarCowKeepsItsMilk(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.1);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(Items.BUCKET));
        helper.checkEquals(Items.BUCKET, player.getHeldItemMainhand().getItem(), "what an unfamiliar cow left in the bucket");
        helper.succeed();
    }

    // A mother in milk: only those give any.
    @Scenario
    public static void milkingCostsFamiliarity(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, MilkScenarios.mother(helper, EntityCow.class, 0.5), 0.8);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(Items.BUCKET));
        helper.checkEquals(Items.MILK_BUCKET, player.getHeldItemMainhand().getItem(), "what a familiar cow gave");
        assertFamiliarity(helper, cow, 0.8 - BarnyardConfig.current().tuning().familiarityMilkingCost());
        helper.succeed();
    }

    @Scenario
    public static void refusedMilkingSpendsTheDay(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.4);
        long today = GameDay.of(helper.world().getWorldTime());
        FamiliarityState care = care(helper, cow);
        AnimalStore.set(cow, traits(helper, cow).with(CARE, care.withRefusals(care.refusals().with(Refusable.MILKING, today))));
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(Items.BUCKET));
        helper.checkEquals(Items.BUCKET, player.getHeldItemMainhand().getItem(), "what a cow that refused today gave");
        assertFamiliarity(helper, cow, 0.4);
        helper.succeed();
    }

    @Scenario
    public static void shearingCostsFamiliarity(ScenarioHelper helper) {
        EntitySheep sheep = withFamiliarity(helper, helper.spawn(EntitySheep.class, 4.5, 4.5), 0.8);
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        helper.check(sheep.getSheared(), "a familiar sheep wasn't sheared");
        assertFamiliarity(helper, sheep, 0.8 - BarnyardConfig.current().tuning().familiarityShearingCost());
        helper.succeed();
    }

    @Scenario
    public static void unfamiliarSheepKeepsItsWool(ScenarioHelper helper) {
        EntitySheep sheep = withFamiliarity(helper, helper.spawn(EntitySheep.class, 4.5, 4.5), 0.1);
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        helper.check(!sheep.getSheared(), "an unfamiliar sheep was sheared");
        helper.succeed();
    }

    @Scenario
    public static void unfamiliarAnimalRunsFromPlayers(ScenarioHelper helper) {
        EntityOcelot ocelot = withFamiliarity(helper, helper.spawn(EntityOcelot.class, 4.5, 4.5), 0.1);
        EntityAIAvoidEntity<?> avoid = avoidsPlayers(helper, ocelot);
        FakePlayer walkingWithFood = helper.player();
        walkingWithFood.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(Items.FISH));
        FakePlayer sneakingWithFood = helper.player();
        sneakingWithFood.setSneaking(true);
        sneakingWithFood.setHeldItem(net.minecraft.util.EnumHand.MAIN_HAND, new ItemStack(Items.FISH));
        helper.check(fears(avoid, walkingWithFood), "an unfamiliar ocelot stayed for a player walking up with fish");
        helper.check(!fears(avoid, sneakingWithFood), "an unfamiliar ocelot ran from a player sneaking up with fish");

        withFamiliarity(helper, ocelot, 0.6);
        helper.check(!fears(avoid, walkingWithFood), "a familiar ocelot ran from a player");
        helper.succeed();
    }

    // Tracked animals only care about food while familiar and not yet fed today.
    @Scenario
    public static void aFamiliarCowIsTemptedByItsDiet(ScenarioHelper helper) {
        EntityCow cow = withFamiliarity(helper, helper.spawn(EntityCow.class, 4.5, 4.5), 0.6);
        FoodTempt tempt = tempt(helper, cow);
        helper.check(tempt.isTempting(new ItemStack(Items.CARROT)), "a familiar cow wasn't tempted by a carrot");
        helper.check(tempt.isTempting(new ItemStack(Items.WHEAT)), "a familiar cow wasn't tempted by wheat");
        helper.check(!tempt.isTempting(new ItemStack(Items.BEEF)), "a cow was tempted by beef");
        helper.rightClick(helper.player(), cow, new ItemStack(Items.WHEAT));
        helper.check(FamiliarityActions.ignoresFood(cow), "a cow fed today still wants food");
        helper.succeed();
    }

    @Scenario
    public static void horsesAreTemptedByTheirFood(ScenarioHelper helper) {
        EntityHorse horse = withFamiliarity(helper, helper.spawn(EntityHorse.class, 4.5, 4.5), 0.6);
        helper.check(tempt(helper, horse).isTempting(new ItemStack(Items.APPLE)), "a familiar horse wasn't tempted by an apple");
        helper.succeed();
    }

    static <T extends EntityAnimal> T withFamiliarity(ScenarioHelper helper, T animal, double familiarity) {
        long today = GameDay.of(helper.world().getWorldTime());
        AnimalTraits traits = TraitScenarios.traits(helper, animal);
        FamiliarityState care = traits.get(CARE).fed(familiarity, -1L).withOrigin(Origin.FARM).withHunger(new Hunger(today, today - 1L, -1L));
        AnimalStore.set(animal, traits.with(CARE, care));
        return animal;
    }

    static FamiliarityState care(ScenarioHelper helper, EntityAnimal animal) {
        return traits(helper, animal).get(CARE);
    }

    static AnimalTraits traits(ScenarioHelper helper, EntityAnimal animal) {
        return TraitScenarios.traits(helper, animal);
    }

    static void assertFamiliarity(ScenarioHelper helper, EntityAnimal animal, double expected) {
        double actual = care(helper, animal).familiarity();
        helper.check(Math.abs(actual - expected) < EPSILON, animal.getName() + "'s familiarity is " + actual + ", not " + expected);
    }

    static long clock(long day) {
        return day * GameDay.TICKS;
    }

    // Fed by a sneaking player at noon on each of days days, starting tomorrow.
    static void feedOnDays(ScenarioHelper helper, EntityAnimal animal, ItemStack food, int days) {
        long today = GameDay.of(helper.world().getWorldTime());
        EntityPlayer player = helper.player();
        player.setSneaking(true);
        for (int day = 1; day <= days; day++) {
            helper.setClock(clock(today + day) + 6000L);
            helper.rightClick(player, animal, food.copy());
        }
    }

    private static EntityWolf tamedWolf(ScenarioHelper helper, EntityPlayer owner, double familiarity) {
        EntityWolf wolf = helper.spawn(EntityWolf.class, 4.5, 4.5);
        wolf.setTamedBy(owner);
        return withFamiliarity(helper, wolf, familiarity);
    }

    private static EntityAIAvoidEntity<?> avoidsPlayers(ScenarioHelper helper, EntityAnimal animal) {
        for (EntityAITasks.EntityAITaskEntry entry : animal.tasks.taskEntries) {
            if (entry.action instanceof EntityAIAvoidEntity && ((EntityAIAvoidEntity<?>) entry.action).classToAvoid == EntityPlayer.class) {
                return (EntityAIAvoidEntity<?>) entry.action;
            }
        }
        throw new AssertionError(animal.getName() + " doesn't avoid players");
    }

    @SuppressWarnings("unchecked")
    private static boolean fears(EntityAIAvoidEntity<?> avoid, EntityPlayer player) {
        return ((com.google.common.base.Predicate<net.minecraft.entity.Entity>) (com.google.common.base.Predicate<?>) avoid.avoidTargetSelector).apply(player);
    }

    private static FoodTempt tempt(ScenarioHelper helper, EntityAnimal animal) {
        for (EntityAITasks.EntityAITaskEntry entry : animal.tasks.taskEntries) {
            if (entry.action instanceof FoodTempt) {
                return (FoodTempt) entry.action;
            }
        }
        throw new AssertionError(animal.getName() + " has no tempt task");
    }
}
