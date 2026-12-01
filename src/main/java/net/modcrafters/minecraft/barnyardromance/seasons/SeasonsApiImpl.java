package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

final class SeasonsApiImpl implements SeasonsApi {
    @Override
    public boolean appliesTo(Animal animal) {
        return Seasons.active() && animal.level() != null && BarnyardConfig.current().seasonsFor(AnimalSex.speciesId(animal));
    }

    @Override
    public Optional<SubSeason> seasonAt(Animal animal) {
        return appliesTo(animal) ? Seasons.at(animal.level(), animal.blockPosition()) : Optional.empty();
    }

    @Override
    public boolean chilled(AnimalTraits traits) {
        return traits.get(SeasonSlices.SEASONS).chilled();
    }

    @Override
    public double growthFactor(Animal animal) {
        if (!appliesTo(animal)) {
            return 1.0;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty()) {
            return 1.0;
        }
        SeasonState state = traits.get().get(SeasonSlices.SEASONS);
        boolean summerBorn = state.bornIn().map(SeasonRules::earlySummer).orElse(false);
        return SeasonRules.growthFactor(state.chilled(), summerBorn, animal.isBaby(), BarnyardConfig.current().seasons());
    }
}
