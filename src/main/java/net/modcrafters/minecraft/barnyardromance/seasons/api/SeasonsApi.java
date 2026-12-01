package net.modcrafters.minecraft.barnyardromance.seasons.api;

import net.minecraft.world.entity.animal.Animal;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

// What other features ask of the seasons. With no seasons mod every answer is the plain one: no season, factors of 1.
public interface SeasonsApi {
    // The part of the year where the animal stands; empty with no seasons mod, where there's no season, or when the
    // config switches seasons off for its species.
    Optional<SubSeason> seasonAt(Animal animal);

    boolean chilled(AnimalTraits traits);
}
