package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Constitution;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;

import java.util.Optional;

// Growing up marks an animal for life, once: a kid still Chilled from its birth grows up Frail (a size class smaller,
// less health, fertility and Vigour), a Summer-born one Hardy (more of all three, same size). Runs before breeding.scale,
// which then puts the new scale and health on its body. Neither mark is inherited.
final class SeasonGrowUp {
    private SeasonGrowUp() {
    }

    static void ageBoundary(Animal animal) {
        if (animal.isBaby()) {
            return;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return;
        }
        SeasonState state = traits.get().get(SeasonSlices.SEASONS);
        SeasonSettings settings = BarnyardConfig.current().seasons();
        SeasonState grown = SeasonRules.grownUp(state, FeaturesRepository.get(SeasonsApi.class).appliesTo(animal), settings);
        if (grown.equals(state)) {
            return;
        }
        AnimalTraits next = traits.get().with(SeasonSlices.SEASONS, grown);
        if (grown.mark() != state.mark()) {
            next = next.with(Constitution.SLICE, new Constitution(SeasonRules.constitution(grown.mark(), settings)));
        }
        if (grown.mark() != state.mark() && grown.mark() == SeasonState.Mark.FRAIL) {
            SizeSettings size = traits.get().sizeRange().orElseGet(() -> BarnyardConfig.current().sizeFor(AnimalSex.speciesId(animal)));
            double base = traits.get().sex() == Sex.FEMALE ? size.femaleScale() : size.maleScale();
            next = next.withScale(SeasonRules.frailScale(traits.get().scale(), base, size.variation()));
        }
        Services.DATA.set(animal, next);
    }
}
