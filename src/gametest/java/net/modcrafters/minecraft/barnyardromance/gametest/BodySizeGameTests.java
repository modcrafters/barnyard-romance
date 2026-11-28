package net.modcrafters.minecraft.barnyardromance.gametest;

import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.AnimalTicks;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;

import java.util.List;

// An animal's size reaches its hitbox and eye height on every version: the scale attribute does it from 1.20.5, and the
// mod's own size hook on 1.20.1. Each test compares a sized animal with an unsized one of the same kind, in the same
// state, so it reads the same on every version.
public final class BodySizeGameTests {
    private static final double BIG = 1.2;
    private static final double EPSILON = 1.0e-4;

    public static final List<BreedingGameTests.Case> CASES = List.of(
            new BreedingGameTests.Case("a_big_cow_has_a_big_hitbox", 20, BodySizeGameTests::aBigCowHasABigHitbox),
            new BreedingGameTests.Case("a_big_horse_has_a_big_hitbox", 20, BodySizeGameTests::aBigHorseHasABigHitbox),
            new BreedingGameTests.Case("a_calf_keeps_vanillas_baby_size", 20, BodySizeGameTests::aCalfKeepsVanillasBabySize),
            new BreedingGameTests.Case("a_calf_grows_into_its_size", 20, BodySizeGameTests::aCalfGrowsIntoItsSize),
            new BreedingGameTests.Case("a_sitting_camel_keeps_its_size", 20, BodySizeGameTests::aSittingCamelKeepsItsSize),
            new BreedingGameTests.Case("a_big_horses_seat_is_higher_by_its_size", 20, BodySizeGameTests::aBigHorsesSeatIsHigherByItsSize)
            // 26.3's own camel seat isn't in proportion to its scale (2.0 becomes 2.475 at 1.2), so this pins 1.20.1 to
            // 1.21.1's, which is.
            //? if <26.1
            //, new BreedingGameTests.Case("a_big_camels_seat_is_higher_by_its_size", 20, BodySizeGameTests::aBigCamelsSeatIsHigherByItsSize)
    );

    private BodySizeGameTests() {
    }

    // The eye height too: 1.20.1's cow has a fixed one, which the mod scales itself.
    public static void aBigCowHasABigHitbox(GameTestHelper helper) {
        Animal small = sized(helper, EntityTypes.COW, 3, 1.0);
        Animal big = sized(helper, EntityTypes.COW, 5, BIG);

        afterATick(helper, () -> {
            assertScaled(helper, "width", small.getBbWidth(), big.getBbWidth(), BIG);
            assertScaled(helper, "height", small.getBbHeight(), big.getBbHeight(), BIG);
            assertScaled(helper, "eye height", small.getEyeHeight(), big.getEyeHeight(), BIG);
        });
    }

    public static void aBigHorseHasABigHitbox(GameTestHelper helper) {
        Animal small = sized(helper, EntityTypes.HORSE, 3, 1.0);
        Animal big = sized(helper, EntityTypes.HORSE, 5, BIG);

        afterATick(helper, () -> {
            assertScaled(helper, "width", small.getBbWidth(), big.getBbWidth(), BIG);
            assertScaled(helper, "height", small.getBbHeight(), big.getBbHeight(), BIG);
        });
    }

    // As the mod has always done: a baby's body is vanilla's baby size until it grows up.
    public static void aCalfKeepsVanillasBabySize(GameTestHelper helper) {
        Animal small = calf(helper, 3, 1.0);
        Animal big = calf(helper, 5, BIG);

        afterATick(helper, () -> {
            assertScaled(helper, "width", small.getBbWidth(), big.getBbWidth(), 1.0);
            assertScaled(helper, "height", small.getBbHeight(), big.getBbHeight(), 1.0);
        });
    }

