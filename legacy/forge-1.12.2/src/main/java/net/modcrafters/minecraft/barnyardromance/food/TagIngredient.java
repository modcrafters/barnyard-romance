package net.modcrafters.minecraft.barnyardromance.food;

import it.unimi.dsi.fastutil.ints.IntArrayList;
import it.unimi.dsi.fastutil.ints.IntList;
import net.minecraft.client.util.RecipeItemHelper;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.Ingredient;
import net.minecraft.util.NonNullList;
import net.minecraftforge.oredict.OreDictionary;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// A recipe ingredient that takes any item in one of the tag table's tags (TagTable), as the newer versions' recipes take
// "#barnyard_romance:superfood/grains". A pack that widens the tag in tags.json widens the recipe too. Recipes name it as
// {"type": "barnyard_romance:tag", "tag": "barnyard_romance:superfood/grains"} (TagIngredientFactory).
public final class TagIngredient extends Ingredient {
    private final String tag;
    private @Nullable TagTable listedFrom;
    private ItemStack[] stacks = new ItemStack[0];
    private @Nullable IntList packed;

    TagIngredient(String tag) {
        super(0);
        this.tag = tag;
    }

    public String tag() {
        return tag;
    }

    @Override
    public boolean apply(@Nullable ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return false;
        }
        TagTable tags = FoodData.sources().tags();
        List<String> ores = new ArrayList<>();
        for (int ore : OreDictionary.getOreIDs(stack)) {
            ores.add(OreDictionary.getOreName(ore));
        }
        return tags.matches(tag, StackFacts.id(stack.getItem()), stack.getMetadata(), ores);
    }

    // The tag's items, for the recipe book and recipe viewers; worked out again if the tag table was reloaded.
    @Override
    public ItemStack[] getMatchingStacks() {
        TagTable tags = FoodData.sources().tags();
        if (tags != listedFrom) {
            stacks = stacks(tags.list(tag));
            packed = null;
            listedFrom = tags;
        }
        return stacks;
    }

    @Override
    public IntList getValidItemStacksPacked() {
        ItemStack[] matching = getMatchingStacks();
        if (packed == null) {
            IntList ids = new IntArrayList();
            for (ItemStack stack : matching) {
                if (stack.getMetadata() == OreDictionary.WILDCARD_VALUE) {
                    NonNullList<ItemStack> variants = NonNullList.create();
                    stack.getItem().getSubItems(CreativeTabs.SEARCH, variants);
                    for (ItemStack variant : variants) {
                        ids.add(RecipeItemHelper.pack(variant));
                    }
                } else {
                    ids.add(RecipeItemHelper.pack(stack));
                }
            }
            ids.sort(null);
            packed = ids;
        }
        return packed;
    }

    @Override
    public boolean isSimple() {
        return false;
    }

    @Override
    protected void invalidate() {
        listedFrom = null;
        packed = null;
    }

    private static ItemStack[] stacks(TagTable.Listing listing) {
        List<ItemStack> stacks = new ArrayList<>();
        for (String entry : listing.items()) {
            int at = entry.indexOf('@');
            Item item = Item.getByNameOrId(at < 0 ? entry : entry.substring(0, at));
            if (item == null) {
                continue;
            }
            int meta = at >= 0 ? Integer.parseInt(entry.substring(at + 1)) : item.getHasSubtypes() ? OreDictionary.WILDCARD_VALUE : 0;
            stacks.add(new ItemStack(item, 1, meta));
        }
        for (String pattern : listing.ore()) {
            if (pattern.endsWith("*")) {
                String prefix = pattern.substring(0, pattern.length() - 1);
                for (String name : OreDictionary.getOreNames()) {
                    if (name.startsWith(prefix)) {
                        stacks.addAll(OreDictionary.getOres(name, false));
                    }
                }
            } else {
                stacks.addAll(OreDictionary.getOres(pattern, false));
            }
        }
        return stacks.toArray(new ItemStack[0]);
    }
}
