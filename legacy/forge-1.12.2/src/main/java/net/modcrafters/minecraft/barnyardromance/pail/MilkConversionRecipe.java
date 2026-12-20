package net.modcrafters.minecraft.barnyardromance.pail;

import com.google.gson.JsonObject;
import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.common.crafting.IRecipeFactory;
import net.minecraftforge.common.crafting.JsonContext;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.modcrafters.minecraft.barnyardromance.milk.MilkContent;

// One bucket of sheep milk, alone in the grid, turns into vanilla's milk bucket. The recipe only loads while the
// milkConversion switch is on (ConfigEnabledCondition). The bucket the milk came in isn't handed back: the sheep milk
// bucket has an empty bucket as its craft remainder, which would make every conversion a free bucket.
public class MilkConversionRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    // Whether the grid holds exactly one milk bucket other than vanilla's.
    public static boolean convertible(InventoryCrafting grid) {
        ItemStack found = ItemStack.EMPTY;
        for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
            ItemStack stack = grid.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (!found.isEmpty()) {
                return false;
            }
            found = stack;
        }
        return found.getItem() == MilkContent.SHEEP_MILK_BUCKET;
    }

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return convertible(grid);
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        return convertible(grid) ? new ItemStack(Items.MILK_BUCKET) : ItemStack.EMPTY;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 1;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return new ItemStack(Items.MILK_BUCKET);
    }

    // The milk bucket's own remainder is an empty bucket, which a conversion must not return.
    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting grid) {
        return NonNullList.withSize(grid.getSizeInventory(), ItemStack.EMPTY);
    }

    // Kept out of the recipe book, as the newer versions' special recipes are.
    @Override
    public boolean isDynamic() {
        return true;
    }

    // barnyard_romance:milk_conversion in a recipe file.
    public static final class Factory implements IRecipeFactory {
        @Override
        public IRecipe parse(JsonContext context, JsonObject json) {
            return new MilkConversionRecipe();
        }
    }
}
