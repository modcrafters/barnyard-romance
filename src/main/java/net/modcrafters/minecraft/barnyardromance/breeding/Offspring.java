package net.modcrafters.minecraft.barnyardromance.breeding;

import net.modcrafters.minecraft.barnyardromance.breeding.api.Parent;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.FamiliarityApi;
import net.minecraft.util.RandomSource;

// A newborn's traits from its parents (core's OffspringRules), with the young one's own familiarity from its nutrition.
public final class Offspring {
    private Offspring() {
    }

    public static AnimalTraits traits(
            Sex sex,
            SizeSettings size,
            Parent mother,
            Parent father,
            double nutrition,
            RandomSource random,
            long bornTick,
            Lineage lineage
    ) {
        AnimalTraits traits = OffspringRules.traits(sex, size, mother, father, nutrition, random::nextDouble, bornTick, lineage);
        return FeaturesRepository.get(FamiliarityApi.class).withNewbornFamiliarity(traits, nutrition);
    }
}
