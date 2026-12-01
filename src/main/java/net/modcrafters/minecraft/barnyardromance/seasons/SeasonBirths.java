package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

import java.util.Optional;

// The season a young animal is born or hatched in: a kid born in the cold in winter is Chilled. Only births the mod makes
// come here (pregnancies and hatched eggs); babies that spawn in the wild never do.
final class SeasonBirths {
    private SeasonBirths() {
    }

    static void born(Animal young, ServerLevel level) {
        SeasonsApi seasons = FeaturesRepository.get(SeasonsApi.class);
        Optional<SubSeason> season = seasons.seasonAt(young);
        Optional<AnimalTraits> traits = Tracked.traits(young);
        if (season.isEmpty() || traits.isEmpty()) {
            return;
        }
        SeasonSettings settings = BarnyardConfig.current().seasons();
        SeasonState state = traits.get().get(SeasonSlices.SEASONS).withBornIn(season);
        if (settings.chill() && SeasonRules.winter(season.get()) && !Warmth.isWarm(level, young.blockPosition())) {
            state = state.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, level.getGameTime(), 0, -1L));
        }
        Services.DATA.set(young, traits.get().with(SeasonSlices.SEASONS, state));
    }
}
