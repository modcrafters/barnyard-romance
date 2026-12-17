package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.EntityLeashKnot;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityParrot;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.pathfinding.Path;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.Escapes;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.familiarity.HungerDamage;
import net.modcrafters.minecraft.barnyardromance.familiarity.Origin;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.clock;

// Hunger damage and runaways on 1.12.2: the newer versions' UpkeepGameTests.
public final class UpkeepScenarios {
    private static final long DAY = 10L;
    // Room round a 3x3 pen in the middle for a runaway to land outside it.
    private static final int PEN_PLOT = 13;

    private UpkeepScenarios() {
    }

    @Scenario
    public static void aHungryFamiliarCowLosesHalfAHeart(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 1.0, 10.0F, DAY - 1L);
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 9.0F);
        helper.succeed();
    }

    @Scenario
    public static void hungerStopsAtMinHealth(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 1.0, 1.0F, DAY - 3L);
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 1.0F);
        helper.check(cow.isEntityAlive(), "a cow at the minimum health starved");
        helper.succeed();
    }

    @Scenario
    public static void minHealthZeroStarves(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 1.0, 1.0F, DAY - 1L);
        helper.useConfig("{\"hunger\": {\"minHealth\": 0}}");
        FamiliarityCare.settle(cow, clock(DAY));
        helper.check(cow.getHealth() <= 0.0F, "a cow at 1 health with no minimum is still alive at " + cow.getHealth());
        DamageSource source = cow.getLastDamageSource();
        helper.check(source == HungerDamage.HUNGER, "the cow died of " + (source == null ? null : source.getDamageType()) + ", not hunger");
        helper.succeed();
    }

    @Scenario
    public static void aWildCowIsNeverHurt(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 0.2, 10.0F, DAY - 3L);
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 10.0F);
        helper.check(!upkeep(helper, cow).cared(), "a wild cow counts as cared for");
        helper.succeed();
    }

    @Scenario
    public static void oneDayModeCountsAWeekAsADay(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 0.8, 10.0F, DAY - 7L);
        helper.useConfig("{\"hunger\": {\"catchUp\": \"ONE_DAY\"}}");
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 9.0F);
        FamiliarityScenarios.assertFamiliarity(helper, cow, 0.75);
        helper.succeed();
    }

    @Scenario
    public static void noneModeIgnoresMissedDays(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 0.8, 10.0F, DAY - 7L);
        helper.useConfig("{\"hunger\": {\"catchUp\": \"NONE\"}}");
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 10.0F);
        FamiliarityScenarios.assertFamiliarity(helper, cow, 0.8);
        helper.checkEquals(DAY, FamiliarityScenarios.care(helper, cow).hunger().settledDay(), "the day the cow is settled to");
        helper.succeed();
    }

    // The catch-up modes are for days spent away: last night always counts.
    @Scenario
    public static void noneModeStillCountsLastNight(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 0.8, 10.0F, DAY - 1L);
        helper.useConfig("{\"hunger\": {\"catchUp\": \"NONE\"}}");
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 9.0F);
        FamiliarityScenarios.assertFamiliarity(helper, cow, 0.75);
        helper.succeed();
    }

    @Scenario
    public static void reachingTheThresholdMarksHerCaredFor(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 0.25, 10.0F, DAY - 1L);
        FamiliarityCare.settle(cow, clock(DAY));
        helper.check(!upkeep(helper, cow).cared(), "a cow at 25% counts as cared for");
        AnimalStore.set(cow, FamiliarityCare.raise(cow, FamiliarityScenarios.traits(helper, cow), 0.3, -1L));
        FamiliarityCare.settle(cow, clock(DAY + 1L));
        helper.check(upkeep(helper, cow).cared(), "a cow raised to 30% isn't cared for");
        helper.succeed();
    }

    // A calf born into a book is cared for once she's familiar, and not before.
    @Scenario
    public static void aFarmBornCalfInABookIsNotCaredFor(ScenarioHelper helper) {
        EntityCow calf = BreedingScenarios.female(helper, EntityCow.class);
        HerdBooks.register(new ItemStack(HerdContent.HERD_BOOK), calf);
        calf.setGrowingAge(-24000);
        settledOn(calf, 0.1, 10.0F, DAY - 1L, Upkeep.NONE);
        FamiliarityCare.settle(calf, clock(DAY));
        helper.check(!upkeep(helper, calf).cared(), "a calf at 10% in a book counts as cared for");
        helper.succeed();
    }

    @Scenario
    public static void hungerKeepsASittingWolfSitting(ScenarioHelper helper) {
        EntityWolf wolf = BreedingScenarios.female(helper, EntityWolf.class);
        wolf.setTamedBy(helper.playerInWorld());
        settledOn(wolf, 1.0, 6.0F, DAY - 1L, Upkeep.NONE);
        wolf.getAISit().setSitting(true);
        wolf.setSitting(true);
        FamiliarityCare.settle(wolf, clock(DAY));
        assertHealth(helper, wolf, 5.0F);
        helper.check(wolf.isSitting() && wolf.getAISit().isSitting, "a hungry wolf stood up");
        helper.succeed();
    }

    // A day hurts while she starts it familiar: 0.40, 0.35 and 0.30 do, 0.25 doesn't.
    @Scenario
    public static void hungryDaysStopHurtingBelowFamiliar(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 0.4, 10.0F, DAY - 4L);
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 7.0F);
        FamiliarityScenarios.assertFamiliarity(helper, cow, 0.2);
        helper.succeed();
    }

    @Scenario
    public static void minHealthClampsPartway(ScenarioHelper helper) {
        EntityCow cow = cow(helper, 1.0, 2.0F, DAY - 3L);
        FamiliarityCare.settle(cow, clock(DAY));
        assertHealth(helper, cow, 1.0F);
        helper.succeed();
    }

    // Settling days spent away puts her straight outside, with no one there to see her go.
    @Scenario(plotSize = PEN_PLOT)
    public static void aPennedRunawayEndsUpOutside(ScenarioHelper helper) {
        runsAway(helper, true, 100L);
    }

    @Scenario(plotSize = PEN_PLOT)
    public static void aLeapingRunawayClearsTheFence(ScenarioHelper helper) {
        runsAway(helper, false, 100L);
    }

    // Running away clears cared, so a month of hunger at 0% neither hurts her nor sends her off again.
    @Scenario
    public static void aRunawayNeverRollsAgain(ScenarioHelper helper) {
        EntityCow cow = BreedingScenarios.female(helper, EntityCow.class);
        helper.once(() -> cow.onGround, () -> {
            settledOn(cow, 0.0, 10.0F, DAY, Upkeep.NONE.caredFor().runAway());
            double x = cow.posX;
            double z = cow.posZ;
            Path path = cow.getNavigator().getPath();
            FamiliarityCare.settle(cow, clock(DAY + 30L));
            assertHealth(helper, cow, 10.0F);
            helper.check(cow.posX == x && cow.posZ == z && cow.getNavigator().getPath() == path && !Escapes.queued(cow),
                    "a runaway at 0% set off again");
            Upkeep upkeep = upkeep(helper, cow);
            helper.check(upkeep.ranAway() && !upkeep.cared(), "a runaway's upkeep is " + upkeep);
            helper.succeed();
        });
    }

    // Ten cows run away in the same tick, as a neglected pen catching up sends them. Each is marked at once, but finding
    // its way out takes path searches, so they set off no more than STARTS_PER_TICK a tick: over five ticks at least.
    @Scenario
    public static void runawaysSetOffAFewATick(ScenarioHelper helper) {
        List<EntityCow> cows = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            EntityCow cow = BreedingScenarios.withSex(helper, helper.spawn(EntityCow.class, 1.5 + i % 5 * 1.5, 2.5 + 3 * (i / 5)), Sex.FEMALE);
            cows.add(cow);
        }
        int[] queued = {-1};
        Set<Long> startTicks = new HashSet<>();
        eachTick(helper, () -> {
            if (queued[0] < 0) {
                if (!cows.stream().allMatch(cow -> cow.onGround)) {
                    return false;
                }
                for (EntityCow cow : cows) {
                    neglected(helper, cow);
                    Escapes.runAway(cow, false);
                    Upkeep upkeep = upkeep(helper, cow);
                    helper.check(upkeep.ranAway() && !upkeep.cared(), "a queued runaway's upkeep is " + upkeep);
                }
                queued[0] = cows.size();
                return false;
            }
            int now = (int) cows.stream().filter(Escapes::queued).count();
            int started = queued[0] - now;
            helper.check(started <= Escapes.STARTS_PER_TICK, started + " runaways set off in one tick");
            if (started > 0) {
                startTicks.add(helper.world().getTotalWorldTime());
            }
            queued[0] = now;
            if (now == 0) {
                helper.check(startTicks.size() >= 5, "ten runaways set off over only " + startTicks.size() + " ticks");
                helper.succeed();
                return true;
            }
            return false;
        });
    }

    // Leashed to a post on the day she'd have run, she stays, still cared for and not marked as run away. Let off the
    // lead, she runs on the next day she rolls. Every roll succeeds here.
    @Scenario
    public static void aLeashedCowDoesNotRunAway(ScenarioHelper helper) {
        EntityCow cow = BreedingScenarios.female(helper, EntityCow.class);
        helper.useConfig("{\"tuning\": {\"escapeChance\": 1.0}}");
        helper.once(() -> cow.onGround, () -> {
            settledOn(cow, 0.12, 10.0F, DAY - 1L, Upkeep.NONE.caredFor());
            BlockPos post = new BlockPos(cow).north();
            helper.world().setBlockState(post, Blocks.OAK_FENCE.getDefaultState());
            cow.setLeashHolder(EntityLeashKnot.createKnot(helper.world(), post), true);
            double x = cow.posX;
            double z = cow.posZ;
            FamiliarityCare.settle(cow, clock(DAY));
            Upkeep upkeep = upkeep(helper, cow);
            helper.check(upkeep.cared() && !upkeep.ranAway(), "a leashed runaway's upkeep is " + upkeep);
            helper.check(!Escapes.queued(cow) && cow.posX == x && cow.posZ == z, "a leashed cow set off");
            cow.clearLeashed(true, false);
            FamiliarityCare.settle(cow, clock(DAY + 1L));
            upkeep = upkeep(helper, cow);
            helper.check(upkeep.ranAway() && !upkeep.cared() && Escapes.queued(cow), "let off the lead, her upkeep is " + upkeep);
            helper.succeed();
        });
    }

    // Four cows queue to run away and two are put on a lead before their turn. Those two stay, cared for and not marked
    // as run away, and leave the queue on the very next tick. The other two set off when their turn comes.
    @Scenario
    public static void aCowLeashedWhileQueuedStaysAndLeavesHerStart(ScenarioHelper helper) {
        List<EntityCow> cows = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            cows.add(BreedingScenarios.withSex(helper, helper.spawn(EntityCow.class, 2.5 + 3 * (i % 2), 2.5 + 3 * (i / 2)), Sex.FEMALE));
        }
        boolean[] queued = {false};
        boolean[] checked = {false};
        eachTick(helper, () -> {
            if (!queued[0]) {
                if (!cows.stream().allMatch(cow -> cow.onGround)) {
                    return false;
                }
                for (EntityCow cow : cows) {
                    neglected(helper, cow);
                    Escapes.runAway(cow, false);
                }
                for (EntityCow cow : cows.subList(0, 2)) {
                    BlockPos post = new BlockPos(cow).north();
                    helper.world().setBlockState(post, Blocks.OAK_FENCE.getDefaultState());
                    cow.setLeashHolder(EntityLeashKnot.createKnot(helper.world(), post), true);
                }
                queued[0] = true;
                return false;
            }
            if (!checked[0]) {
                for (EntityCow cow : cows.subList(0, 2)) {
                    Upkeep upkeep = upkeep(helper, cow);
                    helper.check(!Escapes.queued(cow), "a leashed cow is still queued a tick later");
                    helper.check(upkeep.cared() && !upkeep.ranAway(), "a cow leashed in the queue has upkeep " + upkeep);
                }
                checked[0] = true;
            }
            if (cows.subList(2, 4).stream().noneMatch(Escapes::queued)) {
                for (EntityCow cow : cows.subList(2, 4)) {
                    Upkeep upkeep = upkeep(helper, cow);
                    helper.check(upkeep.ranAway() && !upkeep.cared(), "a free runaway has upkeep " + upkeep);
                }
                helper.succeed();
                return true;
            }
            return false;
        });
    }

    // A parrot isn't one of the pets familiarity tames, but a tamed one is a pet all the same: it never runs off.
    @Scenario
    public static void aTamedParrotNeverRunsAway(ScenarioHelper helper) {
        helper.useConfig("{\"tuning\": {\"escapeChance\": 1.0}, \"species\": {\"minecraft:parrot\": {\"enabled\": true}}}");
        EntityParrot parrot = BreedingScenarios.female(helper, EntityParrot.class);
        parrot.setTamedBy(helper.playerInWorld());
        settledOn(parrot, 0.12, 6.0F, DAY - 5L, Upkeep.NONE.caredFor());
        FamiliarityCare.settle(parrot, clock(DAY));
        Upkeep upkeep = upkeep(helper, parrot);
        helper.check(!upkeep.ranAway() && !Escapes.queued(parrot), "a tamed parrot ran away: " + upkeep);
        helper.succeed();
    }

    // Once she has landed, fences a neglected cow into a 3x3 pen in the plot's middle and sends her off, then waits for
    // her to stand outside the ring.
    private static void runsAway(ScenarioHelper helper, boolean catchingUp, long within) {
        EntityCow cow = BreedingScenarios.withSex(helper, helper.spawn(EntityCow.class, PEN_PLOT / 2 + 0.5, PEN_PLOT / 2 + 0.5), Sex.FEMALE);
        BlockPos[] middle = {null};
        long[] ran = {0L};
        eachTick(helper, () -> {
            long now = helper.world().getTotalWorldTime();
            if (middle[0] == null) {
                if (cow.onGround) {
                    middle[0] = fenceRing(helper, cow);
                    neglected(helper, cow);
                    ran[0] = now;
                    Escapes.runAway(cow, catchingUp);
                    Upkeep upkeep = upkeep(helper, cow);
                    helper.check(upkeep.ranAway() && !upkeep.cared(), "a runaway's upkeep is " + upkeep);
                }
                return false;
            }
            if (cow.onGround && outside(cow, middle[0])) {
                helper.succeed();
                return true;
            }
            helper.check(now <= ran[0] + within, "the cow is still in the pen at " + new BlockPos(cow) + ", the pen's middle at " + middle[0]);
            return false;
        });
    }

    // Runs body each tick, from the next one, until it says it's done.
    static void eachTick(ScenarioHelper helper, BooleanSupplier body) {
        helper.runAfter(1, () -> {
            if (!body.getAsBoolean()) {
                eachTick(helper, body);
            }
        });
    }

    // A one-high ring of fence two blocks out from the animal's block, so it stands in the middle of a 3x3 pen.
    private static BlockPos fenceRing(ScenarioHelper helper, EntityAnimal animal) {
        BlockPos middle = new BlockPos(animal);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) == 2) {
                    helper.world().setBlockState(middle.add(dx, 0, dz), Blocks.OAK_FENCE.getDefaultState());
                }
            }
        }
        return middle;
    }

    // Cared for once, now down to 8%.
    private static void neglected(ScenarioHelper helper, EntityAnimal animal) {
        AnimalTraits traits = FamiliarityScenarios.traits(helper, animal);
        AnimalStore.set(animal, traits.with(CARE, traits.get(CARE).fed(0.08, -1L).withOrigin(Origin.FARM).withUpkeep(Upkeep.NONE.caredFor())));
    }

    private static boolean outside(EntityAnimal animal, BlockPos middle) {
        BlockPos at = new BlockPos(animal);
        return Math.max(Math.abs(at.getX() - middle.getX()), Math.abs(at.getZ() - middle.getZ())) > 2;
    }

    private static EntityCow cow(ScenarioHelper helper, double familiarity, float health, long settledDay) {
        return settledOn(BreedingScenarios.female(helper, EntityCow.class), familiarity, health, settledDay, Upkeep.NONE);
    }

    // Farm-raised, at the given familiarity and health, last settled on settledDay and unfed since.
    static <T extends EntityAnimal> T settledOn(T animal, double familiarity, float health, long settledDay, Upkeep upkeep) {
        AnimalTraits traits = AnimalStore.get(animal).orElse(AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE));
        AnimalStore.set(animal, traits.with(CARE, traits.get(CARE).fed(familiarity, -1L).withOrigin(Origin.FARM)
                .withHunger(new Hunger(settledDay, -1L, -1L)).withUpkeep(upkeep)));
        animal.setHealth(health);
        return animal;
    }

    static Upkeep upkeep(ScenarioHelper helper, EntityAnimal animal) {
        return FamiliarityScenarios.care(helper, animal).upkeep();
    }

    static void assertHealth(ScenarioHelper helper, EntityAnimal animal, float expected) {
        helper.check(Math.abs(animal.getHealth() - expected) < 1.0e-4F, animal.getName() + "'s health is " + animal.getHealth() + ", expected " + expected);
    }
}
