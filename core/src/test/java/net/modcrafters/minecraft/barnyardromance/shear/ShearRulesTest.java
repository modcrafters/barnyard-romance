package net.modcrafters.minecraft.barnyardromance.shear;

import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShearRulesTest {
    @Test
    void aShearingLastsUntilMidnight() {
        // Midnight is 18000 on the overworld clock.
        assertTrue(ShearRules.shearedToday(20_000L, 41_999L));
        assertFalse(ShearRules.shearedToday(20_000L, 42_000L));
        assertFalse(ShearRules.shearedToday(-1L, 0L));
    }

    @Test
    void theBookShowsWhetherItCanBeShorn() {
        assertEquals(ShearState.NONE, ShearRules.state(false, true, false, -1L, 0L));
        assertEquals(ShearState.NONE, ShearRules.state(true, true, true, -1L, 0L));
        assertEquals(ShearState.SHEARED_TODAY, ShearRules.state(true, true, false, 100L, 200L));
        assertEquals(ShearState.READY, ShearRules.state(true, true, false, 100L, 18_000L));
        assertEquals(ShearState.REGROWING, ShearRules.state(true, false, false, 100L, 18_000L));
    }
}
