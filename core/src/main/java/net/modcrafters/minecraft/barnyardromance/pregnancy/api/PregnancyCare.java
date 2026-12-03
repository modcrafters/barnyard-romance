package net.modcrafters.minecraft.barnyardromance.pregnancy.api;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Objects;
// What food did for a pregnancy: ticks gained or lost, one speed boost, and a better-fed litter.
// The boost is read from the clock, so nothing ticks.
public final class PregnancyCare {
    public static final PregnancyCare NONE = new PregnancyCare(0L, 0L, 0L, 1.0, 0.0);

    private final long bankedTicks;
    private final long boostFrom;
    private final long boostUntil;
    private final double boostFactor;
    private final double nutritionBonus;

    public PregnancyCare(long bankedTicks, long boostFrom, long boostUntil, double boostFactor, double nutritionBonus) {
        this.bankedTicks = bankedTicks;
        this.boostFrom = boostFrom;
        this.boostUntil = boostUntil;
        this.boostFactor = boostFactor;
        this.nutritionBonus = nutritionBonus;
    }

    // Ticks to add to the time since conception.
    public long extraTicks(long now) {
        long boosted = Math.max(0L, Math.min(now, boostUntil) - boostFrom);
        return bankedTicks + Math.round((boostFactor - 1.0) * boosted);
    }

    public boolean boosting(long now) {
        return now < boostUntil;
    }

    // Banks what the previous boost gave so far, then starts the new one.
    public PregnancyCare boost(long now, double factor, long ticks) {
        return new PregnancyCare(extraTicks(now), now, now + Math.max(0L, ticks), factor, nutritionBonus);
    }

    public PregnancyCare progress(long durationTicks, double fraction) {
        return new PregnancyCare(bankedTicks + Math.round(fraction * durationTicks), boostFrom, boostUntil, boostFactor, nutritionBonus);
    }

    public PregnancyCare improve(double amount) {
        return new PregnancyCare(bankedTicks, boostFrom, boostUntil, boostFactor, Jdk.clamp(nutritionBonus + amount, 0.0, 1.0));
    }

    // A running boost started and ends that many ticks earlier, for time skipped.
    public PregnancyCare shifted(long ticks) {
        return new PregnancyCare(bankedTicks, boostFrom - ticks, boostUntil - ticks, boostFactor, nutritionBonus);
    }

    // Keeps the better-fed litter but drops every tick gained or lost.
    public PregnancyCare withoutTicks() {
        return new PregnancyCare(0L, 0L, 0L, 1.0, nutritionBonus);
    }

    public long bankedTicks() {
        return bankedTicks;
    }

    public long boostFrom() {
        return boostFrom;
    }

    public long boostUntil() {
        return boostUntil;
    }

    public double boostFactor() {
        return boostFactor;
    }

    public double nutritionBonus() {
        return nutritionBonus;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PregnancyCare)) {
            return false;
        }
        PregnancyCare other = (PregnancyCare) o;
        return bankedTicks == other.bankedTicks
                && boostFrom == other.boostFrom
                && boostUntil == other.boostUntil
                && Double.compare(boostFactor, other.boostFactor) == 0
                && Double.compare(nutritionBonus, other.nutritionBonus) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(bankedTicks, boostFrom, boostUntil, boostFactor, nutritionBonus);
    }

    @Override
    public String toString() {
        return "PregnancyCare[bankedTicks=" + bankedTicks + ", boostFrom=" + boostFrom + ", boostUntil=" + boostUntil + ", boostFactor=" + boostFactor + ", nutritionBonus=" + nutritionBonus + "]";
    }
}
