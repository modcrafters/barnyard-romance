package net.modcrafters.minecraft.barnyardromance.food;

import net.modcrafters.minecraft.barnyardromance.food.api.FoodEffects;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// One food file: which animals it is for (by species or diet), which items, and what they do.
public final class FoodFile {
    private final List<String> species;
    private final List<String> diets;
    private final List<ItemMatch> items;
    private final boolean superfood;
    private final FoodEffects effects;

    public FoodFile(List<String> species, List<String> diets, List<ItemMatch> items, boolean superfood,
            FoodEffects effects) {
        species = Jdk.copyOf(species);
        diets = Jdk.copyOf(diets);
        items = Jdk.copyOf(items);
        this.species = species;
        this.diets = diets;
        this.items = items;
        this.superfood = superfood;
        this.effects = effects;
    }

    public boolean appliesTo(String speciesId, String dietId) {
        return species.contains(speciesId) || dietId != null && diets.contains(dietId);
    }

    public List<String> species() {
        return species;
    }

    public List<String> diets() {
        return diets;
    }

    public List<ItemMatch> items() {
        return items;
    }

    public boolean superfood() {
        return superfood;
    }

    public FoodEffects effects() {
        return effects;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FoodFile)) {
            return false;
        }
        FoodFile other = (FoodFile) o;
        return Objects.equals(species, other.species)
                && Objects.equals(diets, other.diets)
                && Objects.equals(items, other.items)
                && superfood == other.superfood
                && Objects.equals(effects, other.effects);
    }

    @Override
    public int hashCode() {
        return Objects.hash(species, diets, items, superfood, effects);
    }

    @Override
    public String toString() {
        return "FoodFile[species=" + species + ", diets=" + diets + ", items=" + items + ", superfood=" + superfood + ", effects=" + effects + "]";
    }
}
