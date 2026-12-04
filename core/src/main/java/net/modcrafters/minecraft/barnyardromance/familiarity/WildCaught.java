package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;

// An animal first won over as an adult never becomes fully familiar: livestock top out at wildFamiliarityCap, and
// pets (wolves, cats, the horse family), who live closer to you, at wildPetFamiliarityCap. Animals raised from
// young have no cap.
public final class WildCaught {
    // A pet that has just been tamed can miss a week of meals before it turns grumpy.
    public static final int TAMING_GRACE_DAYS = 7;

    private WildCaught() {
    }

    public static Origin decide(Origin current, boolean grown) {
        if (current != Origin.UNKNOWN) {
            return current;
        }
        return grown ? Origin.WILD : Origin.FARM;
    }

    public static double cap(Origin origin, boolean pet, Tuning tuning) {
        if (origin != Origin.WILD) {
            return 1.0;
        }
        return pet ? tuning.wildPetFamiliarityCap() : tuning.wildFamiliarityCap();
    }

    // Every familiarity gain goes through here: the first one decides the origin, and a wild animal is held at its
    // cap, even one that was above it before its origin was known.
    public static FamiliarityState raise(FamiliarityState care, double familiarity, long lastFedTick, boolean grown, boolean pet, Tuning tuning) {
        Origin origin = familiarity > 0.0 ? decide(care.origin(), grown) : care.origin();
        return care.fed(Math.min(familiarity, cap(origin, pet, tuning)), lastFedTick).withOrigin(origin);
    }

    // Where a newly tamed pet starts: a week's hunger above the threshold.
    public static double tamingGrace(Tuning tuning) {
        return Math.min(1.0, tuning.familiarityThreshold() + TAMING_GRACE_DAYS * tuning.familiarityHungerLoss());
    }

    public static double tamingGrace(double grace, Origin origin, boolean grown, Tuning tuning) {
        return Math.min(grace, cap(decide(origin, grown), true, tuning));
    }
}
