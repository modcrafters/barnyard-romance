package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.season.Seasons;

// Every tick, what a season mark does to the animal now: a Chilled animal is slowed (SeasonChill), a Chilled baby grows
// more slowly and a Summer-born one faster.
final class SeasonCondition {
    private SeasonCondition() {
    }

    static void tick(Animal animal, ServerLevel level) {
        // Also when seasons are off: that's when a chill's slowness comes off.
        SeasonChill.tick(animal);
        if (!Seasons.active() || !animal.isBaby()) {
            return;
        }
        double factor = FeaturesRepository.get(SeasonsApi.class).growthFactor(animal);
        if (factor == 1.0) {
            return;
        }
        int step = SeasonRules.ageStep(level.getGameTime(), factor);
        if (step != 0) {
            animal.setAge(animal.getAge() + step);
        }
    }
}
