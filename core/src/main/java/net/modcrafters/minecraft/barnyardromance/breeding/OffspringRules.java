package net.modcrafters.minecraft.barnyardromance.breeding;

import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.api.Parent;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;

import java.util.function.DoubleSupplier;

// A newborn's traits from its parents, by the one inheritance rule (Inheritance.child): a calf from a pregnancy and a
// chick from a fertilized egg both come from here. nutrition is how well the mother knew her keeper, plus any
// superfood bonus; it shapes every trait. The young one's familiarity (Familiarity.newborn) is the caller's to add, as
// each version keeps it in its own slice.
public final class OffspringRules {
    private OffspringRules() {
    }

    public static AnimalTraits traits(
            Sex sex,
            SizeSettings size,
            Parent mother,
            Parent father,
            double nutrition,
            DoubleSupplier random,
            long bornTick,
            Lineage lineage
    ) {
        double scalePercent = inherit(random, ScaleRoll.percent(Sex.FEMALE, mother.scale(), size), ScaleRoll.percent(Sex.MALE, father.scale(), size), nutrition);
        double scale = ScaleRoll.fromPercent(sex, size, scalePercent);
        int growth = Growth.fromPercent(inherit(random, Growth.percent(mother.growthTicks()), Growth.percent(father.growthTicks()), nutrition));
        double weight = inherit(random, mother.weight(), father.weight(), nutrition);
        return AnimalTraits.of(sex, scale)
                .withGrowthTicks(growth)
                .withWeight(weight)
                .withBornTick(bornTick)
                .withLineage(lineage)
                .withSizeRange(size);
    }

    private static double inherit(DoubleSupplier random, double mother, double father, double nutrition) {
        double first = random.getAsDouble();
        double second = random.getAsDouble();
        return Inheritance.child(mother, father, first, second, nutrition);
    }
}
