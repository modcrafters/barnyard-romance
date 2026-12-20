package net.modcrafters.minecraft.barnyardromance.food;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// A reusable diet: the species it applies to by default, what it eats, and what it refuses.
public final class Diet {
    private final List<String> species;
    private final List<DietEntry> eats;
    private final List<ItemMatch> refuses;

    public Diet(List<String> species, List<DietEntry> eats, List<ItemMatch> refuses) {
        species = Jdk.copyOf(species);
        eats = Jdk.copyOf(eats);
        refuses = Jdk.copyOf(refuses);
        this.species = species;
        this.eats = eats;
        this.refuses = refuses;
    }

    public List<String> species() {
        return species;
    }

    public List<DietEntry> eats() {
        return eats;
    }

    public List<ItemMatch> refuses() {
        return refuses;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Diet)) {
            return false;
        }
        Diet other = (Diet) o;
        return Objects.equals(species, other.species)
                && Objects.equals(eats, other.eats)
                && Objects.equals(refuses, other.refuses);
    }

    @Override
    public int hashCode() {
        return Objects.hash(species, eats, refuses);
    }

    @Override
    public String toString() {
        return "Diet[species=" + species + ", eats=" + eats + ", refuses=" + refuses + "]";
    }
}
