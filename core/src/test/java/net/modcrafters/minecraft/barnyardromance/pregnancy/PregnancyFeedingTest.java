package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.food.api.FoodEffects;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class PregnancyFeedingTest {
    private static final FoodEffects MASH = new FoodEffects(Optional.empty(), Optional.of(2.0),
            Optional.of(new FoodEffects.PregnancySpeed(2.0, 24_000L)), 0.0, 0.0);
    private static final FoodEffects BRAN = new FoodEffects(Optional.empty(), Optional.of(2.0), Optional.empty(), 0.0, 0.25);
    private static final FoodEffects SLOWING = new FoodEffects(Optional.empty(), Optional.empty(), Optional.empty(), -0.1, 0.0);

    @Test
    void onlyAPregnantMotherEats() {
        assertEquals(PregnancyFeeding.NEEDS_MOTHER, PregnancyFeeding.refusal(false, PregnancyCare.NONE, 0.5, MASH, 0L));
        assertNull(PregnancyFeeding.refusal(true, PregnancyCare.NONE, 0.5, MASH, 0L));
    }

    @Test
    void aSecondMashWaitsForTheFirstToWearOff() {
        PregnancyCare boosted = PregnancyFeeding.apply(PregnancyCare.NONE, 48_000L, MASH, 1.0, 100L);
        assertEquals(PregnancyFeeding.ALREADY_ON_MASH, PregnancyFeeding.refusal(true, boosted, 0.5, MASH, 1_000L));
        assertNull(PregnancyFeeding.refusal(true, boosted, 0.5, MASH, 100L + 24_000L));
        // Bran isn't a speed boost, so it's eaten during one.
        assertNull(PregnancyFeeding.refusal(true, boosted, 0.5, BRAN, 1_000L));
    }

    @Test
    void branStopsOnceTheLitterIsAtItsBest() {
        assertEquals(PregnancyFeeding.CANT_EAT_MORE, PregnancyFeeding.refusal(true, PregnancyCare.NONE.improve(0.25), 0.75, BRAN, 0L));
        assertNull(PregnancyFeeding.refusal(true, PregnancyCare.NONE.improve(0.2), 0.75, BRAN, 0L));
    }

    @Test
    void mashDoublesTheSpeedForADayScaledByTheDiet() {
        PregnancyCare care = PregnancyFeeding.apply(PregnancyCare.NONE, 48_000L, MASH, 0.5, 100L);
        assertEquals(1.5, care.boostFactor(), 1.0e-9);
        assertEquals(100L, care.boostFrom());
        assertEquals(24_100L, care.boostUntil());
    }

    @Test
    void aBoostIsNeverRestartedWhileOneRuns() {
        PregnancyCare first = PregnancyFeeding.apply(PregnancyCare.NONE, 48_000L, MASH, 1.0, 100L);
        assertEquals(first, PregnancyFeeding.apply(first, 48_000L, MASH, 1.0, 500L));
    }

    @Test
    void progressAndNutritionAddUp() {
        PregnancyCare slowed = PregnancyFeeding.apply(PregnancyCare.NONE, 48_000L, SLOWING, 1.0, 0L);
        assertEquals(-4_800L, slowed.bankedTicks());
        PregnancyCare fed = PregnancyFeeding.apply(PregnancyCare.NONE, 48_000L, BRAN, 2.0, 0L);
        assertEquals(0.5, fed.nutritionBonus(), 1.0e-9);
    }
}
