package net.modcrafters.minecraft.barnyardromance.food;

import net.modcrafters.minecraft.barnyardromance.core.Constants;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
//? if >=1.20.5 {
import net.minecraft.core.component.DataComponents;
//?}
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.PackType;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
//? if >=1.20.5 {
import net.minecraft.world.item.crafting.RecipeHolder;
//?}
//? if >=1.21.2 {
import net.minecraft.server.packs.metadata.pack.PackFormat;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
//?}

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;

// Runs FoodScan over the server's recipes and writes the result as a datapack for a pack maker to review.
public final class FoodScanRunner {
    public static final String PACK = "barnyard_romance_scan";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final TagKey<Item> FOODS = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "foods"));

    private FoodScanRunner() {
    }

    public record ScanSummary(int recipes, int items, int tags, Map<String, Integer> skippedByType, Path folder) {
    }

    public static Path defaultFolder(MinecraftServer server) {
        //? if >=1.20.5 {
        return server.getServerDirectory().resolve("barnyard_romance").resolve("scan");
        //?} else {
        /*return server.getServerDirectory().toPath().resolve("barnyard_romance").resolve("scan");
        *///?}
    }

    // Every group tag the loaded diets name (see FoodScan.groupTags), with its members today.
    public static Map<String, Set<String>> liveGroups() {
        Map<String, Set<String>> groups = new TreeMap<>();
        for (String group : FoodScan.groupTags(FoodData.diets().values())) {
            groups.put(group, members(group));
        }
        return groups;
    }

    public static ScanSummary run(MinecraftServer server, Map<String, Set<String>> groups, Path folder) throws IOException {
        Map<String, Integer> skipped = new TreeMap<>();
        List<FoodScan.ScanRecipe> recipes = new ArrayList<>();
        //? if >=1.21.2 {
        ContextMap context = SlotDisplayContext.fromLevel(server.overworld());
        //?}
        //? if >=1.20.5 {
        for (RecipeHolder<?> holder : server.getRecipeManager().getRecipes()) {
            Recipe<?> recipe = holder.value();
        //?} else {
        /*for (Recipe<?> recipe : server.getRecipeManager().getRecipes()) {
        *///?}
            String type = String.valueOf(BuiltInRegistries.RECIPE_TYPE.getKey(recipe.getType()));
            //? if >=1.21.2 {
            String result = result(recipe, context);
            if (recipe.isSpecial() || recipe.placementInfo().isImpossibleToPlace() || result == null) {
            //?} else {
            /*ItemStack output = recipe.getResultItem(server.registryAccess());
            String result = output.isEmpty() ? null : BuiltInRegistries.ITEM.getKey(output.getItem()).toString();
            if (recipe.isSpecial() || recipe.isIncomplete() || result == null) {
            *///?}
                skipped.merge(type, 1, Integer::sum);
                continue;
            }
            List<Set<String>> ingredients = new ArrayList<>();
            //? if >=1.21.2 {
            for (Ingredient ingredient : recipe.placementInfo().ingredients()) {
                Set<String> items = new HashSet<>();
                ingredient.items().forEach(item -> items.add(item.getRegisteredName()));
                ingredients.add(items);
            }
            recipes.add(new FoodScan.ScanRecipe(holder.id().identifier().toString(), type, result, ingredients));
            //?} else {
            /*// Shaped recipes list their blank slots as empty ingredients.
            for (Ingredient ingredient : recipe.getIngredients()) {
                if (ingredient.isEmpty()) {
                    continue;
                }
                Set<String> items = new HashSet<>();
                for (ItemStack stack : ingredient.getItems()) {
                    items.add(BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
                }
                ingredients.add(items);
            }
            *///?}
            //? if >=1.20.5 && <1.21.2 {
            /*recipes.add(new FoodScan.ScanRecipe(holder.id().toString(), type, result, ingredients));
            *///?} else if <1.20.5 {
            /*recipes.add(new FoodScan.ScanRecipe(recipe.getId().toString(), type, result, ingredients));
            *///?}
        }
        FoodScan.ScanResult result = FoodScan.run(recipes, groups, FoodScanRunner::isFood);
        int items = write(result, skipped, folder);
        int tags = (int) result.added().values().stream().filter(added -> !added.isEmpty()).count();
        return new ScanSummary(recipes.size(), items, tags, skipped, folder);
    }

    //? if >=1.21.2 {
    private static String result(Recipe<?> recipe, ContextMap context) {
        for (RecipeDisplay display : recipe.display()) {
            ItemStack stack = display.result().resolveForFirstStack(context);
            if (!stack.isEmpty()) {
                return BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
            }
        }
        return null;
    }
    //?}

    // Food is anything with a food component, anything tagged c:foods, or anything a diet eats.
    private static boolean isFood(String itemId) {
        //? if >=1.21.2 {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(itemId)));
        //?} else
        //ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(Identifier.parse(itemId)));
        //? if >=1.20.5 {
        if (stack.has(DataComponents.FOOD) || stack.is(FOODS)) {
        //?} else {
        /*if (stack.isEdible() || stack.is(FOODS)) {
        *///?}
            return true;
        }
        for (Diet diet : FoodData.diets().values()) {
            for (DietEntry entry : diet.eats()) {
                for (ItemMatch match : entry.items()) {
                    if (MinecraftItemFacts.matches(stack, match)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static Set<String> members(String tagId) {
        Set<String> items = new LinkedHashSet<>();
        for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(TagKey.create(Registries.ITEM, Identifier.parse(tagId)))) {
            //? if >=1.20.5 {
            items.add(item.getRegisteredName());
            //?} else {
            /*items.add(BuiltInRegistries.ITEM.getKey(item.value()).toString());
            *///?}
        }
        return items;
    }

    private static Path tagFile(Path pack, Identifier tag) {
        //? if >=1.20.5 {
        String folder = "item";
        //?} else {
        /*// Tag folders still have their plural names.
        String folder = "items";
        *///?}
        return pack.resolve("data").resolve(tag.getNamespace()).resolve("tags").resolve(folder).resolve(tag.getPath() + ".json");
    }

    // Deletes the tags the last scan wrote, which its report names: one this scan finds nothing for would go on tagging
    // its items. Anything else in the pack is its maker's own.
    private static void clearLastScan(Path folder) throws IOException {
        Path report = folder.resolve("report.json");
        if (!Files.exists(report)) {
            return;
        }
        JsonObject last;
        try {
            last = JsonParser.parseString(Files.readString(report, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (JsonParseException | IllegalStateException exception) {
            Constants.LOG.warn("Couldn't read the last food scan's report at {}, so its tags stay", report, exception);
            return;
        }
        Path pack = folder.resolve(PACK);
        for (String key : last.keySet()) {
            Identifier tag = key.startsWith("#") ? Identifier.tryParse(key.substring(1)) : null;
            if (tag != null) {
                Files.deleteIfExists(tagFile(pack, tag));
            }
        }
    }

    private static int write(FoodScan.ScanResult result, Map<String, Integer> skipped, Path folder) throws IOException {
        Path pack = folder.resolve(PACK);
        Files.createDirectories(pack);
        JsonObject meta = new JsonObject();
        meta.addProperty("description", "Barnyard Romance food tags found by /barnyard foods scan");
        //? if >=1.21.9 {
        PackFormat format = SharedConstants.getCurrentVersion().packVersion(PackType.SERVER_DATA);
        JsonArray version = new JsonArray();
        version.add(format.major());
        version.add(format.minor());
        meta.add("min_format", version);
        meta.add("max_format", version);
        //?} else
        //meta.addProperty("pack_format", SharedConstants.getCurrentVersion().getPackVersion(PackType.SERVER_DATA));
        JsonObject mcmeta = new JsonObject();
        mcmeta.add("pack", meta);
        Files.writeString(pack.resolve("pack.mcmeta"), GSON.toJson(mcmeta), StandardCharsets.UTF_8);

        clearLastScan(folder);
        JsonObject report = new JsonObject();
        int items = 0;
        for (Map.Entry<String, SortedSet<String>> group : result.added().entrySet()) {
            if (group.getValue().isEmpty()) {
                continue;
            }
            Identifier tag = Identifier.parse(group.getKey());
            JsonArray values = new JsonArray();
            JsonObject because = new JsonObject();
            for (String item : group.getValue()) {
                values.add(item);
                because.addProperty(item, result.because().get(item));
            }
            JsonObject tagFile = new JsonObject();
            tagFile.addProperty("replace", false);
            tagFile.add("values", values);
            Path file = tagFile(pack, tag);
            Files.createDirectories(file.getParent());
            Files.writeString(file, GSON.toJson(tagFile), StandardCharsets.UTF_8);
            report.add("#" + tag, because);
            items += group.getValue().size();
        }
        JsonObject unread = new JsonObject();
        skipped.forEach(unread::addProperty);
        report.add("skippedRecipeTypes", unread);
        Files.writeString(folder.resolve("report.json"), GSON.toJson(report), StandardCharsets.UTF_8);
        return items;
    }
}
