package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.item.ItemStack;
import org.jspecify.annotations.Nullable;

// Filling and draining a pail for anything outside it: other mods' tanks and pipes through its fluid handler, and the
// pail's own window. Amounts are millilitres. Filling checks barnyard_romance:pail_fluids and draining doesn't, so a
// pail holding a fluid that has since left the list can still be emptied.
public final class PailTransfer {
    private PailTransfer() {
    }

    // How much of the fluid the pail took, up to amount. Only a single pail fills: a stack of them would share one amount.
    public static int insert(ItemStack pail, String fluid, int amount, boolean simulate) {
        if (pail.getCount() != 1 || !(pail.getItem() instanceof PailItem) || !PailFluids.accepts(fluid)) {
            return 0;
        }
        PailContents contents = PailItem.contents(pail);
        int moved = PailRules.fill(contents.fluid(), contents.amount(), fluid, amount, ((PailItem) pail.getItem()).capacity());
        if (!simulate && moved > 0) {
            PailItem.setContents(pail, new PailContents(fluid, contents.amount() + moved));
        }
        return moved;
    }

    // How much the pail gave up, up to amount. A null fluid takes whatever it holds; any other gives only itself.
    public static int extract(ItemStack pail, @Nullable String fluid, int amount, boolean simulate) {
        if (pail.getCount() != 1 || !(pail.getItem() instanceof PailItem)) {
            return 0;
        }
        PailContents contents = PailItem.contents(pail);
        if (fluid != null && !contents.holds(fluid)) {
            return 0;
        }
        int moved = PailRules.drain(contents.amount(), amount);
        if (!simulate && moved > 0) {
            PailItem.setContents(pail, new PailContents(contents.fluid(), contents.amount() - moved));
        }
        return moved;
    }
}
