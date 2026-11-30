package net.modcrafters.minecraft.barnyardromance.advancement;

import net.modcrafters.minecraft.barnyardromance.BarnyardFeatures;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

// Every species' breeding ladder as Ladders gives it today, written out as literals. Moving a mod's ladders into its
// compat provider must leave every one of these as it is.
class LaddersSnapshotTest {
    private static Map<String, Optional<String>> expected() {
        Map<String, Optional<String>> all = new LinkedHashMap<>();
        for (String own : new String[]{"cow", "mooshroom", "sheep", "pig", "goat", "horse", "llama", "camel", "rabbit", "chicken"}) {
            all.put("minecraft:" + own, Optional.of(own));
        }
        all.put("minecraft:donkey", Optional.of("horse"));
        all.put("minecraft:mule", Optional.of("horse"));
        all.put("minecraft:trader_llama", Optional.of("llama"));
        for (String none : new String[]{"wolf", "fox", "cat", "ocelot", "panda", "polar_bear", "hoglin"}) {
            all.put("minecraft:" + none, Optional.empty());
        }
        all.put("naturalist:deer", Optional.of("deer"));
        all.put("naturalist:boar", Optional.of("boar"));
        all.put("naturalist:duck", Optional.of("duck"));
        all.put("naturalist:turkey", Optional.of("turkey"));
        all.put("naturalist:ostrich", Optional.of("ostrich"));
        all.put("naturalist:bear", Optional.empty());
        all.put("untitledduckmod:duck", Optional.of("duck"));
        all.put("untitledduckmod:goose", Optional.of("goose"));
        all.put("friendsandfoes:moobloom", Optional.of("moobloom"));
        all.put("meadow:water_buffalo", Optional.of("water_buffalo"));
        all.put("meadow:wooly_cow", Optional.of("wooly_cow"));
        all.put("autumnity:turkey", Optional.of("turkey"));
        all.put("environmental:duck", Optional.of("duck"));
        all.put("environmental:yak", Optional.of("yak"));
        all.put("environmental:slabfish", Optional.empty());
        all.put("examplemod:thing", Optional.empty());
        return all;
    }

    @BeforeAll
    static void installFeatures() {
        BarnyardFeatures.ensureInstalled();
    }

    @Test
    void everySpeciesKeepsTodaysLadder() {
        expected().forEach((id, ladder) -> assertEquals(ladder, Ladders.ladderFor(id), id));
    }
}