    public static void aCalfGrowsIntoItsSize(GameTestHelper helper) {
        Animal adult = sized(helper, EntityTypes.COW, 3, 1.0);
        Animal calf = calf(helper, 5, BIG);

        calf.setAge(0);

        afterATick(helper, () -> {
            assertScaled(helper, "width", adult.getBbWidth(), calf.getBbWidth(), BIG);
            assertScaled(helper, "height", adult.getBbHeight(), calf.getBbHeight(), BIG);
        });
    }

    // A pose with its own dimensions keeps the size: the camel's sitting hitbox is lower, not vanilla-sized.
    public static void aSittingCamelKeepsItsSize(GameTestHelper helper) {
        Animal small = sized(helper, EntityTypes.CAMEL, 2, 1.0);
        Animal big = sized(helper, EntityTypes.CAMEL, 6, BIG);

        afterATick(helper, () -> {
            small.setPose(Pose.SITTING);
            big.setPose(Pose.SITTING);
            assertScaled(helper, "sitting height", small.getBbHeight(), big.getBbHeight(), BIG);
        });
    }

    // Where a rider sits, above the vehicle's feet and before the rider's own offset. 1.20.1's camel works its seat out
    // from its unsized dimensions, so the mod scales it there.
    public static void aBigCamelsSeatIsHigherByItsSize(GameTestHelper helper) {
        assertSeatScaled(helper, EntityTypes.CAMEL);
    }

    public static void aBigHorsesSeatIsHigherByItsSize(GameTestHelper helper) {
        assertSeatScaled(helper, EntityTypes.HORSE);
    }

    static void assertSeatScaled(GameTestHelper helper, EntityType<? extends Animal> type) {
        Animal small = sized(helper, type, 2, 1.0);
        Animal big = sized(helper, type, 6, BIG);
        Entity smallRider = rider(helper, small, 2);
        Entity bigRider = rider(helper, big, 6);

        afterATick(helper, () -> assertScaled(helper, "seat height", GameTestCompat.seatHeight(small, smallRider),
                GameTestCompat.seatHeight(big, bigRider), BIG));
    }

    private static Entity rider(GameTestHelper helper, Animal vehicle, int x) {
        Entity rider = GameTestCompat.spawn(helper, EntityTypes.ZOMBIE, x, 1, 6);
        helper.assertTrue(GameTestCompat.ride(rider, vehicle), "the zombie couldn't get on the " + vehicle);
        return rider;
    }

    private static Animal sized(GameTestHelper helper, EntityType<? extends Animal> type, int x, double scale) {
        Animal animal = GameTestCompat.spawn(helper, type, x, 1, 4);
        Services.DATA.set(animal, AnimalTraits.of(Sex.MALE, scale));
        AnimalTicks.joined(animal);
        return animal;
    }

    private static Animal calf(GameTestHelper helper, int x, double scale) {
        Animal calf = GameTestCompat.spawn(helper, EntityTypes.COW, x, 1, 4);
        calf.setAge(-24000);
        Services.DATA.set(calf, AnimalTraits.of(Sex.MALE, scale));
        AnimalTicks.joined(calf);
        // Turning a spawned adult into a calf is the test's shortcut: on 1.21.1 the age change refreshes the hitbox
        // while the adult's rolled scale is still on, before the mod sets a calf's back to 1.0. A calf the game makes is
        // a calf before it joins.
        calf.refreshDimensions();
        return calf;
    }

    // From 1.20.5 a scale change reaches the hitbox on the animal's next tick, when its dirty attributes are applied.
    private static void afterATick(GameTestHelper helper, Runnable check) {
        helper.runAfterDelay(1, () -> {
            check.run();
            helper.succeed();
        });
    }

    private static void assertScaled(GameTestHelper helper, String what, double small, double big, double factor) {
        helper.assertTrue(Math.abs(big - small * factor) < EPSILON,
                "the " + what + " is " + big + ", not " + small + " × " + factor + " = " + small * factor);
    }
}
