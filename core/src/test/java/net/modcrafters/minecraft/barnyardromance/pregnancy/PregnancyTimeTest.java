package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PregnancyTimeTest {
    @Test
    void halfwayThroughReportsHalfProgress() {
        assertEquals(0.5, PregnancyTime.progress(13_000, 1_000, 24_000), 1.0e-9);
        assertEquals(12_000, PregnancyTime.remainingTicks(13_000, 1_000, 24_000));
        assertFalse(PregnancyTime.ready(13_000, 1_000, 24_000));
    }

    @Test
    void timeSpentUnloadedStillCounts() {
        assertEquals(1.0, PregnancyTime.progress(50_000, 1_000, 24_000), 1.0e-9);
        assertTrue(PregnancyTime.ready(50_000, 1_000, 24_000));
    }

    @Test
    void noCareIsThePlainClock() {
        assertEquals(PregnancyTime.progress(13_000, 1_000, 24_000), PregnancyTime.progress(13_000, 1_000, 24_000, PregnancyCare.NONE), 1.0e-9);
        assertEquals(12_000, PregnancyTime.remainingTicks(13_000, 1_000, 24_000, PregnancyCare.NONE));
    }

    @Test
    void bankedTicksBringTheBirthForward() {
        PregnancyCare care = new PregnancyCare(6_000L, 0L, 0L, 1.0, 0.0);

        assertEquals(6_000, PregnancyTime.remainingTicks(13_000, 1_000, 24_000, care));
        assertTrue(PregnancyTime.ready(19_000, 1_000, 24_000, care));
    }
}
