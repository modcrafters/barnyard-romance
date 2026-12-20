package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.init.Items;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.NonNullList;
import net.minecraft.world.World;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.registries.IForgeRegistryEntry;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

// A herd book with a herd, a book, a feather and an ink sac, in any order, make a copy of the herd book, as on the
// newer versions. The copy has the same id, so both books show the same herd; the herd book itself stays in the grid.
public final class HerdBookCopyRecipe extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
    public HerdBookCopyRecipe() {
        setRegistryName(Constants.MOD_ID, "herd_book_copying");
    }

    // The slot of the herd book to copy, or -1 when the grid holds anything other than exactly one herd book with a
    // herd, one book, one feather and one ink sac.
    static int source(InventoryCrafting grid) {
        int book = -1;
        int plain = 0;
        int feathers = 0;
        int ink = 0;
        for (int slot = 0; slot < grid.getSizeInventory(); slot++) {
            ItemStack stack = grid.getStackInSlot(slot);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof HerdBookItem && HerdBookItem.bookId(stack) != null && book < 0) {
                book = slot;
            } else if (stack.getItem() == Items.BOOK) {
                plain++;
            } else if (stack.getItem() == Items.FEATHER) {
                feathers++;
            } else if (stack.getItem() == Items.DYE && stack.getMetadata() == 0) {
                ink++;
            } else {
                return -1;
            }
        }
        return plain == 1 && feathers == 1 && ink == 1 ? book : -1;
    }

    @Override
    public boolean matches(InventoryCrafting grid, World world) {
        return source(grid) >= 0;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting grid) {
        int slot = source(grid);
        if (slot < 0) {
            return ItemStack.EMPTY;
        }
        ItemStack copy = grid.getStackInSlot(slot).copy();
        copy.setCount(1);
        return copy;
    }

    @Override
    public boolean canFit(int width, int height) {
        return width * height >= 4;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return ItemStack.EMPTY;
    }

    @Override
    public NonNullList<ItemStack> getRemainingItems(InventoryCrafting grid) {
        NonNullList<ItemStack> left = ForgeHooks.defaultRecipeGetRemainingItems(grid);
        int slot = source(grid);
        if (slot >= 0) {
            ItemStack kept = grid.getStackInSlot(slot).copy();
            kept.setCount(1);
            left.set(slot, kept);
        }
        return left;
    }

    @Override
    public boolean isDynamic() {
        return true;
    }
}
