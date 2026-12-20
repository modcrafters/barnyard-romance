package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.core.age.Aging;
import net.modcrafters.minecraft.barnyardromance.core.config.AgeSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

// Each birth wears a mother out a little. Fertility is stored with the tick it was set and recovers with the clock,
// so nothing has to tick and the client can show it without a new sync.
public final class FertilityRules {
    public static final long DAY_TICKS = 24_000L;

    private FertilityRules() {
    }

    // Ticks from oldFrom on recover at oldFertilityFactor of the usual rate, and factor scales the whole recovery (a
    // chill, her constitution).
    public static double current(double fertility, long since, long now, long oldFrom, double factor, Tuning tuning) {
        if (since < 0L || now <= since) {
            return Jdk.clamp(fertility, 0.0, 1.0);
        }
        long young = Math.max(0L, Math.min(now, oldFrom) - since);
        long old = Math.max(0L, now - Math.max(since, oldFrom));
        double recovered = factor * tuning.fertilityRecoveryPerDay() * (young + old * tuning.oldFertilityFactor()) / DAY_TICKS;
        return Jdk.clamp(fertility + recovered, 0.0, 1.0);
    }

    // A mother's fertility now, from her breeding record and when she was born.
    public static double current(BreedingState breeding, long bornTick, AgeSettings age, long now, double factor, Tuning tuning) {
        return current(breeding.fertility(), breeding.fertilityTick(), now, Aging.oldFrom(bornTick, age), factor, tuning);
    }

    public static double afterBirth(double current, Tuning tuning) {
        return Math.max(0.0, current - tuning.fertilityCostPerBirth());
    }

    public static boolean canConceive(double current, Tuning tuning) {
        return current >= tuning.fertilityMinToConceive();
    }
}
