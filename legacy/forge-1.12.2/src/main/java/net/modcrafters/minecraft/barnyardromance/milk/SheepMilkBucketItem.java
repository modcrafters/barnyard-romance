package net.modcrafters.minecraft.barnyardromance.milk;

import net.minecraft.init.Items;
import net.minecraft.item.ItemBucketMilk;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;

// The milk sheep give. It drinks like cow milk, clearing effects and leaving an empty bucket, and a recipe that uses
// it hands the bucket back.
public class SheepMilkBucketItem extends ItemBucketMilk {
    public SheepMilkBucketItem() {
        setContainerItem(Items.BUCKET);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, "sheep_milk_bucket");
        setUnlocalizedName(Constants.MOD_ID + ".sheep_milk_bucket");
    }
}
