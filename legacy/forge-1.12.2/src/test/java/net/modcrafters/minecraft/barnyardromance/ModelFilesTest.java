package net.modcrafters.minecraft.barnyardromance;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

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
            for (Map.Entry<String, JsonElement> variant : read(file).getAsJsonObject("variants").entrySet()) {
                for (JsonElement option : variant.getValue().isJsonArray() ? variant.getValue().getAsJsonArray() : single(variant.getValue())) {
                    String model = option.getAsJsonObject().get("model").getAsString();
                    check(assets, model, "models/block/", ".json", file.getFileName() + " " + variant.getKey(), missing);
                }
            }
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
