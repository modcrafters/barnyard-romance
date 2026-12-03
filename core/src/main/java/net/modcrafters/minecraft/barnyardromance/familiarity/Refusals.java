package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;

import java.util.Objects;

// The GameDay an animal last refused milking and shearing, -1 for never. A refusal lasts until midnight.
public final class Refusals {
    public static final Refusals NONE = new Refusals(-1L, -1L);

    private final long milkDay;
    private final long shearDay;

    public Refusals(long milkDay, long shearDay) {
        this.milkDay = milkDay;
        this.shearDay = shearDay;
    }

    public Refusals with(Refusable what, long day) {
        switch (what) {
            case MILKING:
                return new Refusals(day, shearDay);
            case SHEARING:
                return new Refusals(milkDay, day);
            default:
                throw new IllegalStateException("Unexpected value: " + what);
        }
    }

    public boolean refused(Refusable what, long day) {
        long refusedDay = what == Refusable.MILKING ? milkDay : shearDay;
        return refusedDay >= 0L && refusedDay == day;
    }

    public long milkDay() {
        return milkDay;
    }

    public long shearDay() {
        return shearDay;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Refusals)) {
            return false;
        }
        Refusals other = (Refusals) o;
        return milkDay == other.milkDay && shearDay == other.shearDay;
    }

    @Override
    public int hashCode() {
        return Objects.hash(milkDay, shearDay);
    }

    @Override
    public String toString() {
        return "Refusals[milkDay=" + milkDay + ", shearDay=" + shearDay + "]";
    }
}
