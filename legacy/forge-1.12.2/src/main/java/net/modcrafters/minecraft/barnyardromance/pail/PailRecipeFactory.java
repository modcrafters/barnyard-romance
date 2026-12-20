package net.modcrafters.minecraft.barnyardromance.pail;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.JsonUtils;
import net.minecraftforge.common.crafting.IRecipeFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.oredict.ShapedOreRecipe;

import java.util.Map;

// Reads a barnyard_romance:pail_shaped recipe, as on the newer versions: a shaped recipe with a metal pail (MetalPail)
// in place of a result. It is read as Forge's ore-dictionary shaped recipe whose result is the variant's pail with the
// material and tint in its tag, so its ingredients can name the ore dictionary. Named in recipes/_factories.json.
public final class PailRecipeFactory implements IRecipeFactory {
    @Override
    public IRecipe parse(JsonContext context, JsonObject json) {
        MetalPail pail = MetalPail.parse(JsonUtils.getJsonObject(json, "pail"));
        JsonObject shaped = new JsonObject();
        for (Map.Entry<String, JsonElement> entry : json.entrySet()) {
            if (!entry.getKey().equals("pail")) {
                shaped.add(entry.getKey(), entry.getValue());
            }
        }
        JsonObject result = new JsonObject();
        result.addProperty("item", pail.item().getRegistryName().toString());
        result.add("nbt", pail.tagJson());
        shaped.add("result", result);
        return ShapedOreRecipe.factory(context, shaped);
    }
}
