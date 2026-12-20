package net.modcrafters.minecraft.barnyardromance.food.api;

import java.util.Objects;
import java.util.Optional;

// What a food file says a food does. Empty values fall back to the defaults.
public final class FoodEffects {
    public static final FoodEffects NONE = new FoodEffects(Optional.empty(), Optional.empty(), Optional.empty(), 0.0, 0.0, false, 0.0, false);

    private final Optional<Double> familiarity;
    private final Optional<Double> heal;
    private final Optional<PregnancySpeed> pregnancySpeed;
    private final double pregnancyProgress;
    private final double babyImprove;
    private final // Starts a dry female's milk for the keep-flowing window (Dairy Mash).
        boolean startsMilk;
    private final // Vigour given back to a grown male (Stud Mash); 0 for none.
        double vigour;
    private final // A day's dose against a chill (Warming Tonic, see seasons).
        boolean warms;

    public FoodEffects(Optional<Double> familiarity, Optional<Double> heal, Optional<PregnancySpeed> pregnancySpeed,
            double pregnancyProgress, double babyImprove,
            // Starts a dry female's milk for the keep-flowing window (Dairy Mash).
        boolean startsMilk,
            // Vigour given back to a grown male (Stud Mash); 0 for none.
        double vigour,
            // A day's dose against a chill (Warming Tonic, see seasons).
        boolean warms) {
        this.familiarity = familiarity;
        this.heal = heal;
        this.pregnancySpeed = pregnancySpeed;
        this.pregnancyProgress = pregnancyProgress;
        this.babyImprove = babyImprove;
        this.startsMilk = startsMilk;
        this.vigour = vigour;
        this.warms = warms;
    }

    public FoodEffects(Optional<Double> familiarity, Optional<Double> heal, Optional<PregnancySpeed> pregnancySpeed, double pregnancyProgress, double babyImprove,
                       boolean startsMilk, double vigour) {
        this(familiarity, heal, pregnancySpeed, pregnancyProgress, babyImprove, startsMilk, vigour, false);
    }

    public FoodEffects(Optional<Double> familiarity, Optional<Double> heal, Optional<PregnancySpeed> pregnancySpeed, double pregnancyProgress, double babyImprove,
                       boolean startsMilk) {
        this(familiarity, heal, pregnancySpeed, pregnancyProgress, babyImprove, startsMilk, 0.0);
    }

    public FoodEffects(Optional<Double> familiarity, Optional<Double> heal, Optional<PregnancySpeed> pregnancySpeed, double pregnancyProgress, double babyImprove) {
        this(familiarity, heal, pregnancySpeed, pregnancyProgress, babyImprove, false);
    }

    // Pregnancy runs `factor` times as fast for `ticks` ticks.
    public static final class PregnancySpeed {
        private final double factor;
        private final long ticks;

        public PregnancySpeed(double factor, long ticks) {
            this.factor = factor;
            this.ticks = ticks;
        }

        public double factor() {
            return factor;
        }

        public long ticks() {
            return ticks;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof PregnancySpeed)) {
                return false;
            }
            PregnancySpeed other = (PregnancySpeed) o;
            return Double.compare(factor, other.factor) == 0 && ticks == other.ticks;
        }

        @Override
        public int hashCode() {
            return Objects.hash(factor, ticks);
        }

        @Override
        public String toString() {
            return "PregnancySpeed[factor=" + factor + ", ticks=" + ticks + "]";
        }
    }

    public boolean needsPregnancy() {
        return pregnancySpeed.isPresent() || pregnancyProgress != 0.0 || babyImprove > 0.0;
    }

    public Optional<Double> familiarity() {
        return familiarity;
    }

    public Optional<Double> heal() {
        return heal;
    }

    public Optional<PregnancySpeed> pregnancySpeed() {
        return pregnancySpeed;
    }

    public double pregnancyProgress() {
        return pregnancyProgress;
    }

    public double babyImprove() {
        return babyImprove;
    }

    public // Starts a dry female's milk for the keep-flowing window (Dairy Mash).
        boolean startsMilk() {
        return startsMilk;
    }

    public // Vigour given back to a grown male (Stud Mash); 0 for none.
        double vigour() {
        return vigour;
    }

    public // A day's dose against a chill (Warming Tonic, see seasons).
        boolean warms() {
        return warms;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FoodEffects)) {
            return false;
        }
        FoodEffects other = (FoodEffects) o;
        return Objects.equals(familiarity, other.familiarity)
                && Objects.equals(heal, other.heal)
                && Objects.equals(pregnancySpeed, other.pregnancySpeed)
                && Double.compare(pregnancyProgress, other.pregnancyProgress) == 0
                && Double.compare(babyImprove, other.babyImprove) == 0
                && Objects.equals(startsMilk, other.startsMilk)
                && Objects.equals(vigour, other.vigour)
                && Objects.equals(warms, other.warms);
    }

    @Override
    public int hashCode() {
        return Objects.hash(familiarity, heal, pregnancySpeed, pregnancyProgress, babyImprove, startsMilk, vigour, warms);
    }

    @Override
    public String toString() {
        return "FoodEffects[familiarity=" + familiarity + ", heal=" + heal + ", pregnancySpeed=" + pregnancySpeed + ", pregnancyProgress=" + pregnancyProgress + ", babyImprove=" + babyImprove + ", startsMilk=" + startsMilk + ", vigour=" + vigour + ", warms=" + warms + "]";
    }
}
