package net.modcrafters.minecraft.barnyardromance.milk;

import net.minecraft.init.Items;
import net.minecraft.item.ItemBucketMilk;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.wrappers.FluidBucketWrapper;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import net.modcrafters.minecraft.barnyardromance.pail.MilkFluids;
import org.jspecify.annotations.Nullable;

// The milk sheep give. It drinks like cow milk, clearing effects and leaving an empty bucket, and a recipe that uses
// it hands the bucket back. To Forge's fluid handlers it holds the fluid sheep_milk, as vanilla's milk bucket holds
// milk.
public class SheepMilkBucketItem extends ItemBucketMilk {
    public SheepMilkBucketItem() {
        setContainerItem(Items.BUCKET);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, "sheep_milk_bucket");
        setUnlocalizedName(Constants.MOD_ID + ".sheep_milk_bucket");
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
        return new FluidBucketWrapper(stack) {
            @Override
            public @Nullable FluidStack getFluid() {
                return FluidRegistry.getFluidStack(MilkFluids.SHEEP, Fluid.BUCKET_VOLUME);
            }
        };
    }
}
