package net.modcrafters.minecraft.barnyardromance;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.registries.IForgeRegistryModifiable;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 1.12.2 has no data packs, so a pack's recipes go in config/barnyard_romance/recipes as JSON files, written as a mod's
// own recipes are: any type Forge or a mod offers, such as barnyard_romance:pail_shaped, with "conditions" if wanted.
// Each registers as barnyard_romance:<file name>, so a file named after one of the mod's recipes, such as
// copper_pail.json, replaces it. Forge has loaded every mod's recipes and recipe types by now. A server's recipe that
// a player's game lacks still crafts there; the player's recipe book and JEI only show it if they have the file too.
public final class PackRecipes {
    private static Path folder;

    private PackRecipes() {
    }

    public static void load(Path configFolder) {
        folder = configFolder.resolve("recipes");
    }

    @SubscribeEvent
    public static void recipes(RegistryEvent.Register<IRecipe> event) {
        IForgeRegistryModifiable<IRecipe> registry = (IForgeRegistryModifiable<IRecipe>) event.getRegistry();
        JsonContext context = new JsonContext(Constants.MOD_ID);
        for (Path file : files()) {
            String name = file.getFileName().toString();
            ResourceLocation key = new ResourceLocation(Constants.MOD_ID, name.substring(0, name.length() - ".json".length()));
            try (Reader reader = Files.newBufferedReader(file)) {
                JsonObject json = new JsonParser().parse(reader).getAsJsonObject();
                if (!CraftingHelper.processConditions(json, "conditions", context)) {
                    continue;
                }
                IRecipe recipe = CraftingHelper.getRecipe(json, context);
                if (registry.containsKey(key)) {
                    registry.remove(key);
                }
                registry.register(recipe.setRegistryName(key));
                Constants.LOG.info("Loaded the pack recipe {} from {}", key, file);
            } catch (JsonParseException | IllegalStateException | IOException e) {
                Constants.LOG.error("Couldn't load the pack recipe {} from {}", key, file, e);
            }
        }
    }

    private static List<Path> files() {
        List<Path> files = new ArrayList<>();
        if (folder == null || !Files.isDirectory(folder)) {
            return files;
        }
        try (DirectoryStream<Path> found = Files.newDirectoryStream(folder, "*.json")) {
            for (Path file : found) {
                if (!file.getFileName().toString().startsWith("_")) {
                    files.add(file);
                }
            }
        } catch (IOException e) {
            Constants.LOG.error("Couldn't list the pack recipes in {}", folder, e);
        }
        Collections.sort(files);
        return files;
    }
}
