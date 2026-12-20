package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;

import java.util.Optional;

// The five feeding blocks, as the newer versions' FeederKind. Each serves the species in its group,
// barnyard_romance:feeds_from/<id> (FeederGroups), so a pack can move animals between them.
public enum FeederKind {
    BIRD_FEEDER("bird_feeder"),
    TROUGH("trough"),
    FEEDER("feeder"),
    MANGER("manger"),
    PET_BOWL("pet_bowl");

    private final String id;

    FeederKind(String id) {
        this.id = id;
    }

    public String id() {
        return id;
    }

    // The first block whose group holds the animal's species.
    public static Optional<FeederKind> of(EntityAnimal animal) {
        String species = Species.id(animal);
        for (FeederKind kind : values()) {
            if (FeederGroups.species(kind).contains(species)) {
                return Optional.of(kind);
            }
        }
        return Optional.empty();
    }
}
