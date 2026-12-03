package net.modcrafters.minecraft.barnyardromance.milk;

import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.util.Objects;

// A female's milk, saved with her traits. milkUntil and youngUntil are game ticks, milkedDay a GameDay, -1 when unset.
// Milk flows until milkUntil, and while her youngest baby is still a baby plus the keep-flowing time after that.
// The daily milking count resets at midnight on the overworld clock.
public final class Lactation {
    public static final Lactation NONE = new Lactation(-1L, -1L, -1L, 0, false);

    private final long milkUntil;
    private final long youngUntil;
    private final long milkedDay;
    private final int milkedToday;
    private final boolean graceGiven;

    public Lactation(long milkUntil, long youngUntil, long milkedDay, int milkedToday, boolean graceGiven) {
        this.milkUntil = milkUntil;
        this.youngUntil = youngUntil;
        this.milkedDay = milkedDay;
        this.milkedToday = milkedToday;
        this.graceGiven = graceGiven;
    }

    public long endsAt(long keepFlowingTicks) {
        return Math.max(milkUntil, youngUntil < 0L ? -1L : youngUntil + keepFlowingTicks);
    }

    public boolean hasMilk(long now, long keepFlowingTicks) {
        return now < endsAt(keepFlowingTicks);
    }

    public boolean nursing(long now) {
        return now < youngUntil;
    }

    public int milkingsLeft(long clock, int perDay) {
        if (milkedDay != GameDay.of(clock)) {
            return perDay;
        }
        return Math.max(0, perDay - milkedToday);
    }

    public Lactation milked(long now, long clock, long keepFlowingTicks) {
        long today = GameDay.of(clock);
        return new Lactation(
                Math.max(milkUntil, now + keepFlowingTicks),
                youngUntil,
                today,
                milkedDay == today ? milkedToday + 1 : 1,
                graceGiven
        );
    }

    public Lactation afterBirth(long now, long youngUntil, long lactationTicks) {
        return new Lactation(
                Math.max(milkUntil, now + lactationTicks),
                Math.max(this.youngUntil, youngUntil),
                milkedDay,
                milkedToday,
                true
        );
    }

    // The one milk window an animal with no known birth gets, so dairy farms from before Stage 5 keep working.
    public Lactation grace(long now, long keepFlowingTicks) {
        long until = graceGiven ? milkUntil : Math.max(milkUntil, now + keepFlowingTicks);
        return new Lactation(until, youngUntil, milkedDay, milkedToday, true);
    }

    // Dairy Mash: milk for the keep-flowing window, kept going by milking like any other milk.
    public Lactation started(long now, long keepFlowingTicks) {
        return new Lactation(Math.max(milkUntil, now + keepFlowingTicks), youngUntil, milkedDay, milkedToday, true);
    }

    public Lactation withGraceGiven() {
        return new Lactation(milkUntil, youngUntil, milkedDay, milkedToday, true);
    }

    public long milkUntil() {
        return milkUntil;
    }

    public long youngUntil() {
        return youngUntil;
    }

    public long milkedDay() {
        return milkedDay;
    }

    public int milkedToday() {
        return milkedToday;
    }

    public boolean graceGiven() {
        return graceGiven;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Lactation)) {
            return false;
        }
        Lactation other = (Lactation) o;
        return milkUntil == other.milkUntil
                && youngUntil == other.youngUntil
                && milkedDay == other.milkedDay
                && milkedToday == other.milkedToday
                && graceGiven == other.graceGiven;
    }

    @Override
    public int hashCode() {
        return Objects.hash(milkUntil, youngUntil, milkedDay, milkedToday, graceGiven);
    }

    @Override
    public String toString() {
        return "Lactation[milkUntil=" + milkUntil + ", youngUntil=" + youngUntil + ", milkedDay=" + milkedDay
                + ", milkedToday=" + milkedToday + ", graceGiven=" + graceGiven + "]";
    }
}
