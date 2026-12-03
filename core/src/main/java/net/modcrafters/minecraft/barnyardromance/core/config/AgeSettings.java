package net.modcrafters.minecraft.barnyardromance.core.config;

import java.util.Objects;

// How long a species stays young after growing up, and when it gets old and dies, counted from birth. 0 turns a step off.
public final class AgeSettings {
    public static final AgeSettings DEFAULTS = new AgeSettings(24_000L, 720_000L, 1_440_000L);

    private final long youngTicks;
    private final long oldAfterTicks;
    private final long deathAfterTicks;

    public AgeSettings(long youngTicks, long oldAfterTicks, long deathAfterTicks) {
        this.youngTicks = youngTicks;
        this.oldAfterTicks = oldAfterTicks;
        this.deathAfterTicks = deathAfterTicks;
    }

    public long youngTicks() {
        return youngTicks;
    }

    public long oldAfterTicks() {
        return oldAfterTicks;
    }

    public long deathAfterTicks() {
        return deathAfterTicks;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof AgeSettings)) {
            return false;
        }
        AgeSettings other = (AgeSettings) o;
        return youngTicks == other.youngTicks
                && oldAfterTicks == other.oldAfterTicks
                && deathAfterTicks == other.deathAfterTicks;
    }

    @Override
    public int hashCode() {
        return Objects.hash(youngTicks, oldAfterTicks, deathAfterTicks);
    }

    @Override
    public String toString() {
        return "AgeSettings[youngTicks=" + youngTicks + ", oldAfterTicks=" + oldAfterTicks + ", deathAfterTicks=" + deathAfterTicks + "]";
    }
}
