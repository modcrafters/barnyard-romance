package net.modcrafters.minecraft.barnyardromance.breeding;

import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.api.Parent;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

class OffspringRulesTest {
    private static final SizeSettings SIZE = new SizeSettings(0.87, 1.13, 0.1);

    // With middling rolls and no nutrition, a calf of two average parents is average.
    @Test
    void aCalfOfAverageParentsIsAverage() {
        Lineage lineage = new Lineage(UUID.randomUUID(), UUID.randomUUID());
        Parent mother = new Parent(0.87, 24_000, 0.5);
        Parent father = new Parent(1.13, 24_000, 0.5);

        AnimalTraits calf = OffspringRules.traits(Sex.FEMALE, SIZE, mother, father, 0.0, () -> 0.5, 1_000L, lineage);
        AnimalTraits brother = OffspringRules.traits(Sex.MALE, SIZE, mother, father, 0.0, () -> 0.5, 1_000L, lineage);

        assertEquals(Sex.FEMALE, calf.sex());
        assertEquals(0.87, calf.scale(), 1.0e-9);
        assertEquals(1.13, brother.scale(), 1.0e-9);
        assertEquals(0.5, calf.weight(), 1.0e-9);
        assertEquals(1_000L, calf.bornTick());
        assertEquals(lineage, calf.lineage());
        assertEquals(SIZE, calf.sizeRange().orElse(null));
    }

    // Each trait takes two rolls, in the order scale, growth, weight.
    @Test
    void theRollsAreTakenTwoATime() {
        int[] taken = {0};
        OffspringRules.traits(Sex.FEMALE, SIZE, new Parent(0.87, 24_000, 0.5), new Parent(1.13, 24_000, 0.5), 0.0,
                () -> {
                    taken[0]++;
                    return 0.5;
                }, 0L, Lineage.UNKNOWN);

        assertEquals(6, taken[0]);
    }
}
