package net.modcrafters.minecraft.barnyardromance.pail;

import net.modcrafters.minecraft.hearthlib.text.Text;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// A pail's sums, in millilitres, for every version: the three pails' capacities, how much moves when a pail fills or
// drains, its fill bar, and why a milking can't go into it. A pail holds one fluid, named by the caller's own id, and
// keeps no capacity of its own, so a pail whose capacity shrank under it never has negative room.
public final class PailRules {
    public static final int WOODEN = 2000;
    public static final int COPPER = 3000;
    public static final int IRON = 5000;
    // One bucket's worth: what one milking puts in a pail, and only all of it.
    public static final int MILKING = 1000;
    public static final int BAR_WIDTH = 13;
    public static final Text FULL_TEXT = Text.of("message.barnyard_romance.pail.full");
    private static final String HOLDS = "message.barnyard_romance.pail.holds";

    private PailRules() {
    }

    public static int space(int amount, int capacity) {
        return Math.max(0, capacity - amount);
    }

    // How much of other a pail holding amount of held takes: as much as fits, and nothing at all of a second fluid.
    public static int fill(@Nullable String held, int amount, String other, int requested, int capacity) {
        if (requested <= 0 || !(amount <= 0 || other.equals(held))) {
            return 0;
        }
        return Math.min(requested, space(Math.max(0, amount), capacity));
    }

    // How much a pail holding amount gives up when asked for requested.
    public static int drain(int amount, int requested) {
        return Math.max(0, Math.min(Math.max(0, requested), amount));
    }

    // The fill bar's width in pixels: at least one, so a nearly empty pail still shows its bar.
    public static int barWidth(int amount, int capacity) {
        return Math.max(1, Math.min(BAR_WIDTH, Math.round((float) amount * BAR_WIDTH / capacity)));
    }

    public enum Refusal { HOLDS_ANOTHER, FULL }

    // Why a milking of milk can't go in a pail holding amount of held. Another milk comes before a full pail, since
    // emptying some of it wouldn't help.
    public static Optional<Refusal> milkingRefusal(@Nullable String held, int amount, String milk, int capacity) {
        if (amount > 0 && !milk.equals(held)) {
            return Optional.of(Refusal.HOLDS_ANOTHER);
        }
        return space(Math.max(0, amount), capacity) < MILKING ? Optional.of(Refusal.FULL) : Optional.empty();
    }

    // "This pail holds Sheep Milk", the fluid's name given by the caller.
    public static Text holdsText(Text fluidName) {
        return Text.of(HOLDS, fluidName);
    }
}
