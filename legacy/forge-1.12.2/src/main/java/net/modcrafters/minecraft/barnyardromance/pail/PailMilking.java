package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;

import java.util.Optional;

// Milking into a pail. The species' milk list still names a milk bucket; the pail takes that bucket's fluid instead,
// one bucket's worth at a time, and only all of it.
public final class PailMilking {
    private PailMilking() {
    }

    public static boolean isPail(ItemStack stack) {
        return stack.getItem() instanceof PailItem;
    }

    public static boolean fits(ItemStack pail, Item result) {
        Optional<String> fluid = PailFluids.forBucket(result);
        return fluid.isPresent() && PailTransfer.insert(pail, fluid.get(), PailRules.MILKING, true) == PailRules.MILKING;
    }

    // Another milk comes before a full pail, since emptying some of it wouldn't help (PailRules).
    public static Optional<ITextComponent> refusal(ItemStack pail, Item result) {
        Optional<String> fluid = PailFluids.forBucket(result);
        if (!isPail(pail) || !fluid.isPresent()) {
            return Optional.empty();
        }
        PailContents contents = PailItem.contents(pail);
        Optional<PailRules.Refusal> refusal = PailRules.milkingRefusal(contents.fluid(), contents.amount(), fluid.get(), ((PailItem) pail.getItem()).capacity());
        if (!refusal.isPresent()) {
            return Optional.empty();
        }
        return Optional.of(refusal.get() == PailRules.Refusal.FULL
                ? TextComponents.of(PailRules.FULL_TEXT)
                : new TextComponentTranslation("message.barnyard_romance.pail.holds", PailFluids.name(contents.fluid())));
    }

    public static boolean fill(ItemStack pail, Item result) {
        if (!fits(pail, result)) {
            return false;
        }
        return PailTransfer.insert(pail, PailFluids.forBucket(result).get(), PailRules.MILKING, false) == PailRules.MILKING;
    }
}
