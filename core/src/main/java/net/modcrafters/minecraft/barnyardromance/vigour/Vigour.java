package net.modcrafters.minecraft.barnyardromance.vigour;

import java.util.Objects;

// A male's mating energy, 0 to 1. It is worked out lazily, like hunger: value is what he had on day (a GameDay, the
// last one it was settled on). rollDay is the last day he rolled for a fight without a female. -1 means never or
// unknown. A male nobody has settled yet starts full.
public final class Vigour {
    public static final Vigour NONE = new Vigour(1.0, -1L, -1L);

    private final double value;
    private final long day;
    private final long rollDay;

    public Vigour(double value, long day, long rollDay) {
        this.value = value;
        this.day = day;
        this.rollDay = rollDay;
    }

    public Vigour withValue(double value) {
        return new Vigour(value, day, rollDay);
    }

    public Vigour withRollDay(long rollDay) {
        return new Vigour(value, day, rollDay);
    }

    public double value() {
        return value;
    }

    public long day() {
        return day;
    }

    public long rollDay() {
        return rollDay;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Vigour)) {
            return false;
        }
        Vigour other = (Vigour) o;
        return Double.compare(value, other.value) == 0 && day == other.day && rollDay == other.rollDay;
    }

    @Override
    public int hashCode() {
        return Objects.hash(value, day, rollDay);
    }

    @Override
    public String toString() {
        return "Vigour[value=" + value + ", day=" + day + ", rollDay=" + rollDay + "]";
    }
}
