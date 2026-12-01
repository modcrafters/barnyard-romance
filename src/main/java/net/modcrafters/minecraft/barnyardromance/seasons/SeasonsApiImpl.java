package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

final class SeasonsApiImpl implements SeasonsApi {
    @Override
    public Optional<SubSeason> seasonAt(Animal animal) {
        if (!Seasons.active() || animal.level() == null || !BarnyardConfig.current().seasonsFor(AnimalSex.speciesId(animal))) {
            return Optional.empty();
        }
        return Seasons.at(animal.level(), animal.blockPosition());
    }

    @Override
    public boolean chilled(AnimalTraits traits) {
        return traits.get(SeasonSlices.SEASONS).chilled();
    }
}
