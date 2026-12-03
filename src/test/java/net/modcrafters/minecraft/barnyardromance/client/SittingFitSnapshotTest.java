package net.modcrafters.minecraft.barnyardromance.client;

import net.modcrafters.minecraft.barnyardromance.BarnyardFeatures;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// How hens sit in a nesting box today, written out as literals. Moving Naturalist's turkey shape into its compat
// provider must leave these as they are.
class SittingFitSnapshotTest {
    @BeforeAll
    static void installFeatures() {
        BarnyardFeatures.ensureInstalled();
    }

    @Test
    void naturalistsTurkeySitsByHerDrawnShape() {
        SittingFit full = SittingFit.of("naturalist:turkey", 0.9, 1.0);
        assertEquals(0.3125, full.sinkBy(), 1.0E-9);
        assertEquals(0.46153846F, full.scale(), 1.0E-6F);

        SittingFit big = SittingFit.of("naturalist:turkey", 0.9, 1.2);
        assertEquals(0.375, big.sinkBy(), 1.0E-9);
        assertEquals(0.3846154F, big.scale(), 1.0E-6F);
    }

    @Test
    void aChickenSitsByHerHitbox() {
        SittingFit fit = SittingFit.of("minecraft:chicken", 0.7, 1.0);
        assertEquals(0.28, fit.sinkBy(), 1.0E-9);
        assertEquals(1.0F, fit.scale());
    }
}
