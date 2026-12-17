package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumFacing;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.FluidTankProperties;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;
import net.minecraftforge.fluids.capability.IFluidTankProperties;
import org.jspecify.annotations.Nullable;

// A pail as Forge's fluid container, for other mods' tanks and pipes and for the pail window. A pail of a fluid that
// isn't registered any more looks empty here, though it still takes no second fluid.
final class PailFluidHandler implements IFluidHandlerItem, ICapabilityProvider {
    private final ItemStack pail;

    PailFluidHandler(ItemStack pail) {
        this.pail = pail;
    }

    @Override
    public ItemStack getContainer() {
        return pail;
    }

    @Override
    public IFluidTankProperties[] getTankProperties() {
        return new IFluidTankProperties[]{new FluidTankProperties(held(PailItem.contents(pail).amount()), ((PailItem) pail.getItem()).capacity())};
    }

    @Override
    public int fill(@Nullable FluidStack resource, boolean doFill) {
        return resource == null ? 0 : PailTransfer.insert(pail, resource.getFluid().getName(), resource.amount, !doFill);
    }

    @Override
    public @Nullable FluidStack drain(@Nullable FluidStack resource, boolean doDrain) {
        if (resource == null || held(1) == null) {
            return null;
        }
        int moved = PailTransfer.extract(pail, resource.getFluid().getName(), resource.amount, !doDrain);
        return moved <= 0 ? null : new FluidStack(resource, moved);
    }

    @Override
    public @Nullable FluidStack drain(int maxDrain, boolean doDrain) {
        FluidStack held = held(1);
        if (held == null) {
            return null;
        }
        int moved = PailTransfer.extract(pail, null, maxDrain, !doDrain);
        return moved <= 0 ? null : new FluidStack(held, moved);
    }

    // What the pail holds as a FluidStack of this amount, or null when it's empty or its fluid is gone.
    private @Nullable FluidStack held(int amount) {
        String name = PailItem.contents(pail).fluid();
        Fluid fluid = name == null ? null : MilkFluids.get(name);
        return fluid == null ? null : new FluidStack(fluid, amount);
    }

    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY;
    }

    @Override
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY
                ? CapabilityFluidHandler.FLUID_HANDLER_ITEM_CAPABILITY.cast(this) : null;
    }
}
