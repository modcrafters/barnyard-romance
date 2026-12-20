package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;

// Growing up marks an animal for life, once, as on the newer versions: a kid still Chilled from its birth grows up Frail
// (a size class smaller, less health, fertility and Vigour), a Summer-born one Hardy (more of all three, same size).
public final class SeasonGrowUp {
    private SeasonGrowUp() {
    }

    // Called when a baby has just grown up. True when that changed its traits, so its body needs them put on again.
    public static boolean grownUp(EntityAnimal animal) {
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent()) {
            return false;
        }
        AnimalTraits traits = tracked.get();
        SeasonSettings settings = BarnyardConfig.current().seasons();
        SeasonState state = traits.get(SEASONS);
        SeasonState grown = SeasonRules.grownUp(state, SeasonFactors.appliesTo(animal), settings);
        if (grown.equals(state)) {
            return false;
        }
        AnimalTraits next = traits.with(SEASONS, grown);
        if (grown.mark() != state.mark()) {
            next = next.with(CONSTITUTION, SeasonRules.constitution(grown.mark(), settings));
            if (grown.mark() == SeasonState.Mark.FRAIL) {
                SizeSettings size = SizeRanges.rangeOf(traits, Species.id(animal));
                double base = traits.sex() == Sex.FEMALE ? size.femaleScale() : size.maleScale();
                next = next.withScale(SeasonRules.frailScale(traits.scale(), base, size.variation()));
            }
        }
        AnimalStore.set(animal, next);
        return true;
    }
}
