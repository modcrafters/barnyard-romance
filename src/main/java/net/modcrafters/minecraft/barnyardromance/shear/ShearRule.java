package net.modcrafters.minecraft.barnyardromance.shear;

import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;

// The once-a-day shearing rule (core's ShearRules), read from an animal's record.
public final class ShearRule {
    private ShearRule() {
    }

    public static boolean shearedToday(AnimalTraits traits, long clock) {
        return ShearRules.shearedToday(traits.get(ShearSlices.LAST_SHEARED), clock);
    }

    // woolly is false once a sheep is sheared, until it eats grass.
    public static ShearState state(boolean shearable, boolean woolly, boolean baby, AnimalTraits traits, long clock) {
        return ShearRules.state(shearable, woolly, baby, traits.get(ShearSlices.LAST_SHEARED), clock);
    }
}
