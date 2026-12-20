package net.modcrafters.minecraft.barnyardromance.food;

import com.google.gson.JsonObject;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.JsonUtils;
import net.minecraftforge.common.crafting.IIngredientFactory;
import net.minecraftforge.common.crafting.JsonContext;

// Reads a barnyard_romance:tag ingredient from a recipe (TagIngredient). Named in recipes/_factories.json.
public final class TagIngredientFactory implements IIngredientFactory {
    @Override
    public Ingredient parse(JsonContext context, JsonObject json) {
        String tag = JsonUtils.getString(json, "tag");
        return new TagIngredient(ItemMatch.id(tag.startsWith("#") ? tag.substring(1) : tag));
    }
}
