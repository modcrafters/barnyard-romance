package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.item.ItemStack;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.Range;
import net.modcrafters.minecraft.barnyardromance.pregnancy.LitterRoll;

import java.util.OptionalLong;
import java.util.Random;

// A fertilized egg that leaves a nesting box goes wild, as on the newer versions: it forgets its parents and its
// countdown, keeps its species and variant, and stacks with the other wild eggs of its kind. Put back in a box, it
// starts a fresh countdown, as if from an average hen. The stack is changed in place.
public final class WildEggs {
    public static final int STACK = 16;
    // The weight that picks a wild egg's hatch time in its species' range: neither heavy nor light.
    private static final double AVERAGE_WEIGHT = 0.5;

    private WildEggs() {
    }

    public static boolean wild(ItemStack stack) {
        return EggStacks.wild(stack) != null;
    }

    // Turns a fertilized egg wild, or takes a wild egg's countdown away. Anything else is left alone.
    public static ItemStack taint(ItemStack stack) {
        EggData data = EggStacks.data(stack);
        WildEgg wild = EggStacks.wild(stack);
        if (data != null) {
            EggStacks.setWild(stack, WildEgg.of(data.species(), data.variant()));
        } else if (wild != null && wild.started()) {
            EggStacks.setWild(stack, wild.outside());
        }
        return stack;
    }

    // A wild egg that has just gone into a box gets its countdown; true when it changed.
    public static boolean start(ItemStack stack, Random random) {
        WildEgg wild = EggStacks.wild(stack);
        if (wild == null || wild.started()) {
            return false;
        }
        Range range = BarnyardConfig.current().eggsFor(wild.species()).hatchTicks();
        EggStacks.setWild(stack, wild.withTicks(Math.max(1L, LitterRoll.pickTicks(range, AVERAGE_WEIGHT, random.nextDouble()))));
        return true;
    }

    // How long an egg in a box has left, for its tooltip and the box window; empty for an egg with no countdown.
    public static OptionalLong remainingTicks(ItemStack stack) {
        EggData data = EggStacks.data(stack);
        if (data != null) {
            return OptionalLong.of(data.remainingTicks());
        }
        WildEgg wild = EggStacks.wild(stack);
        return wild != null && wild.started() ? OptionalLong.of(wild.remainingTicks()) : OptionalLong.empty();
    }
}
