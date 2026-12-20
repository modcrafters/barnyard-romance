package net.modcrafters.minecraft.barnyardromance.pail;

import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PailRulesTest {
    @Test
    void aPailFillsWithOneFluidUpToItsCapacity() {
        assertEquals(1000, PailRules.fill(null, 0, "milk", 1000, PailRules.WOODEN));
        assertEquals(500, PailRules.fill("milk", 1500, "milk", 1000, PailRules.WOODEN));
        assertEquals(0, PailRules.fill("milk", 1500, "sheep_milk", 1000, PailRules.WOODEN));
        assertEquals(0, PailRules.fill(null, 0, "milk", 0, PailRules.WOODEN));
        // A capacity that shrank under a full pail leaves no room, never less.
        assertEquals(0, PailRules.fill("milk", 4000, "milk", 1000, PailRules.COPPER));
        assertEquals(0, PailRules.space(4000, PailRules.COPPER));
    }

    @Test
    void aPailDrainsWhatItHas() {
        assertEquals(1000, PailRules.drain(1500, 1000));
        assertEquals(1500, PailRules.drain(1500, 2000));
        assertEquals(0, PailRules.drain(1500, -5));
        assertEquals(0, PailRules.drain(0, 1000));
    }

    @Test
    void theBarShowsAtLeastOnePixel() {
        assertEquals(1, PailRules.barWidth(1, PailRules.IRON));
        assertEquals(13, PailRules.barWidth(PailRules.IRON, PailRules.IRON));
        assertEquals(7, PailRules.barWidth(1000, PailRules.WOODEN));
        assertEquals(13, PailRules.barWidth(6000, PailRules.IRON));
    }

    @Test
    void anotherMilkComesBeforeAFullPail() {
        assertEquals(Optional.empty(), PailRules.milkingRefusal(null, 0, "milk", PailRules.WOODEN));
        assertEquals(Optional.empty(), PailRules.milkingRefusal("milk", 1000, "milk", PailRules.WOODEN));
        assertEquals(Optional.of(PailRules.Refusal.FULL), PailRules.milkingRefusal("milk", 1500, "milk", PailRules.WOODEN));
        assertEquals(Optional.of(PailRules.Refusal.HOLDS_ANOTHER), PailRules.milkingRefusal("sheep_milk", 2000, "milk", PailRules.WOODEN));
    }
}
