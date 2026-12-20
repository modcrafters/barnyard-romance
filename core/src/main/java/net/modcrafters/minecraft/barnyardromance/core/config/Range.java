package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Objects;
public final class Range {
    private final long min;
    private final long max;

    public Range(long min, long max) {
        this.min = min;
        this.max = max;
    }

    public static Range of(long a, long b) {
        return a <= b ? new Range(a, b) : new Range(b, a);
    }

    Range clamp(long low, long high) {
        return new Range(Jdk.clamp(min, low, high), Jdk.clamp(max, low, high));
    }

    public long min() {
        return min;
    }

    public long max() {
        return max;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Range)) {
            return false;
        }
        Range other = (Range) o;
        return min == other.min && max == other.max;
    }

    @Override
    public int hashCode() {
        return Objects.hash(min, max);
    }

    @Override
    public String toString() {
        return "Range[min=" + min + ", max=" + max + "]";
    }
}
