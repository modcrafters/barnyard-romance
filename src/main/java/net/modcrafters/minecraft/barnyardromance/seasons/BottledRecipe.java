package net.modcrafters.minecraft.barnyardromance.seasons;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
//? if >=26.3 {
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.List;
//?}

// Normal shapeless crafting, including the recipe book, that hands back no empty bottle: the result is still in it. The
// Warming Tonic gives the honey bottle's bottle back when an animal drinks it (see SeasonTonic).
final class BottledRecipe extends ShapelessRecipe {
    static final Identifier ID = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "bottled_shapeless");

    //? if >=26.3 {
    // A shapeless recipe doesn't show its result or its book entry, so this keeps what the file says.
    private record Definition(CommonInfo common, CraftingBookInfo book, ItemStackTemplate result, List<Ingredient> ingredients) {
        private static final MapCodec<Definition> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                CommonInfo.MAP_CODEC.forGetter(Definition::common),
                CraftingBookInfo.MAP_CODEC.forGetter(Definition::book),
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(Definition::result),
                Ingredient.CODEC.listOf(1, 9).fieldOf("ingredients").forGetter(Definition::ingredients)
        ).apply(instance, Definition::new));

        private static final StreamCodec<RegistryFriendlyByteBuf, Definition> STREAM_CODEC = StreamCodec.composite(
                CommonInfo.STREAM_CODEC, Definition::common,
                CraftingBookInfo.STREAM_CODEC, Definition::book,
                ItemStackTemplate.STREAM_CODEC, Definition::result,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), Definition::ingredients,
                Definition::new);
    }

    static final RecipeSerializer<ShapelessRecipe> SERIALIZER = new RecipeSerializer<>(
            Definition.CODEC.xmap(BottledRecipe::new, BottledRecipe::definition),
            Definition.STREAM_CODEC.map(BottledRecipe::new, BottledRecipe::definition));

    private final Definition definition;

    private BottledRecipe(Definition definition) {
        super(definition.common(), definition.book(), definition.result(), definition.ingredients());
        this.definition = definition;
    }

    private static Definition definition(ShapelessRecipe recipe) {
        return ((BottledRecipe) recipe).definition;
    }
    //?} else {
    /*static final RecipeSerializer<ShapelessRecipe> SERIALIZER = new RecipeSerializer<>() {
        private final MapCodec<ShapelessRecipe> codec = RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(BottledRecipe::new, recipe -> recipe);
        private final StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> streamCodec =
                RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(BottledRecipe::new, recipe -> recipe);

        @Override
        public MapCodec<ShapelessRecipe> codec() {
            return codec;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, ShapelessRecipe> streamCodec() {
            return streamCodec;
        }
    };

    // A shapeless recipe's result is a fixed stack, which it hands over without looking at the registries.
    private BottledRecipe(ShapelessRecipe plain) {
        super(plain.getGroup(), plain.category(), plain.getResultItem(null), plain.getIngredients());
    }
    *///?}

    @Override
    public NonNullList<ItemStack> getRemainingItems(CraftingInput input) {
        return NonNullList.withSize(input.size(), ItemStack.EMPTY);
    }

    @Override
    public RecipeSerializer<ShapelessRecipe> getSerializer() {
        return SERIALIZER;
    }
}
