package net.modcrafters.minecraft.barnyardromance.seasons.api;

import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

// What other features ask of the seasons. With no seasons mod every answer is the plain one: no season, factors of 1.
public interface SeasonsApi {
    // Whether seasons touch this animal at all: a seasons mod is installed and the config leaves them on for its species.
    // It may still stand where there's no season (a tropical biome).
    boolean appliesTo(Animal animal);

    // The part of the year where the animal stands; empty when seasons don't apply to it or there's no season there.
    Optional<SubSeason> seasonAt(Animal animal);

    boolean chilled(AnimalTraits traits);

    // How many times as long the animal takes to grow up now: over 1 while Chilled, under 1 for a Summer-born baby.
    double growthFactor(Animal animal);
}
