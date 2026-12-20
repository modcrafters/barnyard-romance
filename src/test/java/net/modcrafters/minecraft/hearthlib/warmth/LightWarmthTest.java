package net.modcrafters.minecraft.hearthlib.warmth;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LightWarmthTest {
    @Test
    void warm_atOrAboveMin() {
        assertTrue(LightWarmth.warm(9, 9));
        assertFalse(LightWarmth.warm(8, 9));
        assertTrue(LightWarmth.warm(15, 9));
        assertFalse(LightWarmth.warm(0, 9));
    }

    @Test
    void warm_zeroMinIsAlwaysWarm() {
        assertTrue(LightWarmth.warm(0, 0));
    }
}
