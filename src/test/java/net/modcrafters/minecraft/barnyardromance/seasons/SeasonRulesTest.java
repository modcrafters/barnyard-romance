package net.modcrafters.minecraft.barnyardromance.seasons;

import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeasonRulesTest {
    private static final double EPSILON = 1.0e-9;
    private static final SeasonSettings C = SeasonSettings.DEFAULTS;

    @Test
    void winterAndEarlySummer() {
        assertTrue(SeasonRules.winter(SubSeason.EARLY_WINTER));
        assertTrue(SeasonRules.winter(SubSeason.LATE_WINTER));
        assertFalse(SeasonRules.winter(SubSeason.LATE_AUTUMN));
        assertTrue(SeasonRules.earlySummer(SubSeason.EARLY_SUMMER));
        assertFalse(SeasonRules.earlySummer(SubSeason.MID_SUMMER));
    }

    @Test
    void milkFactor_bySeason() {
        assertEquals(1.15, SeasonRules.milkFactor(Optional.of(SubSeason.MID_SPRING), false, C), EPSILON);
        assertEquals(1.15, SeasonRules.milkFactor(Optional.of(SubSeason.EARLY_SUMMER), false, C), EPSILON);
        assertEquals(1.0, SeasonRules.milkFactor(Optional.of(SubSeason.MID_SUMMER), false, C), EPSILON);
        assertEquals(0.85, SeasonRules.milkFactor(Optional.of(SubSeason.LATE_WINTER), false, C), EPSILON);
        assertEquals(1.0, SeasonRules.milkFactor(Optional.empty(), false, C), EPSILON);
    }

    @Test
    void milkFactor_chilledTakesLess() {
        assertEquals(0.75 * 0.85, SeasonRules.milkFactor(Optional.of(SubSeason.MID_WINTER), true, C), EPSILON);
    }

    @Test
    void milkFactor_switchedOffMilkKeepsTheChill() {
        SeasonSettings noMilk = new SeasonSettings(true, true, true, true, true, true, true, false, true,
                0.25, 0.5, 0.6, 1.5, 0.75, 3, 0.8, 1.15, 0.75, 1.5, 0.75, 1.5, 0.75, 1.15, 0.85, 0.75, 1.5, 9);
        assertEquals(1.0, SeasonRules.milkFactor(Optional.of(SubSeason.MID_SPRING), false, noMilk), EPSILON);
        assertEquals(0.75, SeasonRules.milkFactor(Optional.of(SubSeason.MID_WINTER), true, noMilk), EPSILON);
    }

    @Test
    void woolFactor_firstSpringShearingAndSummer() {
        assertEquals(1.5, SeasonRules.woolFactor(Optional.of(SubSeason.MID_SPRING), false, false, C), EPSILON);
        assertEquals(1.0, SeasonRules.woolFactor(Optional.of(SubSeason.MID_SPRING), true, false, C), EPSILON);
        assertEquals(0.75, SeasonRules.woolFactor(Optional.of(SubSeason.LATE_SUMMER), false, false, C), EPSILON);
        assertEquals(1.0, SeasonRules.woolFactor(Optional.of(SubSeason.MID_AUTUMN), false, false, C), EPSILON);
        assertEquals(0.75, SeasonRules.woolFactor(Optional.of(SubSeason.MID_AUTUMN), false, true, C), EPSILON);
    }

    @Test
    void growthFactor() {
        assertEquals(1.5, SeasonRules.growthFactor(true, false, true, C), EPSILON);
        assertEquals(0.75, SeasonRules.growthFactor(false, true, true, C), EPSILON);
        assertEquals(1.0, SeasonRules.growthFactor(false, false, true, C), EPSILON);
        assertEquals(1.0, SeasonRules.growthFactor(true, false, false, C), EPSILON);
    }

    @Test
    void frailScale_oneBandDownClamped() {
        assertEquals(0.95, SeasonRules.frailScale(1.0, 1.0, 0.1), EPSILON);
        assertEquals(0.9, SeasonRules.frailScale(0.91, 1.0, 0.1), EPSILON);
    }

    @Test
    void rolls() {
        assertTrue(SeasonRules.rolls(0.25, 0.1));
        assertFalse(SeasonRules.rolls(0.25, 0.25));
        assertFalse(SeasonRules.rolls(0.0, 0.0));
    }

    @Test
    void dailyCount() {
        assertEquals(2, SeasonRules.dailyCount(1, 1.15, 0.1));
        assertEquals(1, SeasonRules.dailyCount(1, 1.15, 0.5));
        assertEquals(1, SeasonRules.dailyCount(2, 0.75, 0.9));
        assertEquals(2, SeasonRules.dailyCount(2, 0.75, 0.1));
        assertEquals(2, SeasonRules.dailyCount(2, 1.0, 0.0));
    }

    @Test
    void ageStep_spreadsTheFactorOverTicks() {
        assertEquals(-100, ageSteps(1.5));
        assertEquals(100, ageSteps(0.75));
        assertEquals(0, ageSteps(1.0));
    }

    private static int ageSteps(double factor) {
        int sum = 0;
        for (long tick = 12_345L; tick < 12_345L + 300L; tick++) {
            int step = SeasonRules.ageStep(tick, factor);
            assertTrue(step >= -1 && step <= 1, "step " + step);
            sum += step;
        }
        return sum;
    }

    @Test
    void rutInAutumnOnly() {
        assertEquals(1.5, SeasonRules.fightFactor(Optional.of(SubSeason.MID_AUTUMN), C), EPSILON);
        assertEquals(1.0, SeasonRules.fightFactor(Optional.of(SubSeason.MID_SPRING), C), EPSILON);
        assertEquals(1.0, SeasonRules.fightFactor(Optional.empty(), C), EPSILON);
        assertEquals(0.75, SeasonRules.matingCostFactor(Optional.of(SubSeason.EARLY_AUTUMN), C), EPSILON);
        assertEquals(1.0, SeasonRules.matingCostFactor(Optional.of(SubSeason.EARLY_WINTER), C), EPSILON);
    }

    @Test
    void springHatching() {
        assertEquals(0.75, SeasonRules.hatchFactor(Optional.of(SubSeason.LATE_SPRING), C), EPSILON);
        assertEquals(1.0, SeasonRules.hatchFactor(Optional.of(SubSeason.EARLY_SUMMER), C), EPSILON);
        assertEquals(1.5, SeasonRules.thrownHatchFactor(Optional.of(SubSeason.EARLY_SPRING), C), EPSILON);
        assertEquals(1.0, SeasonRules.thrownHatchFactor(Optional.of(SubSeason.MID_WINTER), C), EPSILON);
    }

    @Test
    void switchesTurnTheirRuleOff() {
        SeasonSettings off = new SeasonSettings(true, true, true, true, true, false, true, true, false,
                0.25, 0.5, 0.6, 1.5, 0.75, 3, 0.8, 1.15, 0.75, 1.5, 0.75, 1.5, 0.75, 1.15, 0.85, 0.75, 1.5, 9);
        assertEquals(1.0, SeasonRules.fightFactor(Optional.of(SubSeason.MID_AUTUMN), off), EPSILON);
        assertEquals(1.0, SeasonRules.matingCostFactor(Optional.of(SubSeason.MID_AUTUMN), off), EPSILON);
        assertEquals(1.0, SeasonRules.hatchFactor(Optional.of(SubSeason.MID_SPRING), off), EPSILON);
        assertEquals(1.0, SeasonRules.thrownHatchFactor(Optional.of(SubSeason.MID_SPRING), off), EPSILON);
    }

    @Test
    void heartsFollowTheConfig() {
        SeasonState chilled = SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 0, -1L));
        SeasonState summerBorn = SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER));
        SeasonSettings off = new SeasonSettings(true, true, false, true, false, true, true, true, true,
                0.25, 0.5, 0.6, 1.5, 0.75, 3, 0.8, 1.15, 0.75, 1.5, 0.75, 1.5, 0.75, 1.15, 0.85, 0.75, 1.5, 9);
        assertEquals(SeasonRules.Heart.FROZEN, SeasonRules.heart(chilled, false, true, C));
        assertEquals(SeasonRules.Heart.GOLDEN, SeasonRules.heart(summerBorn, true, true, C));
        assertEquals(SeasonRules.Heart.NONE, SeasonRules.heart(summerBorn, false, true, C));
        assertEquals(SeasonRules.Heart.NONE, SeasonRules.heart(chilled, false, false, C));
        assertEquals(SeasonRules.Heart.NONE, SeasonRules.heart(chilled, false, true, off));
        assertEquals(SeasonRules.Heart.NONE, SeasonRules.heart(summerBorn, true, true, off));
    }
}
