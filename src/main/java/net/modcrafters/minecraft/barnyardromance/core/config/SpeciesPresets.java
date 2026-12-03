package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults.Birth;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

// Built-in defaults for vanilla's species, and for other mods' species the defaults their compat providers registered
// (FeaturesRepository.speciesDefaults; nothing before the features are installed). A user's species entry beats these.
final class SpeciesPresets {
    record Preset(Range pregnancyTicks, Range litter) {
    }

    private static final Map<String, Birth> BIRTHS = Map.ofEntries(
            Map.entry("minecraft:cow", Birth.CATTLE),
            Map.entry("minecraft:mooshroom", Birth.CATTLE),
            Map.entry("minecraft:horse", Birth.EQUINE),
            Map.entry("minecraft:donkey", Birth.EQUINE),
            Map.entry("minecraft:llama", Birth.CATTLE),
            Map.entry("minecraft:trader_llama", Birth.CATTLE),
            Map.entry("minecraft:camel", Birth.EQUINE),
            Map.entry("minecraft:sheep", Birth.SMALL_HERD),
            Map.entry("minecraft:goat", Birth.SMALL_HERD),
            Map.entry("minecraft:pig", Birth.HOG),
            Map.entry("minecraft:rabbit", Birth.of(12_000, 18_000, 2, 5)),
            Map.entry("minecraft:wolf", Birth.PREDATOR),
            Map.entry("minecraft:fox", Birth.PREDATOR),
            Map.entry("minecraft:cat", Birth.PREDATOR),
            Map.entry("minecraft:ocelot", Birth.PREDATOR),
            Map.entry("minecraft:panda", Birth.BEAR),
            Map.entry("minecraft:polar_bear", Birth.BEAR),
            Map.entry("minecraft:hoglin", Birth.of(30_000, 36_000, 2, 3))
    );

    private SpeciesPresets() {
    }

    static Preset get(String speciesId) {
        Birth birth = BIRTHS.get(speciesId);
        if (birth == null) {
            birth = FeaturesRepository.speciesDefaults(speciesId).map(SpeciesDefaults::birth).orElse(null);
        }
        return birth == null ? null : new Preset(birth.pregnancyTicks(), birth.litter());
    }

    // Animals that shearing turns into another animal for good, and what into.
    static Optional<String> shearsInto(String speciesId) {
        if ("minecraft:mooshroom".equals(speciesId)) {
            return Optional.of("minecraft:cow");
        }
        return FeaturesRepository.speciesDefaults(speciesId).flatMap(SpeciesDefaults::shearsInto);
    }

    // Birds that lay eggs instead of giving birth.
    static EggSettings eggs(String speciesId) {
        if ("minecraft:chicken".equals(speciesId)) {
            return EggSettings.CHICKEN;
        }
        return FeaturesRepository.speciesDefaults(speciesId).map(SpeciesDefaults::eggs).orElse(EggSettings.NONE);
    }

    // Livestock males fight their rivals; pets, hunters and everything else are left out unless a species entry says.
    private static final Set<String> FIGHTERS = Set.of(
            "minecraft:cow", "minecraft:mooshroom", "minecraft:sheep", "minecraft:goat", "minecraft:pig", "minecraft:rabbit",
            "minecraft:chicken");

    static boolean fights(String speciesId) {
        return FIGHTERS.contains(speciesId) || FeaturesRepository.speciesDefaults(speciesId).map(SpeciesDefaults::fights).orElse(false);
    }

    // Animals that stay wild under their mod's own feeding, so familiarity tames them. No vanilla animal does.
    static boolean tames(String speciesId) {
        return FeaturesRepository.speciesDefaults(speciesId).map(SpeciesDefaults::tames).orElse(false);
    }

    // The item tag of food the species' own mod tames with. Familiarity tames them instead, so the mod's food is turned
    // down (FamiliarityActions.blocksVanillaTaming).
    static Optional<String> tamingFoodTag(String speciesId) {
        return FeaturesRepository.speciesDefaults(speciesId).flatMap(SpeciesDefaults::tamingFoodTag);
    }

    private static final String BUCKET = "minecraft:bucket";
    private static final List<MilkEntry> COW_MILK = List.of(new MilkEntry(BUCKET, "minecraft:milk_bucket", null));
    private static final List<MilkEntry> GOAT_MILK = List.of(new MilkEntry(BUCKET, "barnyard_romance:goat_milk_bucket", null));
    private static final List<MilkEntry> SHEEP_MILK = List.of(new MilkEntry(BUCKET, "barnyard_romance:sheep_milk_bucket", null));

    // Built-in milking: which items milk the species and what they become. A species entry's own list replaces it.
    private static final Map<String, List<MilkEntry>> MILK = Map.of(
            "minecraft:cow", COW_MILK,
            "minecraft:mooshroom", COW_MILK,
            "minecraft:goat", GOAT_MILK,
            "minecraft:sheep", SHEEP_MILK);

    // The species' own entries (vanilla's, or its mod's defaults), then any other mod's extra entries for it.
    static List<MilkEntry> milk(String speciesId) {
        List<MilkEntry> own = MILK.get(speciesId);
        if (own == null) {
            own = FeaturesRepository.speciesDefaults(speciesId).map(SpeciesDefaults::milk).orElse(List.of());
        }
        List<MilkEntry> extra = FeaturesRepository.extraMilk(speciesId);
        if (extra.isEmpty()) {
            return own;
        }
        List<MilkEntry> all = new ArrayList<>(own);
        all.addAll(extra);
        return List.copyOf(all);
    }

    // Bowls give stew from the mooshroom (mushroom stew) and any species whose mod's defaults say so; a species entry's
    // "stew" puts that existing bowl interaction under the rules (or leaves it to the mod), it doesn't make an animal
    // give stew.
    static boolean stew(String speciesId) {
        return "minecraft:mooshroom".equals(speciesId)
                || FeaturesRepository.speciesDefaults(speciesId).map(SpeciesDefaults::stew).orElse(false);
    }

    // Every item a built-in entry milks with: vanilla's rows, the mods' defaults and their extra entries.
    static Set<String> milkingItems() {
        Set<String> items = new LinkedHashSet<>();
        MILK.values().forEach(entries -> entries.forEach(entry -> items.add(entry.bucket())));
        FeaturesRepository.allSpeciesDefaults().forEach(species -> species.milk().forEach(entry -> items.add(entry.bucket())));
        FeaturesRepository.allExtraMilk().values().forEach(entries -> entries.forEach(entry -> items.add(entry.bucket())));
        return items;
    }
}
