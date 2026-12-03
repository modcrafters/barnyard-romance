package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults.Birth;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

// Built-in defaults for vanilla's species, and for other mods' species the defaults their compat providers registered
// (FeatureSpecies.speciesDefaults; nothing before the features are installed). A user's species entry beats these.
final class SpeciesPresets {
    static final class Preset {
        private final Range pregnancyTicks;
        private final Range litter;

        Preset(Range pregnancyTicks, Range litter) {
            this.pregnancyTicks = pregnancyTicks;
            this.litter = litter;
        }

        public Range pregnancyTicks() {
            return pregnancyTicks;
        }

        public Range litter() {
            return litter;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Preset)) {
                return false;
            }
            Preset other = (Preset) o;
            return Objects.equals(pregnancyTicks, other.pregnancyTicks) && Objects.equals(litter, other.litter);
        }

        @Override
        public int hashCode() {
            return Objects.hash(pregnancyTicks, litter);
        }

        @Override
        public String toString() {
            return "Preset[pregnancyTicks=" + pregnancyTicks + ", litter=" + litter + "]";
        }
    }

    private static final Map<String, Birth> BIRTHS = Jdk.mapOfEntries(
            Jdk.entry("minecraft:cow", Birth.CATTLE),
            Jdk.entry("minecraft:mooshroom", Birth.CATTLE),
            Jdk.entry("minecraft:horse", Birth.EQUINE),
            Jdk.entry("minecraft:donkey", Birth.EQUINE),
            Jdk.entry("minecraft:llama", Birth.CATTLE),
            Jdk.entry("minecraft:trader_llama", Birth.CATTLE),
            Jdk.entry("minecraft:camel", Birth.EQUINE),
            Jdk.entry("minecraft:sheep", Birth.SMALL_HERD),
            Jdk.entry("minecraft:goat", Birth.SMALL_HERD),
            Jdk.entry("minecraft:pig", Birth.HOG),
            Jdk.entry("minecraft:rabbit", Birth.of(12_000, 18_000, 2, 5)),
            Jdk.entry("minecraft:wolf", Birth.PREDATOR),
            Jdk.entry("minecraft:fox", Birth.PREDATOR),
            Jdk.entry("minecraft:cat", Birth.PREDATOR),
            Jdk.entry("minecraft:ocelot", Birth.PREDATOR),
            Jdk.entry("minecraft:panda", Birth.BEAR),
            Jdk.entry("minecraft:polar_bear", Birth.BEAR),
            Jdk.entry("minecraft:hoglin", Birth.of(30_000, 36_000, 2, 3))
    );

    private SpeciesPresets() {
    }

    static Preset get(String speciesId) {
        Birth birth = BIRTHS.get(speciesId);
        if (birth == null) {
            birth = FeatureSpecies.speciesDefaults(speciesId).map(SpeciesDefaults::birth).orElse(null);
        }
        return birth == null ? null : new Preset(birth.pregnancyTicks(), birth.litter());
    }

    // Animals that shearing turns into another animal for good, and what into.
    static Optional<String> shearsInto(String speciesId) {
        if ("minecraft:mooshroom".equals(speciesId)) {
            return Optional.of("minecraft:cow");
        }
        return FeatureSpecies.speciesDefaults(speciesId).flatMap(SpeciesDefaults::shearsInto);
    }

    // Birds that lay eggs instead of giving birth.
    static EggSettings eggs(String speciesId) {
        if ("minecraft:chicken".equals(speciesId)) {
            return EggSettings.CHICKEN;
        }
        return FeatureSpecies.speciesDefaults(speciesId).map(SpeciesDefaults::eggs).orElse(EggSettings.NONE);
    }

    // Livestock males fight their rivals; pets, hunters and everything else are left out unless a species entry says.
    private static final Set<String> FIGHTERS = Jdk.setOf(
            "minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:goat", "minecraft:pig", "minecraft:rabbit",
            "minecraft:chicken");

    static boolean fights(String speciesId) {
        return FIGHTERS.contains(speciesId) || FeatureSpecies.speciesDefaults(speciesId).map(SpeciesDefaults::fights).orElse(false);
    }

    // Animals that stay wild under their mod's own feeding, so familiarity tames them. No vanilla animal does.
    static boolean tames(String speciesId) {
        return FeatureSpecies.speciesDefaults(speciesId).map(SpeciesDefaults::tames).orElse(false);
    }

    // The item tag of food the species' own mod tames with. Familiarity tames them instead, so the mod's food is turned
    // down (FamiliarityActions.blocksVanillaTaming).
    static Optional<String> tamingFoodTag(String speciesId) {
        return FeatureSpecies.speciesDefaults(speciesId).flatMap(SpeciesDefaults::tamingFoodTag);
    }

    private static final String BUCKET = "minecraft:bucket";
    private static final List<MilkEntry> COW_MILK = Jdk.listOf(new MilkEntry(BUCKET, "minecraft:milk_bucket", null));
    private static final List<MilkEntry> GOAT_MILK = Jdk.listOf(new MilkEntry(BUCKET, "barnyard_romance:goat_milk_bucket", null));
    private static final List<MilkEntry> SHEEP_MILK = Jdk.listOf(new MilkEntry(BUCKET, "barnyard_romance:sheep_milk_bucket", null));

    // Built-in milking: which items milk the species and what they become. A species entry's own list replaces it.
    private static final Map<String, List<MilkEntry>> MILK = Jdk.mapOfEntries(
            Jdk.entry("minecraft:cow", COW_MILK),
            Jdk.entry("minecraft:mooshroom", COW_MILK),
            Jdk.entry("minecraft:goat", GOAT_MILK),
            Jdk.entry("minecraft:sheep", SHEEP_MILK));

    // The species' own entries (vanilla's, or its mod's defaults), then any other mod's extra entries for it.
    static List<MilkEntry> milk(String speciesId) {
        List<MilkEntry> own = MILK.get(speciesId);
        if (own == null) {
            own = FeatureSpecies.speciesDefaults(speciesId).map(SpeciesDefaults::milk).orElse(Collections.emptyList());
        }
        List<MilkEntry> extra = FeatureSpecies.extraMilk(speciesId);
        if (extra.isEmpty()) {
            return own;
        }
        List<MilkEntry> all = new ArrayList<>(own);
        all.addAll(extra);
        return Jdk.copyOf(all);
    }

    // Bowls give stew from the mooshroom (mushroom stew) and any species whose mod's defaults say so; a species entry's
    // "stew" puts that existing bowl interaction under the rules (or leaves it to the mod), it doesn't make an animal
    // give stew.
    static boolean stew(String speciesId) {
        return "minecraft:mooshroom".equals(speciesId)
                || FeatureSpecies.speciesDefaults(speciesId).map(SpeciesDefaults::stew).orElse(false);
    }

    // Every item a built-in entry milks with: vanilla's rows, the mods' defaults and their extra entries.
    static Set<String> milkingItems() {
        Set<String> items = new LinkedHashSet<>();
        MILK.values().forEach(entries -> entries.forEach(entry -> items.add(entry.bucket())));
        FeatureSpecies.allSpeciesDefaults().forEach(species -> species.milk().forEach(entry -> items.add(entry.bucket())));
        FeatureSpecies.allExtraMilk().values().forEach(entries -> entries.forEach(entry -> items.add(entry.bucket())));
        return items;
    }
}
