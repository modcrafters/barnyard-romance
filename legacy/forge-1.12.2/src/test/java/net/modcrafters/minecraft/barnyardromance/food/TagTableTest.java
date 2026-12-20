package net.modcrafters.minecraft.barnyardromance.food;

import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The 1.12.2 tag table: items by id and metadata, nested tags, ore names, fluids, and a pack's overrides.
class TagTableTest {
    private static final List<String> NO_ORES = Collections.emptyList();

    private static final TagTable TABLE = TagTable.parse("{"
            + "\"c:crops\": {\"items\": [\"minecraft:wheat\", \"minecraft:dye@3\"], \"ore\": [\"crop*\"]},"
            + "\"c:foods/fruit\": {\"items\": [\"apple\"], \"ore\": [\"listAllfruit\"]},"
            + "\"barnyard_romance:contains_meat\": {\"items\": [\"#barnyard_romance:contains_fish\", \"minecraft:beef\"]},"
            + "\"barnyard_romance:contains_fish\": {\"items\": [\"minecraft:fish\", \"#barnyard_romance:contains_meat\"]}"
            + "}");

    @Test
    void anItemMatchesWhateverItsMetadata() {
        assertTrue(TABLE.matches("c:crops", "minecraft:wheat", 0, NO_ORES));
        assertTrue(TABLE.matches("c:crops", "minecraft:wheat", 7, NO_ORES));
        assertTrue(TABLE.matches("c:foods/fruit", "minecraft:apple", 0, NO_ORES));
    }

    @Test
    void anItemWithMetadataMatchesOnlyThatOne() {
        assertTrue(TABLE.matches("c:crops", "minecraft:dye", 3, NO_ORES));
        assertFalse(TABLE.matches("c:crops", "minecraft:dye", 15, NO_ORES));
    }

    @Test
    void oreNamesMatchExactlyOrByPrefix() {
        assertTrue(TABLE.matches("c:foods/fruit", "harvestcraft:mangoitem", 0, Arrays.asList("cropMango", "listAllfruit")));
        assertFalse(TABLE.matches("c:foods/fruit", "harvestcraft:mangoitem", 0, Collections.singletonList("listAllfruits")));
        assertTrue(TABLE.matches("c:crops", "harvestcraft:mangoitem", 0, Collections.singletonList("cropMango")));
        assertFalse(TABLE.matches("c:crops", "minecraft:stick", 0, Collections.singletonList("stickWood")));
    }

    @Test
    void nestedTagsMatchAndALoopEnds() {
        assertTrue(TABLE.matches("barnyard_romance:contains_meat", "minecraft:fish", 1, NO_ORES));
        assertTrue(TABLE.matches("barnyard_romance:contains_fish", "minecraft:beef", 0, NO_ORES));
        assertFalse(TABLE.matches("barnyard_romance:contains_meat", "minecraft:apple", 0, NO_ORES));
    }

    @Test
    void aListingHoldsItsNestedTagsOnce() {
        TagTable.Listing meat = TABLE.list("barnyard_romance:contains_meat");
        assertEquals(Arrays.asList("minecraft:beef", "minecraft:fish"), meat.items());
        TagTable.Listing crops = TABLE.list("c:crops");
        assertEquals(Arrays.asList("minecraft:wheat", "minecraft:dye@3"), crops.items());
        assertEquals(Collections.singletonList("crop*"), crops.ore());
        assertTrue(TABLE.list("c:unknown").items().isEmpty());
    }

    @Test
    void aTagListsFluidsByName() {
        TagTable table = TagTable.parse("{"
                + "\"barnyard_romance:pail_fluids\": {\"items\": [\"#c:milk\"], \"fluids\": [\"sheep_milk\"]},"
                + "\"c:milk\": {\"fluids\": [\"milk\", \"sheep_milk\"]}"
                + "}");
        assertEquals(Arrays.asList("sheep_milk", "milk"), table.list("barnyard_romance:pail_fluids").fluids());
        assertFalse(table.matches("barnyard_romance:pail_fluids", "milk", 0, NO_ORES));
    }

    @Test
    void anUnknownTagMatchesNothing() {
        assertFalse(TABLE.knows("c:foods/bread"));
        assertFalse(TABLE.matches("c:foods/bread", "minecraft:bread", 0, NO_ORES));
    }

    @Test
    void anOverrideReplacesThatTagOnly() {
        TagTable pack = TABLE.overriddenBy(TagTable.parse("{\"#c:crops\": {\"items\": [\"minecraft:potato\"]}}"));

        assertTrue(pack.matches("c:crops", "minecraft:potato", 0, NO_ORES));
        assertFalse(pack.matches("c:crops", "minecraft:wheat", 0, NO_ORES));
        assertTrue(pack.matches("c:foods/fruit", "minecraft:apple", 0, NO_ORES));
    }

    @Test
    void aNestedTagNobodyDefinesIsReported() {
        TagTable table = TagTable.parse("{\"a:b\": {\"items\": [\"#c:missing\"]}}");

        assertEquals(Collections.singleton("c:missing"), table.missingNested());
    }

    @Test
    void badEntriesAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> TagTable.parse("{\"a:b\": {\"items\": [\"minecraft:dye@x\"]}}"));
        assertThrows(IllegalArgumentException.class, () -> TagTable.parse("{\"a:b\": {\"items\": \"minecraft:dye\"}}"));
        assertThrows(IllegalArgumentException.class, () -> TagTable.parse("{\"a:b\": {\"items\": [\"Not An Id\"]}}"));
        assertThrows(IllegalArgumentException.class, () -> TagTable.parse("[]"));
    }
}
