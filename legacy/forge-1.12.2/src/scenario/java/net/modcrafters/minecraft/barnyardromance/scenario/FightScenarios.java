package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.herd.DeathCause;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdRecord;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;
import net.modcrafters.minecraft.barnyardromance.rivalry.Fights;
import net.modcrafters.minecraft.barnyardromance.rivalry.RivalRolls;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.CourtshipScenarios.assertFather;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// Males fighting on 1.12.2, under the newer versions' FightGameTests names: over a female in love, to the death, and
// what stops a fight. Most start the fight by hand, since whether rivals fight over her is a roll; those that need the
// roll call Courtship.court with one. Paths can't be found on the tick animals appear, so courting waits a few ticks,
// and a female is put in love just as she's courted: on 1.12.2 a female in love is courted on her next tick, with
// rolls of her own. 1.12.2 has no goats, so goatsFightToTheEnd has no scenario.
public final class FightScenarios {
    // Paths can't be found on the tick animals appear, nor while a new chicken is still fluttering down.
    private static final int SETTLE_TICKS = 40;

    private FightScenarios() {
    }

    // The cows are fed like the bulls: a familiar animal that hasn't eaten loses health at midnight, the clock may pass
    // one during the fight, and a hurt animal falls out of love.
    @Scenario(timeoutTicks = 1200)
    public static void twoBullsFightOverACowUntilOneDies(ScenarioHelper helper) {
        EntityCow cow = fed(female(helper, EntityCow.class));
        EntityCow first = bull(helper, 5, 4, 1.0);
        EntityCow second = bull(helper, 5, 6, 1.0);
        courtWithAFight(helper, cow, first, second);
        helper.runAfter(700, () -> helper.check(cow.isInLove() || AnimalStore.pregnancy(cow).isPresent(),
                "the cow's love ran out while the bulls fought"));

        helper.succeedWhen(() -> {
            helper.check(first.isEntityAlive() != second.isEntityAlive(), "the bulls are " + first.isEntityAlive() + " and " + second.isEntityAlive());
            assertFather(helper, cow, first.isEntityAlive() ? first : second);
        });
    }

    // The bulls wander while they settle, so which two are closest is read off where they stand when she's courted, not
    // where they were put.
    @Scenario(timeoutTicks = 400)
    public static void aThirdBullMatesWhileTwoFight(ScenarioHelper helper) {
        EntityCow cow = fed(female(helper, EntityCow.class));
        List<EntityCow> closestFirst = new ArrayList<>(Arrays.asList(bull(helper, 4, 5, 1.0), bull(helper, 5, 5, 1.0), bull(helper, 7, 7, 1.0)));

        helper.runAfter(SETTLE_TICKS, () -> {
            closestFirst.sort(Comparator.comparingDouble(bull -> bull.getDistanceSq(cow)));
            cow.setInLove(null);
            Courtship.court(cow, 0.0);
            helper.check(Fights.fighting(closestFirst.get(0)) && Fights.fighting(closestFirst.get(1)) && !Fights.fighting(closestFirst.get(2)),
                    "the two closest bulls didn't start fighting, or the third did: " + distances(closestFirst, cow));
        });
        helper.succeedWhen(() -> {
            helper.check(Fights.fighting(closestFirst.get(0)) || !closestFirst.get(0).isEntityAlive() || !closestFirst.get(1).isEntityAlive(),
                    "the two closer bulls aren't fighting");
            assertFather(helper, cow, closestFirst.get(2));
        });
    }

    // Walked closest first, two at a time: both pairs fight, and nobody is left over to mate with her yet.
    @Scenario
    public static void fourBullsFightInTwoPairs(ScenarioHelper helper) {
        EntityCow cow = fed(female(helper, EntityCow.class));
        List<EntityCow> bulls = Arrays.asList(bull(helper, 4, 4, 1.0), bull(helper, 5, 4, 1.0), bull(helper, 6, 6, 1.0), bull(helper, 7, 7, 1.0));

        helper.runAfter(SETTLE_TICKS, () -> {
            cow.setInLove(null);
            Courtship.court(cow, 0.0);
            for (EntityCow bull : bulls) {
                helper.check(Fights.fighting(bull), "a bull isn't fighting");
                helper.check(!Courtship.chosen(cow, bull), "a bull was chosen while all four fight");
            }
            helper.succeed();
        });
    }

