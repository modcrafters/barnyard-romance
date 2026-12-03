package net.modcrafters.minecraft.barnyardromance.core.config;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;

// What the installed features add to the species the config knows: species they track by default, their defaults, and
// extra milk entries. FeaturesRepository installs its feature set here at start-up, so the config can read them without
// depending on the features. Before that, and in unit tests that load the config without features, there are none.
public final class FeatureSpecies {
    public interface Source {
        boolean trackedByDefault(String speciesId);

        Optional<SpeciesDefaults> speciesDefaults(String speciesId);

        List<SpeciesDefaults> allSpeciesDefaults();

        List<MilkEntry> extraMilk(String speciesId);

        Map<String, List<MilkEntry>> allExtraMilk();
    }

    private static volatile Source source;

    private FeatureSpecies() {
    }

    public static void install(Source installed) {
        source = installed;
    }

    public static boolean trackedByDefault(String speciesId) {
        Source installed = source;
        return installed != null && installed.trackedByDefault(speciesId);
    }

    // Empty for a species no feature gives defaults: vanilla's are in SpeciesPresets.
    public static Optional<SpeciesDefaults> speciesDefaults(String speciesId) {
        Source installed = source;
        return installed == null ? Optional.<SpeciesDefaults>empty() : installed.speciesDefaults(speciesId);
    }

    public static List<SpeciesDefaults> allSpeciesDefaults() {
        Source installed = source;
        return installed == null ? Collections.<SpeciesDefaults>emptyList() : installed.allSpeciesDefaults();
    }

    // Empty for a species no feature adds milk entries to.
    public static List<MilkEntry> extraMilk(String speciesId) {
        Source installed = source;
        return installed == null ? Collections.<MilkEntry>emptyList() : installed.extraMilk(speciesId);
    }

    public static Map<String, List<MilkEntry>> allExtraMilk() {
        Source installed = source;
        return installed == null ? Collections.<String, List<MilkEntry>>emptyMap() : installed.allExtraMilk();
    }
}
