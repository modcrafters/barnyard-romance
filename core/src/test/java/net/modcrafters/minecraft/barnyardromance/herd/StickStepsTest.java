package net.modcrafters.minecraft.barnyardromance.herd;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StickStepsTest {
    @Test
    void familiarityMovesByTenPointsAndStopsAtTheEnds() {
        assertEquals(0.10, StickSteps.familiarity(0.0, 1), 1.0e-9);
        assertEquals(0.45, StickSteps.familiarity(0.35, 1), 1.0e-9);
        assertEquals(1.0, StickSteps.familiarity(0.95, 1), 1.0e-9);
        assertEquals(0.0, StickSteps.familiarity(0.05, -1), 1.0e-9);
        assertEquals(0.35, StickSteps.familiarityAt(35), 1.0e-9);
        assertEquals(1.0, StickSteps.familiarityAt(140), 1.0e-9);
    }

    @Test
    void pregnancyMovesByATenthAndStopsAtConceptionAndBirth() {
        assertEquals(2_000L, StickSteps.pregnancyElapsed(10_000L, 1_000L, 1));
        assertEquals(0L, StickSteps.pregnancyElapsed(10_000L, 500L, -1));
        assertEquals(10_000L, StickSteps.pregnancyElapsed(10_000L, 9_500L, 1));
        assertEquals(10_000L, StickSteps.pregnancyElapsed(10_000L, 12_000L, 1));
    }

    @Test
    void pregnancyCanBeSetToAPercent() {
        assertEquals(0L, StickSteps.pregnancyElapsedAt(10_000L, 0));
        assertEquals(2_500L, StickSteps.pregnancyElapsedAt(10_000L, 25));
        assertEquals(10_000L, StickSteps.pregnancyElapsedAt(10_000L, 100));
    }
}