    @Scenario(timeoutTicks = 1200)
    public static void theBiggerBullWins(ScenarioHelper helper) {
        EntityCow big = bull(helper, 3, 4, 1.3);
        EntityCow small = bull(helper, 5, 4, 0.7);
        Fights.start(big, small, null);

        helper.succeedWhen(() -> helper.check(big.isEntityAlive() && !small.isEntityAlive(),
                "big alive " + big.isEntityAlive() + ", small alive " + small.isEntityAlive()));
    }

    @Scenario
    public static void foodInHandStopsAFightBetweenFamiliarBulls(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow second = bull(helper, 5, 4, 1.0);
        Fights.start(first, second, null);
        playerWith(helper, Items.WHEAT);

        helper.succeedWhen(() -> {
            helper.check(!Fights.fighting(first) && !Fights.fighting(second), "the bulls are still fighting");
            helper.check(first.isEntityAlive() && second.isEntityAlive(), "a bull died");
            helper.check(Fights.inTruce(first, second, helper.world().getTotalWorldTime()), "the bulls have no truce");
        });
    }

    // You've just fed her, so you're standing by with wheat in hand: it only stops them once you put it away and take it
    // out again, or walk off and come back.
    @Scenario(timeoutTicks = 200)
    public static void foodAlreadyInHandDoesNotStopAFight(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow second = bull(helper, 5, 4, 1.0);
        EntityPlayer player = playerWith(helper, Items.WHEAT);
        Fights.start(first, second, null);
        boolean[] takenOutAgain = {false};

        helper.runAfter(60, () -> {
            helper.check(Fights.fighting(first) && Fights.fighting(second), "food already in hand stopped the fight");
            player.setHeldItem(EnumHand.MAIN_HAND, ItemStack.EMPTY);
            helper.runAfter(20, () -> {
                player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(Items.WHEAT));
                takenOutAgain[0] = true;
            });
        });
        helper.succeedWhen(() -> {
            helper.check(takenOutAgain[0], "the wheat hasn't been taken out again yet");
            helper.check(!Fights.fighting(first) && !Fights.fighting(second), "taking the wheat out again didn't stop them");
            helper.check(first.isEntityAlive() && second.isEntityAlive(), "a bull died");
        });
    }

    @Scenario(timeoutTicks = 1200)
    public static void foodDoesNotStopAWildFight(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow wild = wild(helper, bull(helper, 5, 4, 1.0), 0.1);
        Fights.start(first, wild, null);
        playerWith(helper, Items.WHEAT);

        helper.succeedWhen(() -> helper.check(first.isEntityAlive() != wild.isEntityAlive(), "both bulls are " + first.isEntityAlive()));
    }

    @Scenario(timeoutTicks = 200)
    public static void aFightEndsWhenARivalIsRemoved(ScenarioHelper helper) {
        EntityCow cow = fed(female(helper, EntityCow.class));
        EntityCow first = bull(helper, 5, 4, 1.0);
        EntityCow second = bull(helper, 5, 6, 1.0);
        courtWithAFight(helper, cow, first, second);
        helper.runAfter(SETTLE_TICKS + 20, second::setDead);

        helper.runAfter(SETTLE_TICKS + 60, () -> {
            helper.check(!Fights.fighting(first), "the bull still fights a rival who is gone");
            int love = cow.inLove;
            helper.runAfter(5, () -> {
                helper.check(cow.inLove < love || AnimalStore.pregnancy(cow).isPresent(), "the cow's love is still held");
                helper.succeed();
            });
        });
    }

    // Two bulls unloaded together never see each other go. Loaded again, they've forgotten the fight.
    @Scenario
    public static void aFightDoesNotOutlastAnUnload(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow second = bull(helper, 5, 4, 1.0);
        Fights.start(first, second, null);

        NBTTagCompound firstSaved = new NBTTagCompound();
        NBTTagCompound secondSaved = new NBTTagCompound();
        helper.check(first.writeToNBTAtomically(firstSaved) && second.writeToNBTAtomically(secondSaved), "the bulls didn't save");
        helper.world().removeEntityDangerously(first);
        helper.world().removeEntityDangerously(second);
        EntityCow firstBack = (EntityCow) EntityList.createEntityFromNBT(firstSaved, helper.world());
        EntityCow secondBack = (EntityCow) EntityList.createEntityFromNBT(secondSaved, helper.world());
        helper.check(helper.world().spawnEntity(firstBack) && helper.world().spawnEntity(secondBack), "the world refused a loaded bull");

        helper.check(!Fights.fighting(firstBack) && !Fights.fighting(secondBack), "the bulls came back still fighting");
        helper.succeed();
    }

    @Scenario(timeoutTicks = 1200)
    public static void bystandersAreNotHurt(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow second = bull(helper, 5, 4, 1.0);
        // Fed like the bulls: a familiar animal that hasn't eaten loses health at midnight, and the clock may pass one
        // during the fight.
        EntitySheep sheep = fed(female(helper, EntitySheep.class));
        Fights.start(first, second, null);

        helper.succeedWhen(() -> {
            helper.check(first.isEntityAlive() != second.isEntityAlive(), "the fight isn't over");
            helper.check(sheep.getHealth() == sheep.getMaxHealth(), "the sheep was hurt");
        });
    }

    @Scenario
    public static void petsNeverFight(ScenarioHelper helper) {
        EntityPlayer owner = helper.playerInWorld();
        BlockPos at = helper.pos(4, 0, 6);
        owner.setPosition(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        EntityWolf female = tame(female(helper, EntityWolf.class), owner);
        EntityWolf near = tame(male(helper, EntityWolf.class, 5, 4, 1.0), owner);
        EntityWolf far = tame(male(helper, EntityWolf.class, 6, 6, 1.0), owner);

        helper.runAfter(SETTLE_TICKS, () -> {
            EntityWolf closer = near.getDistanceSq(female) <= far.getDistanceSq(female) ? near : far;
            female.setInLove(null);
            Courtship.court(female, 0.0);
            helper.check(!Fights.fighting(near) && !Fights.fighting(far), "wolves fought over a female");
            helper.check(Courtship.chosen(female, closer), "the closer wolf wasn't chosen");
            helper.succeed();
        });
    }

    @Scenario(timeoutTicks = 1200)
    public static void aRivalDeathIsNotedInTheHerdBook(ScenarioHelper helper) {
        EntityCow big = bull(helper, 3, 4, 1.3);
        EntityCow small = bull(helper, 5, 4, 0.7);
        // The book keeps a dead animal only while a living member descends from it.
        ItemStack book = new ItemStack(HerdContent.HERD_BOOK);
        EntityCow calf = helper.spawn(EntityCow.class, 2.5, 2.5);
        calf.setGrowingAge(-24000);
        AnimalStore.set(calf, AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.fed(1.0, -1L))
                .withLineage(new Lineage(null, small.getUniqueID())));
        HerdBooks.register(book, small);
        HerdBooks.register(book, calf);
        Fights.start(big, small, null);

        helper.succeedWhen(() -> {
            HerdRecord record = HerdBookData.get(helper.world()).record(small.getUniqueID());
            helper.check(record != null && !record.alive(), "the small bull's record is " + record);
            helper.checkEquals(DeathCause.RIVAL, record.cause(), "what the small bull died of");
        });
    }

    // Unfed and wild, with no hen in sight: roosters fight anyway.
    @Scenario(timeoutTicks = 1200)
    public static void roostersFightWithoutAHen(ScenarioHelper helper) {
        EntityChicken first = wild(helper, male(helper, EntityChicken.class, 3, 4, 1.0), 0.0);
        EntityChicken second = wild(helper, male(helper, EntityChicken.class, 5, 4, 1.0), 0.0);
        rollAfterSettling(helper, first, second, 0.0, true);

        helper.succeedWhen(() -> helper.check(first.isEntityAlive() != second.isEntityAlive(), "both roosters are " + first.isEntityAlive()
                + ": fighting " + Fights.fighting(first) + "/" + Fights.fighting(second) + String.format(Locale.ROOT, " %.1f blocks apart",
                first.getDistance(second)) + ", health " + first.getHealth() + "/" + second.getHealth()));
    }

    @Scenario
    public static void familiarBullsNeverFightAtRandom(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow second = bull(helper, 5, 4, 1.0);
        rollAfterSettling(helper, first, second, 0.0, false);
    }

    @Scenario
    public static void aWildAndAFamiliarBullNeverFightAtRandom(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow wild = wild(helper, bull(helper, 5, 4, 1.0), 0.1);
        rollAfterSettling(helper, first, wild, 0.0, false);
    }

    @Scenario
    public static void twoWildBullsFightAtRandom(ScenarioHelper helper) {
        EntityCow first = wild(helper, bull(helper, 3, 4, 1.0), 0.1);
        EntityCow second = wild(helper, bull(helper, 5, 4, 1.0), 0.1);
        rollAfterSettling(helper, first, second, 0.0, true);

        helper.succeedWhen(() -> helper.check(Fights.fighting(first) || !first.isEntityAlive() || !second.isEntityAlive(), "the wild bulls never fought"));
    }

    // A roll that comes up "no fight" still uses the day: the male isn't due again until tomorrow.
    // Familiar bulls never fight at random, so no roll of their own can get in the way.
    @Scenario
    public static void aMaleRollsOnceADay(ScenarioHelper helper) {
        EntityCow first = bull(helper, 3, 4, 1.0);
        EntityCow second = bull(helper, 5, 4, 1.0);
        helper.runAfter(SETTLE_TICKS, () -> {
            EntityCow roller = first.getUniqueID().compareTo(second.getUniqueID()) < 0 ? first : second;
            long clock = WorldClock.overworld(helper.world());
            RivalRolls.roll(roller, 1.0);
            helper.check(!Fights.fighting(roller), "a roll of 1.0 started a fight");
            helper.checkEquals(GameDay.of(clock), traits(helper, roller).get(VIGOUR).rollDay(), "the day the roll was recorded for");
            helper.check(!RivalRolls.due(roller, clock + 23_000L - GameDay.ticksSinceMidnight(clock)), "the bull is due again the same day");
            helper.succeed();
        });
    }

    // ---- Helpers ------------------------------------------------------------------------------------------------

    // The male with the smaller UUID rolls for the pair, so a pair rolls once. The roll is passed in so the outcome is
    // certain; a pair that may fight does at 0.0.
    private static void rollAfterSettling(ScenarioHelper helper, EntityAnimal first, EntityAnimal second, double roll, boolean fight) {
        helper.runAfter(SETTLE_TICKS, () -> {
            EntityAnimal roller = first.getUniqueID().compareTo(second.getUniqueID()) < 0 ? first : second;
            RivalRolls.roll(roller, roll);
            helper.check(Fights.fighting(first) == fight && Fights.fighting(second) == fight,
                    fight ? "the males didn't start fighting" : "the males started fighting");
            helper.checkEquals(GameDay.of(WorldClock.overworld(helper.world())), traits(helper, roller).get(VIGOUR).rollDay(),
                    "the day the roll was recorded for");
            if (!fight) {
                helper.succeed();
            }
        });
    }

    // Courts once the animals have settled, with a roll that always means a fight, and checks the fight began.
    private static void courtWithAFight(ScenarioHelper helper, EntityCow cow, EntityCow first, EntityCow second) {
        helper.runAfter(SETTLE_TICKS, () -> {
            cow.setInLove(null);
            Courtship.court(cow, 0.0);
            helper.check(Fights.fighting(first) && Fights.fighting(second), "the two closest bulls didn't start fighting");
        });
    }

    private static String distances(List<EntityCow> bulls, EntityCow cow) {
        StringBuilder text = new StringBuilder();
        for (EntityCow bull : bulls) {
            text.append(String.format(Locale.ROOT, "%.1f ", bull.getDistance(cow)));
        }
        return text.toString().trim() + " blocks off";
    }

    private static EntityCow bull(ScenarioHelper helper, int x, int z, double scale) {
        return male(helper, EntityCow.class, x, z, scale);
    }

    private static <T extends EntityAnimal> T male(ScenarioHelper helper, Class<T> type, int x, int z, double scale) {
        T animal = helper.spawn(type, x + 0.5, z + 0.5);
        AnimalStore.set(animal, AnimalTraits.of(Sex.MALE, scale).with(CARE, FamiliarityState.NONE.fed(1.0, -1L)));
        return fed(animal);
    }

    // Unfamiliar, with no meal on record.
    private static <T extends EntityAnimal> T wild(ScenarioHelper helper, T animal, double familiarity) {
        AnimalStore.set(animal, traits(helper, animal).with(CARE, FamiliarityState.NONE.fed(familiarity, -1L)));
        return animal;
    }

    private static <T extends EntityAnimal> T fed(T animal) {
        FamiliarityCare.markEaten(animal);
        return animal;
    }

    // Standing in the plot with food in hand, so the bulls can see it.
    private static EntityPlayer playerWith(ScenarioHelper helper, Item item) {
        EntityPlayer player = helper.playerInWorld();
        BlockPos at = helper.pos(4, 0, 6);
        player.setPosition(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        player.setHeldItem(EnumHand.MAIN_HAND, new ItemStack(item));
        return player;
    }

    // Owned and standing: vanilla never lets a sitting wolf mate.
    private static EntityWolf tame(EntityWolf wolf, EntityPlayer owner) {
        wolf.setTamedBy(owner);
        wolf.getAISit().setSitting(false);
        wolf.setSitting(false);
        return wolf;
    }
}
