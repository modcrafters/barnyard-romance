package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidRegistry;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.milk.MilkContent;

import java.util.Optional;

// Which fluids a pail takes (barnyard_romance:pail_fluids in tags.json), what a bucket holds, and the fluids' names and
// colours. The list is read on every call, never cached, so a pack's tags.json changes it.
public final class PailFluids {
    public static final String PAIL_FLUIDS = "barnyard_romance:pail_fluids";
    private static final int WHITE = 0xFFFFFF;

    private PailFluids() {
    }

    public static boolean accepts(String fluid) {
        return FluidRegistry.isFluidRegistered(fluid) && FoodData.sources().tags().list(PAIL_FLUIDS).fluids().contains(fluid);
    }

    // The pail fluid this full bucket holds, through the bucket's own fluid handler: vanilla's milk bucket holds milk
    // and the sheep milk bucket sheep_milk.
    public static Optional<String> forBucket(Item bucket) {
        FluidStack held = FluidUtil.getFluidContained(new ItemStack(bucket));
        return held == null || !accepts(held.getFluid().getName()) ? Optional.<String>empty() : Optional.of(held.getFluid().getName());
    }

    // The full bucket of this fluid, if it has one: vanilla's for milk, the mod's for sheep milk.
    public static Optional<Item> bucketFor(String fluid) {
        if (MilkFluids.COW.equals(fluid)) {
            return Optional.of(Items.MILK_BUCKET);
        }
        return MilkFluids.SHEEP.equals(fluid) ? Optional.of(MilkContent.SHEEP_MILK_BUCKET) : Optional.<Item>empty();
    }

    // The fluid's name. A fluid that isn't registered any more shows its name as it was saved.
    public static ITextComponent name(String fluid) {
        Fluid registered = FluidRegistry.getFluid(fluid);
        return registered == null ? new TextComponentString(fluid) : new TextComponentTranslation(registered.getUnlocalizedName());
    }

    // RGB, for the pail's bar: a milk's own colour, white for anything else.
    public static int colour(String fluid) {
        if (MilkFluids.SHEEP.equals(fluid)) {
            return MilkFluids.SHEEP_COLOUR;
        }
        return MilkFluids.COW.equals(fluid) ? MilkFluids.COW_COLOUR : WHITE;
    }
}
