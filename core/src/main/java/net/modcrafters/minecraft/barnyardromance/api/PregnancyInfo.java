package net.modcrafters.minecraft.barnyardromance.api;

import java.util.Objects;

/**
 * A pregnancy: how long until the birth, how far along (0 to 1), and the father's species id, e.g. "minecraft:cow".
 */
public final class PregnancyInfo {
    private final long ticksUntilDue;
    private final double progress;
    private final String fatherSpecies;

    public PregnancyInfo(long ticksUntilDue, double progress, String fatherSpecies) {
        this.ticksUntilDue = ticksUntilDue;
        this.progress = progress;
        this.fatherSpecies = fatherSpecies;
    }

    public long ticksUntilDue() {
        return ticksUntilDue;
    }

    public double progress() {
        return progress;
    }

    public String fatherSpecies() {
        return fatherSpecies;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof PregnancyInfo)) {
            return false;
        }
        PregnancyInfo other = (PregnancyInfo) o;
        return ticksUntilDue == other.ticksUntilDue
                && Double.compare(progress, other.progress) == 0
                && Objects.equals(fatherSpecies, other.fatherSpecies);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ticksUntilDue, progress, fatherSpecies);
    }

    @Override
    public String toString() {
        return "PregnancyInfo[ticksUntilDue=" + ticksUntilDue + ", progress=" + progress + ", fatherSpecies=" + fatherSpecies + "]";
    }
}
