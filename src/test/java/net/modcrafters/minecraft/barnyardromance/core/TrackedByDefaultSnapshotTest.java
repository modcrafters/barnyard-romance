package net.modcrafters.minecraft.barnyardromance.core;

import net.modcrafters.minecraft.barnyardromance.BarnyardFeatures;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Which other mods' species the features track without a config entry, written out as literals. Naturalist's deer has
// birth presets but isn't tracked by default. Moving the mods' features into compat providers must keep every answer.
class TrackedByDefaultSnapshotTest {
    private static Map<String, Boolean> expected() {
        Map<String, Boolean> all = new LinkedHashMap<>();
        all.put("naturalist:deer", false);
        all.put("naturalist:boar", true);
        all.put("naturalist:duck", true);
        all.put("naturalist:turkey", true);
        all.put("naturalist:ostrich", true);
        all.put("naturalist:bear", false);
        all.put("untitledduckmod:duck", true);
        all.put("untitledduckmod:goose", true);
        all.put("friendsandfoes:moobloom", true);
        all.put("friendsandfoes:crab", false);
        all.put("meadow:water_buffalo", true);
        all.put("meadow:wooly_cow", true);
        all.put("autumnity:turkey", true);
        all.put("autumnity:snail", false);
        all.put("environmental:duck", true);
        all.put("environmental:yak", true);
        all.put("environmental:deer", false);
        all.put("minecraft:cow", false);
        all.put("examplemod:thing", false);
        return all;
    }

    @BeforeAll
    static void installFeatures() {
        BarnyardFeatures.ensureInstalled();
    }

    @Test
    void everySpeciesKeepsWhetherItIsTrackedByDefault() {
        expected().forEach((id, tracked) -> assertEquals(tracked, FeaturesRepository.trackedByDefault(id), id));
    }
}
