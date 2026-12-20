package net.modcrafters.minecraft.barnyardromance.feed;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeederRulesTest {
    @Test
    void aRoundSendsNoMoreThanFourOrTheFoodAllows() {
        assertEquals(4, FeederRules.toSend(0, 50));
        assertEquals(1, FeederRules.toSend(3, 50));
        assertEquals(0, FeederRules.toSend(4, 50));
        assertEquals(2, FeederRules.toSend(0, 2));
        assertEquals(-1, FeederRules.toSend(3, 2));
    }

    @Test
    void reachIsMeasuredFromTheBodyToTheBlock() {
        // A cow-sized body beside the block at (0, 0, 0), half a block off its east face.
        assertTrue(FeederRules.within(1.5, 0.0, 0.0, 2.4, 1.4, 1.0, 0, 0, 0, FeederRules.REACH));
        // Touching it.
        assertTrue(FeederRules.within(1.0, 0.0, 0.0, 1.9, 1.4, 1.0, 0, 0, 0, 0.0));
        // Two blocks off.
        assertFalse(FeederRules.within(3.0, 0.0, 0.0, 3.9, 1.4, 1.0, 0, 0, 0, FeederRules.REACH));
        assertTrue(FeederRules.within(3.0, 0.0, 0.0, 3.9, 1.4, 1.0, 0, 0, 0, FeederRules.CLOSE_ENOUGH));
        // Off a corner: both axes count.
        assertFalse(FeederRules.within(2.2, 0.0, 2.2, 3.0, 1.0, 3.0, 0, 0, 0, FeederRules.REACH));
    }

    @Test
    void catchUpFeedsOnlyTheDaysTheMorningFeedingMissed() {
        // Days after the live day were spent unloaded.
        assertTrue(FeederRules.unfedDay(5, 4, true, false));
        // Days before it were fed by walking over.
        assertFalse(FeederRules.unfedDay(3, 4, false, false));
        // The live day itself, run on to its end.
        assertFalse(FeederRules.unfedDay(4, 4, true, false));
        // Cut short by an unload: fed now, but not a sitting pet out of reach.
        assertTrue(FeederRules.unfedDay(4, 4, false, false));
        assertFalse(FeederRules.unfedDay(4, 4, false, true));
    }

    @Test
    void waysOffStartStraightAwayAndTurnToEitherSide() {
        List<double[]> ways = FeederRules.waysOff(2.0, 0.5, 0.5, 0.5);
        assertEquals(8, ways.size());
        assertArrayEquals(new double[]{7.0, 0.5}, ways.get(0), 1.0e-9);
        double side = 5.0 * Math.sqrt(0.5);
        assertArrayEquals(new double[]{2.0 + side, 0.5 + side}, ways.get(1), 1.0e-9);
        assertArrayEquals(new double[]{2.0 + side, 0.5 - side}, ways.get(2), 1.0e-9);
        assertArrayEquals(new double[]{-3.0, 0.5}, ways.get(7), 1.0e-9);
        assertTrue(FeederRules.waysOff(0.5, 0.5, 0.5, 0.5).isEmpty());
    }

    @Test
    void aWalkOffIsClearOfTheBlockAndOfWhereItStarted() {
        assertTrue(FeederRules.clear(5, 0, 2.0, 0.5, 0.5, 0.5));
        assertFalse(FeederRules.clear(3, 0, 2.0, 0.5, 0.5, 0.5));
        assertFalse(FeederRules.clear(-2, 0, 2.0, 0.5, 0.5, 0.5));
    }
}
