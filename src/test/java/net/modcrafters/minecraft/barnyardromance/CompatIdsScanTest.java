package net.modcrafters.minecraft.barnyardromance;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.compat.AnimalMods;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

// Every supported animal mod is one provider in compat, and only compat names it: feature code asks the installed
// features for a species' defaults instead of keeping its own table of mods. Comments count, since Stonecutter keeps the
// other versions' code in comments.
class CompatIdsScanTest {
    @Test
    void eachSupportedModIsOneProviderWithItsOwnId() {
        assertEquals(List.of("naturalist", "untitledduckmod", "friendsandfoes", "meadow", "autumnity", "environmental"),
                AnimalMods.all().stream().map(AnimalModCompat::modId).toList());
    }

    @Test
    void everyProvidersSpeciesIsInItsOwnNamespace() {
        for (AnimalModCompat mod : AnimalMods.all()) {
            for (SpeciesDefaults species : mod.species()) {
                assertTrue(species.speciesId().startsWith(mod.modId() + ":"), species.speciesId() + " in " + mod.modId());
            }
        }
    }

    @Test
    void noSupportedModIsNamedOutsideCompat() {
        Path root = SourceScan.repoRoot();
        List<Path> dirs = new ArrayList<>(List.of(root.resolve("src/main/java"), root.resolve(SourceScan.CORE)));
        dirs.addAll(SourceScan.versionSources(root));
        List<String> found = new ArrayList<>();
        for (Path sources : dirs) {
            for (Path file : SourceScan.javaFiles(sources)) {
                String name = SourceScan.modPath(sources, file);
                if (SourceScan.inLib(name) || name.startsWith("compat/")) {
                    continue;
                }
                int number = 0;
                for (String line : SourceScan.lines(file)) {
                    number++;
                    for (AnimalModCompat mod : AnimalMods.all()) {
                        if (line.contains("\"" + mod.modId() + ":") || line.contains("\"" + mod.modId() + "\"")) {
                            found.add(name + ":" + number + ": " + line.strip());
                        }
                    }
                }
            }
        }
        assertTrue(found.isEmpty(), () -> "move these into the mod's compat provider:\n" + String.join("\n", found));
    }
}
