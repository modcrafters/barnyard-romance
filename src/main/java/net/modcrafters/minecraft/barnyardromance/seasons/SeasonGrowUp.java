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
        boolean birthChill = state.chill().cause() == SeasonState.Cause.BIRTH;
        // Growing up ends a birth chill either way; only while seasons and the chill apply does it leave a mark.
        if (!FeaturesRepository.get(SeasonsApi.class).appliesTo(animal) || birthChill && !settings.chill()) {
            if (birthChill) {
                Services.DATA.set(animal, traits.get().with(SeasonSlices.SEASONS, state.withChill(SeasonState.Chill.NONE)));
            }
            return;
        }
        if (state.mark() != SeasonState.Mark.NONE) {
            return;
        }
        AnimalTraits next;
        if (birthChill) {
            SizeSettings size = traits.get().sizeRange().orElseGet(() -> BarnyardConfig.current().sizeFor(AnimalSex.speciesId(animal)));
            double base = traits.get().sex() == Sex.FEMALE ? size.femaleScale() : size.maleScale();
            next = traits.get()
                    .withScale(SeasonRules.frailScale(traits.get().scale(), base, size.variation()))
                    .with(Constitution.SLICE, new Constitution(settings.frailFactor()))
                    .with(SeasonSlices.SEASONS, state.withChill(SeasonState.Chill.NONE).withMark(SeasonState.Mark.FRAIL));
        } else if (settings.summerBorn() && state.bornIn().map(SeasonRules::earlySummer).orElse(false)) {
            next = traits.get()
                    .with(Constitution.SLICE, new Constitution(settings.hardyFactor()))
                    .with(SeasonSlices.SEASONS, state.withMark(SeasonState.Mark.HARDY));
        } else {
            return;
        }
        Services.DATA.set(animal, next);
    }
}
