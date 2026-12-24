package net.modcrafters.minecraft.barnyardromance.seasons;

import com.google.gson.JsonObject;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

// The 1.20.1 copy of src/.../seasons/BottledRecipe: recipes load from JSON and travel as FriendlyByteBuf here. It is
// normal shapeless crafting, including the recipe book, that hands back no empty bottle: the result is still in it. The
// Warming Tonic gives the honey bottle's bottle back when an animal drinks it (see SeasonTonic).
final class BottledRecipe extends ShapelessRecipe {
    static final ResourceLocation ID = new ResourceLocation(Constants.MOD_ID, "bottled_shapeless");

    static final RecipeSerializer<ShapelessRecipe> SERIALIZER = new RecipeSerializer<>() {
        @Override
        public ShapelessRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new BottledRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, json));
        }

        // The client works out what stays in the grid too, so it needs this recipe and not a plain one.
        @Override
        public ShapelessRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new BottledRecipe(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf));
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, ShapelessRecipe recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
        }
    };

    // A shapeless recipe's result is a fixed stack, which it hands over without looking at the registries.
    private BottledRecipe(ShapelessRecipe plain) {
        super(plain.getId(), plain.getGroup(), plain.category(), plain.getResultItem(null), plain.getIngredients());
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingContainer input) {
        return NonNullList.withSize(input.getContainerSize(), ItemStack.EMPTY);
    }

    @Override
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return SERIALIZER;
    }
}
