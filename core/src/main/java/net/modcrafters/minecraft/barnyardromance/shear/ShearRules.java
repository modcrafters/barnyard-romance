package net.modcrafters.minecraft.barnyardromance.shear;

import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

// A sheep can be sheared once a day, like milking, and still needs to eat grass to grow its wool back as in vanilla.
// The day turns over at midnight on the overworld clock (GameDay). lastSheared is the overworld clock of the last
// shearing, or -1 for never.
public final class ShearRules {
    private ShearRules() {
    }

    public static boolean shearedToday(long lastSheared, long clock) {
        return lastSheared >= 0L && GameDay.sameDay(lastSheared, clock);
    }

    // woolly is false once a sheep is sheared, until it eats grass.
    public static ShearState state(boolean shearable, boolean woolly, boolean baby, long lastSheared, long clock) {
        if (!shearable || baby) {
            return ShearState.NONE;
        }
        if (shearedToday(lastSheared, clock)) {
            return ShearState.SHEARED_TODAY;
        }
        return woolly ? ShearState.READY : ShearState.REGROWING;
    }
}
