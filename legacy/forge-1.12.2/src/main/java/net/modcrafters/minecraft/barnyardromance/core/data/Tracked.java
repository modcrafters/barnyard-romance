package net.modcrafters.minecraft.barnyardromance.core.data;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;

import java.util.Optional;

// An animal's traits when the mod looks after it: its species is switched on and it has a record. A switched-off
// species keeps its record but is left to vanilla.
public final class Tracked {
    private Tracked() {
    }

    public static Optional<AnimalTraits> traits(EntityAnimal animal) {
        return BarnyardConfig.current().speciesEnabled(Species.id(animal)) ? AnimalStore.get(animal) : Optional.<AnimalTraits>empty();
    }
}
