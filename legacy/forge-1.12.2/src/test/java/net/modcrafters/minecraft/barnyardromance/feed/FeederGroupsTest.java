package net.modcrafters.minecraft.barnyardromance.feed;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FeederGroupsTest {
    @Test
    void readsPlainAndOptionalIdsInOrder() {
        String json = "{\"values\": [\"minecraft:cow\", {\"id\": \"meadow:wooly_cow\", \"required\": false}, \"minecraft:cow\"]}";
        assertEquals(Arrays.asList("minecraft:cow", "meadow:wooly_cow"), FeederGroups.parse(json));
    }

    // The newer versions' tag files ship in the jar; 1.12.2's ocelot is the cat (see Species).
    @Test
    void theJarHoldsEveryBlocksGroup() {
        FeederGroups.load(Paths.get("no-such-config-folder"));
        assertTrue(FeederGroups.species(FeederKind.MANGER).containsAll(Arrays.asList("minecraft:cow", "minecraft:sheep", "minecraft:horse")));
        assertTrue(FeederGroups.species(FeederKind.BIRD_FEEDER).contains("minecraft:chicken"));
        assertTrue(FeederGroups.species(FeederKind.FEEDER).contains("minecraft:pig"));
        assertTrue(FeederGroups.species(FeederKind.TROUGH).contains("minecraft:rabbit"));
        assertTrue(FeederGroups.species(FeederKind.PET_BOWL).containsAll(Arrays.asList("minecraft:wolf", "minecraft:cat")));
    }

    @Test
    void theTooltipPutsFourNamesToALine() {
        assertEquals(Arrays.asList("Cow, Mooshroom, Sheep, Horse,", "Donkey, Mule"),
                FeederBlockItem.lines(Arrays.asList("Cow", "Mooshroom", "Sheep", "Horse", "Donkey", "Mule")));
        assertEquals(Arrays.asList("Wolf"), FeederBlockItem.lines(Arrays.asList("Wolf")));
    }
}
