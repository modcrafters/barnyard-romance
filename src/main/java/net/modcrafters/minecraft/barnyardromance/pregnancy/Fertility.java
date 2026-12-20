package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;
import net.modcrafters.minecraft.barnyardromance.seasons.api.SeasonsApi;
import net.modcrafters.minecraft.hearthlib.util.Jdk;
import net.modcrafters.minecraft.barnyardromance.core.config.AgeSettings;
import net.modcrafters.minecraft.barnyardromance.core.age.Aging;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;

// Each birth wears a mother out a little. Fertility is stored with the tick it was set and recovers with the clock,
// so nothing has to tick and the client can show it without a new sync.
public final class Fertility {
    public static final long DAY_TICKS = 24_000L;

    private Fertility() {
    }

    public static double current(double fertility, long since, long now) {
        return current(fertility, since, now, Long.MAX_VALUE);
    }

    // Ticks from oldFrom on recover at oldFertilityFactor of the usual rate.
    public static double current(double fertility, long since, long now, long oldFrom) {
        return current(fertility, since, now, oldFrom, 1.0);
    }

    // factor scales the whole recovery (a chill, her constitution: see SeasonsApi.fertilityRecoveryFactor).
    public static double current(double fertility, long since, long now, long oldFrom, double factor) {
        if (since < 0L || now <= since) {
            return Jdk.clamp(fertility, 0.0, 1.0);
        }
        long young = Math.max(0L, Math.min(now, oldFrom) - since);
        long old = Math.max(0L, now - Math.max(since, oldFrom));
        var tuning = BarnyardConfig.current().tuning();
        double recovered = factor * tuning.fertilityRecoveryPerDay() * (young + old * tuning.oldFertilityFactor()) / DAY_TICKS;
        return Jdk.clamp(fertility + recovered, 0.0, 1.0);
    }

    public static double current(AnimalTraits traits, AgeSettings age, long now) {
        BreedingState breeding = traits.get(PregnancySlices.BREEDING);
        return current(breeding.fertility(), breeding.fertilityTick(), now, Aging.oldFrom(traits.bornTick(), age),
                FeaturesRepository.get(SeasonsApi.class).fertilityRecoveryFactor(traits));
    }

    public static double afterBirth(double current) {
        return Math.max(0.0, current - BarnyardConfig.current().tuning().fertilityCostPerBirth());
    }

    public static boolean canConceive(double current) {
        return current >= BarnyardConfig.current().tuning().fertilityMinToConceive();
    }

    public static boolean wornOut(AnimalTraits traits, AgeSettings age, long now) {
        return !canConceive(current(traits, age, now));
    }
}
