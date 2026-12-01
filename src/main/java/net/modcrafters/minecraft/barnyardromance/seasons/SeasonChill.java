package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Modifiers;
import net.modcrafters.minecraft.barnyardromance.core.animal.Tracked;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearApi;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

import java.util.Optional;

// The chill: what shearing in the cold in winter does, and, each tick, the slowness of a Chilled animal and the end of a
// shearing chill once the wool is back. The slowness isn't saved: it's put on while seasons apply to the animal and taken
// off when they don't, so the animal keeps its chill for when they come back.
final class SeasonChill {
    static final Identifier SLOWNESS = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "chilled_speed");
    // Whether this game has slowed an animal yet; until then the tick has nothing to take off.
    private static volatile boolean slowedAny;

    private SeasonChill() {
    }

    static void afterShearing(Animal animal, ServerLevel level, Optional<SubSeason> season) {
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        if (traits.isEmpty() || season.isEmpty()) {
            return;
        }
        SeasonSettings settings = BarnyardConfig.current().seasons();
        SeasonState state = traits.get().get(SeasonSlices.SEASONS);
        if (settings.chill() && SeasonRules.winter(season.get()) && !state.chilled() && !Warmth.isWarm(level, animal.blockPosition())) {
            SeasonState next = state.withChill(new SeasonState.Chill(SeasonState.Cause.SHEARING, level.getGameTime(), 0, -1L));
            Services.DATA.set(animal, traits.get().with(SeasonSlices.SEASONS, next));
        }
    }

    static void tick(Animal animal) {
        boolean applies = FeaturesRepository.get(SeasonsApi.class).appliesTo(animal) && BarnyardConfig.current().seasons().chill();
        if (!applies) {
            if (slowedAny) {
                Modifiers.remove(animal, Attributes.MOVEMENT_SPEED, SLOWNESS);
            }
            return;
        }
        Optional<AnimalTraits> traits = Tracked.traits(animal);
        SeasonState state = traits.map(t -> t.get(SeasonSlices.SEASONS)).orElse(SeasonState.NONE);
        if (state.chill().cause() == SeasonState.Cause.SHEARING && FeaturesRepository.get(ShearApi.class).readyForShearing(animal)) {
            state = state.withChill(SeasonState.Chill.NONE);
            Services.DATA.set(animal, traits.get().with(SeasonSlices.SEASONS, state));
        }
        if (state.chilled()) {
            slowedAny = true;
            Modifiers.multiplyTransient(animal, Attributes.MOVEMENT_SPEED, SLOWNESS, BarnyardConfig.current().seasons().chilledSpeed());
        } else if (slowedAny) {
            Modifiers.remove(animal, Attributes.MOVEMENT_SPEED, SLOWNESS);
        }
    }
}
