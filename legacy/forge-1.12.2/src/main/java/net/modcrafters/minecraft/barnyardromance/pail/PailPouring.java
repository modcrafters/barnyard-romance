package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidUtil;
import net.minecraftforge.fluids.capability.IFluidHandlerItem;

import java.util.Optional;

// The pail window's pour between the pail in hand and whatever fluid container is put in its slot, through Forge's
// fluid handlers, so a bucket, another pail and other mods' containers all follow the same rule. A container that
// holds no fluid fills from the pail, as much as it takes; any other container pours into the pail, as much as fits.
// A bucket moves only a whole 1000. Vanilla's empty bucket takes only water, lava and milk, so for the mod's sheep milk
// the empty bucket becomes the sheep milk bucket here.
public final class PailPouring {
    private PailPouring() {
    }

    // The pour between one container and the pail, worked out on copies: neither argument changes. Empty when nothing
    // would move.
    public static Optional<Poured> pour(ItemStack container, ItemStack pail) {
        if (container.isEmpty() || !(pail.getItem() instanceof PailItem)) {
            return Optional.empty();
        }
        ItemStack one = container.copy();
        one.setCount(1);
        ItemStack pailCopy = pail.copy();
        IFluidHandlerItem pailHandler = FluidUtil.getFluidHandler(pailCopy);
        IFluidHandlerItem target = FluidUtil.getFluidHandler(one);
        if (pailHandler == null) {
            return Optional.empty();
        }
        FluidStack moved = null;
        if (target != null) {
            moved = FluidUtil.getFluidContained(one) == null
                    ? FluidUtil.tryFluidTransfer(target, pailHandler, Integer.MAX_VALUE, true)
                    : FluidUtil.tryFluidTransfer(pailHandler, target, Integer.MAX_VALUE, true);
        }
        if (moved != null && moved.amount > 0) {
            return Optional.of(new Poured(target.getContainer(), PailItem.contents(pailCopy)));
        }
        return one.getItem() == Items.BUCKET ? intoOwnBucket(pailCopy) : Optional.<Poured>empty();
    }

    private static Optional<Poured> intoOwnBucket(ItemStack pail) {
        String fluid = PailItem.contents(pail).fluid();
        Optional<Item> bucket = fluid == null ? Optional.<Item>empty() : PailFluids.bucketFor(fluid);
        if (!bucket.isPresent() || PailTransfer.extract(pail, fluid, PailRules.MILKING, true) != PailRules.MILKING) {
            return Optional.empty();
        }
        PailTransfer.extract(pail, fluid, PailRules.MILKING, false);
        return Optional.of(new Poured(new ItemStack(bucket.get()), PailItem.contents(pail)));
    }

    // The container's stack after the pour, which may be another item (an empty bucket becomes a milk bucket), and what
    // the pail holds after it.
    public static final class Poured {
        private final ItemStack container;
        private final PailContents pail;

        Poured(ItemStack container, PailContents pail) {
            this.container = container;
            this.pail = pail;
        }

        public ItemStack container() {
            return container;
        }

        public PailContents pail() {
            return pail;
        }
    }
}
