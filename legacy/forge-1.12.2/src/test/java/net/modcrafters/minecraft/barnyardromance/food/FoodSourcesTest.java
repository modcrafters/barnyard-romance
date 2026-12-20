package net.modcrafters.minecraft.barnyardromance.food;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The diets, food files and tag table as the 1.12.2 jar ships them, and a pack's config folder overriding them.
class FoodSourcesTest {
    @Test
    void theJarShipsEveryDietAndFoodFile(@TempDir Path config) {
        FoodSources sources = FoodSources.load(config);

        assertTrue(sources.diets().containsKey("barnyard_romance:grazer"));
        assertTrue(sources.diets().containsKey("barnyard_romance:carnivore"));
        assertEquals(7, sources.diets().size());
        assertFalse(sources.foods().isEmpty());
    }

    @Test
    void theTagTableKnowsEveryTagTheShippedDataNames(@TempDir Path config) {
        assertEquals(Collections.emptySet(), FoodSources.load(config).unknownTags());
    }

    @Test
    void aConfigFileReplacesTheShippedOneOfTheSameName(@TempDir Path config) throws IOException {
        Files.createDirectories(config.resolve("diets"));
        write(config.resolve("diets/grazer.json"), "{\"species\": [\"minecraft:cow\"], \"eats\": [{\"items\": \"minecraft:stick\"}]}");
        write(config.resolve("diets/stickeater.json"), "{\"species\": [\"minecraft:pig\"], \"eats\": [{\"items\": \"minecraft:stick\"}]}");
        write(config.resolve("tags.json"), "{\"c:crops\": {\"items\": [\"minecraft:stick\"]}}");

        FoodSources sources = FoodSources.load(config);

        assertEquals(Collections.singletonList("minecraft:cow"), sources.diets().get("barnyard_romance:grazer").species());
        assertTrue(sources.diets().containsKey("barnyard_romance:stickeater"));
        assertTrue(sources.tags().matches("c:crops", "minecraft:stick", 0, Collections.<String>emptyList()));
        assertFalse(sources.tags().matches("c:crops", "minecraft:wheat", 0, Collections.<String>emptyList()));
        assertTrue(sources.tags().matches("c:foods/fruit", "minecraft:apple", 0, Collections.<String>emptyList()));
    }

    @Test
    void aBrokenConfigFileIsLeftOut(@TempDir Path config) throws IOException {
        Files.createDirectories(config.resolve("diets"));
        write(config.resolve("diets/broken.json"), "{ not json");
        write(config.resolve("tags.json"), "{ not json");

        FoodSources sources = FoodSources.load(config);

        assertFalse(sources.diets().containsKey("barnyard_romance:broken"));
        assertTrue(sources.tags().matches("c:crops", "minecraft:wheat", 0, Collections.<String>emptyList()));
    }

    private static void write(Path file, String text) throws IOException {
        Files.write(file, text.getBytes(StandardCharsets.UTF_8));
    }
}
