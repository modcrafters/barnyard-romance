package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.core.config.AgeSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FertilityRulesTest {
    private static final Tuning TUNING = Tuning.DEFAULTS;

    @Test
    void aBirthCostsAQuarter() {
        assertEquals(0.75, FertilityRules.afterBirth(1.0, TUNING), 1.0e-9);
        assertEquals(0.0, FertilityRules.afterBirth(0.1, TUNING), 1.0e-9);
    }

    @Test
    void fertilityRecoversATenthADayAndCapsAtFull() {
        assertEquals(0.6, FertilityRules.current(0.5, 0L, 24_000L, Long.MAX_VALUE, 1.0, TUNING), 1.0e-9);
        assertEquals(1.0, FertilityRules.current(0.5, 0L, 24_000L * 100, Long.MAX_VALUE, 1.0, TUNING), 1.0e-9);
        assertEquals(0.5, FertilityRules.current(0.5, 1_000L, 0L, Long.MAX_VALUE, 1.0, TUNING), 1.0e-9);
    }

    @Test
    void oldAgeAndAFactorSlowRecovery() {
        assertEquals(0.55, FertilityRules.current(0.5, 0L, 24_000L, 0L, 1.0, TUNING), 1.0e-9);
        assertEquals(0.55, FertilityRules.current(0.5, 0L, 24_000L, Long.MAX_VALUE, 0.5, TUNING), 1.0e-9);
    }

    @Test
    void aMothersRecordAndBirthDateGiveHerFertility() {
        BreedingState worn = BreedingState.NONE.withFertility(0.2, 800_000L);

        assertEquals(0.25, FertilityRules.current(worn, 0L, AgeSettings.DEFAULTS, 824_000L, 1.0, TUNING), 1.0e-9);
        assertEquals(0.3, FertilityRules.current(worn, -1L, AgeSettings.DEFAULTS, 824_000L, 1.0, TUNING), 1.0e-9);
    }

    @Test
    void aQuarterIsEnoughToConceive() {
        assertTrue(FertilityRules.canConceive(0.25, TUNING));
        assertFalse(FertilityRules.canConceive(0.2499, TUNING));
    }
}
