package net.modcrafters.minecraft.barnyardromance.core.registry;

import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.NonNullList;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.jspecify.annotations.Nullable;

import java.util.Arrays;
import java.util.List;

// The mod's own creative tab, "Barnyard Romance" (itemGroup.barnyard_romance), as on the newer versions, with the herd
// book as its icon. Items are named by id and looked up when the tab is drawn, after registration, so core names no
// feature. Each item adds its own stacks (getSubItems): the herd sticks only while herdSticks is on.
public final class BarnyardTab extends CreativeTabs {
    public static final CreativeTabs TAB = new BarnyardTab();
    // The newer versions' order for what 1.12.2 has, and the fertilized egg, which had a vanilla tab here.
    private static final List<String> CONTENTS = Arrays.asList("herd_book", "nesting_box", "bird_feeder", "trough", "feeder", "manger", "pet_bowl", "herd_stick", "breeders_mash", "golden_bran", "dairy_mash", "stud_mash", "warming_tonic", "sheep_milk_bucket", "wooden_pail", "copper_pail", "iron_pail", "fertilized_egg");

    private BarnyardTab() {
        super(Constants.MOD_ID);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public ItemStack getTabIconItem() {
        Item book = item("herd_book");
        return book == null ? ItemStack.EMPTY : new ItemStack(book);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void displayAllRelevantItems(NonNullList<ItemStack> items) {
        for (String path : CONTENTS) {
            Item item = item(path);
            if (item != null) {
                item.getSubItems(this, items);
            }
        }
    }

    private static @Nullable Item item(String path) {
        return Item.getByNameOrId(Constants.MOD_ID + ":" + path);
    }
}
