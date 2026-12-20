package net.modcrafters.minecraft.barnyardromance.food;

import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

// The diets, food files and tag table, read on 1.12.2, which has no data packs. The shipped ones are in the jar under
// data/barnyard_romance (diets and foods are the newer versions' own files, listed in food_index.txt by the build), and
// a pack overrides one by putting a file of the same name in config/barnyard_romance (diets/, foods/, tags.json); a new
// name there is added. Each diet's or food file's id is barnyard_romance:<its file name>. A file that won't parse is
// logged and left out, and a tag nothing defines is logged once.
public final class FoodSources {
    static final String JAR_ROOT = "/data/barnyard_romance/";

    private final Map<String, Diet> diets;
    private final List<FoodFile> foods;
    private final TagTable tags;

    private FoodSources(Map<String, Diet> diets, List<FoodFile> foods, TagTable tags) {
        this.diets = diets;
        this.foods = foods;
        this.tags = tags;
    }

    public static FoodSources load(Path configFolder) {
        Map<String, String> dietTexts = new TreeMap<>();
        Map<String, String> foodTexts = new TreeMap<>();
        String index = jar("food_index.txt");
        if (index == null) {
            Constants.LOG.error("The jar has no food index; animals only eat their vanilla foods");
        } else {
            for (String line : index.split("\n")) {
                String path = line.trim();
                if (path.isEmpty()) {
                    continue;
                }
                String text = jar(path);
                if (text == null) {
                    Constants.LOG.error("The jar lists {} but doesn't hold it", path);
                } else if (path.startsWith("diets/")) {
                    dietTexts.put(name(path), text);
                } else if (path.startsWith("foods/")) {
                    foodTexts.put(name(path), text);
                }
            }
        }
        dietTexts.putAll(folder(configFolder.resolve("diets")));
        foodTexts.putAll(folder(configFolder.resolve("foods")));

        Map<String, Diet> diets = new TreeMap<>();
        dietTexts.forEach((name, text) -> {
            try {
                diets.put(Constants.MOD_ID + ":" + name, FoodJson.diet(text));
            } catch (RuntimeException exception) {
                Constants.LOG.error("Diet {} won't load: {}", name, exception.getMessage());
            }
        });
        List<FoodFile> foods = new ArrayList<>();
        foodTexts.forEach((name, text) -> {
            try {
                foods.add(FoodJson.foodFile(text));
            } catch (RuntimeException exception) {
                Constants.LOG.error("Food file {} won't load: {}", name, exception.getMessage());
            }
        });
        TagTable tags = tagTable(configFolder.resolve("tags.json"));
        FoodSources sources = new FoodSources(Collections.unmodifiableMap(diets), Collections.unmodifiableList(foods), tags);
        for (String unknown : sources.unknownTags()) {
            Constants.LOG.warn("Tag #{} isn't in the 1.12.2 tag table, so it matches nothing", unknown);
        }
        return sources;
    }

    public Map<String, Diet> diets() {
        return diets;
    }

    public List<FoodFile> foods() {
        return foods;
    }

    public TagTable tags() {
        return tags;
    }

    // Tags the diets, the food files or the table's own tags name that the table doesn't hold.
    public Set<String> unknownTags() {
        Set<String> unknown = new TreeSet<>(tags.missingNested());
        List<ItemMatch> named = new ArrayList<>();
        for (Diet diet : diets.values()) {
            diet.eats().forEach(entry -> named.addAll(entry.items()));
            named.addAll(diet.refuses());
        }
        for (FoodFile food : foods) {
            named.addAll(food.items());
        }
        for (ItemMatch match : named) {
            if (match.tag() && !tags.knows(match.id())) {
                unknown.add(match.id());
            }
        }
        return unknown;
    }

    private static TagTable tagTable(Path override) {
        TagTable table = TagTable.EMPTY;
        String shipped = jar("tags.json");
        if (shipped == null) {
            Constants.LOG.error("The jar has no tag table; diets only match items they name");
        } else {
            table = TagTable.parse(shipped);
        }
        if (Files.isRegularFile(override)) {
            try {
                table = table.overriddenBy(TagTable.parse(new String(Files.readAllBytes(override), StandardCharsets.UTF_8)));
            } catch (IOException | RuntimeException exception) {
                Constants.LOG.error("{} won't load, so the shipped tag table is used: {}", override, exception.getMessage());
            }
        }
        return table;
    }

    private static Map<String, String> folder(Path folder) {
        Map<String, String> texts = new LinkedHashMap<>();
        if (!Files.isDirectory(folder)) {
            return texts;
        }
        try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : files) {
                texts.put(name(file.getFileName().toString()), new String(Files.readAllBytes(file), StandardCharsets.UTF_8));
            }
        } catch (IOException exception) {
            Constants.LOG.error("Failed to read {}", folder, exception);
        }
        return texts;
    }

    private static String name(String path) {
        String file = path.substring(path.lastIndexOf('/') + 1);
        return file.endsWith(".json") ? file.substring(0, file.length() - ".json".length()) : file;
    }

    private static String jar(String path) {
        try (InputStream in = FoodSources.class.getResourceAsStream(JAR_ROOT + path)) {
            if (in == null) {
                return null;
            }
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            for (int read; (read = in.read(buffer)) > 0; ) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            Constants.LOG.error("Failed to read {} from the jar", path, exception);
            return null;
        }
    }
}
