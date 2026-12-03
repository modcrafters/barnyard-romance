package net.modcrafters.minecraft.barnyardromance.core.config;

import java.util.Objects;

// How much wider a pregnant female gets by the end, and how far into the pregnancy it starts to show.
public final class BellySettings {
    public static final BellySettings DEFAULTS = new BellySettings(0.15, 0.4);

    private final double maxWiden;
    private final double start;

    public BellySettings(double maxWiden, double start) {
        this.maxWiden = maxWiden;
        this.start = start;
    }

    public double maxWiden() {
        return maxWiden;
    }

    public double start() {
        return start;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BellySettings)) {
            return false;
        }
        BellySettings other = (BellySettings) o;
        return Double.compare(maxWiden, other.maxWiden) == 0 && Double.compare(start, other.start) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(maxWiden, start);
    }

    @Override
    public String toString() {
        return "BellySettings[maxWiden=" + maxWiden + ", start=" + start + "]";
    }
}
