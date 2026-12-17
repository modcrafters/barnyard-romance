package net.modcrafters.minecraft.barnyardromance;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.modcrafters.minecraft.barnyardromance.pail.PailTints;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.Reader;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The mod's block states and models as the 1.12.2 jar has them, the shared ones included, resolved the way 1.12.2 does:
// a block state's model "ns:x" is models/block/x.json (the newer versions write "ns:block/x"), a model's parent "ns:x"
// is models/x.json, and a texture "ns:x" is textures/x.png. Only the mod's own names are checked; Minecraft's assets
// aren't on the test classpath. The server scenarios never load models, so a wrong name would only show in the game.
class ModelFilesTest {
    private static final String NAMESPACE = "barnyard_romance";

    @Test
    void everyModelAndTextureTheModNamesIsInTheJar() throws IOException, URISyntaxException {
        URL url = ModelFilesTest.class.getResource("/assets/" + NAMESPACE + "/blockstates");
        assertNotNull(url, "no block states on the test classpath");
        Path assets = Paths.get(url.toURI()).getParent();
        List<String> missing = new ArrayList<>();

        List<Path> blockStates = list(assets.resolve("blockstates"));
        assertFalse(blockStates.isEmpty(), "no block states in " + assets);
        for (Path file : blockStates) {
            JsonObject state = read(file);
            // A variants file names a model for each state; a multipart file applies one or more for each part.
            if (state.has("variants")) {
                for (Map.Entry<String, JsonElement> variant : state.getAsJsonObject("variants").entrySet()) {
                    checkModels(assets, variant.getValue(), file.getFileName() + " " + variant.getKey(), missing);
                }
            }
            if (state.has("multipart")) {
                int part = 0;
                for (JsonElement each : state.getAsJsonArray("multipart")) {
                    checkModels(assets, each.getAsJsonObject().get("apply"), file.getFileName() + " part " + part++, missing);
                }
            }
            assertTrue(state.has("variants") || state.has("multipart"), file.getFileName() + " has neither variants nor multipart");
        }

        List<Path> models = list(assets.resolve("models"));
        assertTrue(models.size() >= 4, "found only " + models + " in " + assets.resolve("models"));
        for (Path file : models) {
            JsonObject model = read(file);
            String where = assets.relativize(file).toString().replace('\\', '/');
            if (model.has("parent")) {
                check(assets, model.get("parent").getAsString(), "models/", ".json", where + " parent", missing);
            }
            if (model.has("textures")) {
                for (Map.Entry<String, JsonElement> texture : model.getAsJsonObject("textures").entrySet()) {
                    String name = texture.getValue().getAsString();
                    if (!name.startsWith("#")) {
                        check(assets, name, "textures/", ".png", where + " " + texture.getKey(), missing);
                    }
                }
            }
        }
        assertTrue(missing.isEmpty(), "names 1.12.2 can't find:\n  " + String.join("\n  ", missing));
    }

    // The shared sheep milk bucket model layers vanilla's milk bucket under its own; 1.12.2 names that texture
    // items/bucket_milk (build.gradle rewrites it).
    @Test
    void theSheepMilkBucketUsesVanillas1122MilkTexture() throws IOException, URISyntaxException {
        URL url = ModelFilesTest.class.getResource("/assets/" + NAMESPACE + "/models/item/sheep_milk_bucket.json");
        assertNotNull(url, "no sheep milk bucket model on the test classpath");
        JsonObject textures = read(Paths.get(url.toURI())).getAsJsonObject("textures");
        assertEquals("minecraft:items/bucket_milk", textures.get("layer0").getAsString());
    }

    // The newer versions tint the metal pails in their item model definitions (items/*.json), which 1.12.2 doesn't read:
    // ClientModels tints them with PailTints, which must match.
    @Test
    void theMetalPailsTintsMatchTheSharedDefinitions() throws IOException {
        Path items = Paths.get("../../src/main/resources/assets/" + NAMESPACE + "/items");
        assertEquals(PailTints.COPPER, defaultTint(items.resolve("copper_pail.json")));
        assertEquals(PailTints.IRON, defaultTint(items.resolve("iron_pail.json")));
    }

    private static int defaultTint(Path definition) throws IOException {
        JsonObject tint = read(definition).getAsJsonObject("model").getAsJsonArray("tints").get(0).getAsJsonObject();
        return tint.get("default").getAsInt() & 0xFFFFFF;
    }

    private static void checkModels(Path assets, JsonElement models, String where, List<String> missing) {
        for (JsonElement option : models.isJsonArray() ? models.getAsJsonArray() : single(models)) {
            check(assets, option.getAsJsonObject().get("model").getAsString(), "models/block/", ".json", where, missing);
        }
    }

    private static void check(Path assets, String name, String folder, String extension, String where, List<String> missing) {
        int colon = name.indexOf(':');
        if (colon < 0 || !name.substring(0, colon).equals(NAMESPACE)) {
            return;
        }
        String path = folder + name.substring(colon + 1) + extension;
        if (!Files.isRegularFile(assets.resolve(path))) {
            missing.add(where + ": " + name + " -> " + path);
        }
    }

    private static List<JsonElement> single(JsonElement element) {
        List<JsonElement> list = new ArrayList<>();
        list.add(element);
        return list;
    }

    private static List<Path> list(Path folder) throws IOException {
        try (Stream<Path> files = Files.walk(folder)) {
            return files.filter(path -> path.toString().endsWith(".json")).sorted().collect(Collectors.toList());
        }
    }

    private static JsonObject read(Path file) throws IOException {
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            return new JsonParser().parse(reader).getAsJsonObject();
        }
    }
}
