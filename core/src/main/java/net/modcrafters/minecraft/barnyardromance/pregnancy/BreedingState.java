package net.modcrafters.minecraft.barnyardromance.pregnancy;

import java.util.Objects;

// Breeding's slice of the animal record (see PregnancySlices.BREEDING). Ticks are game ticks, -1 for never or none:
// the last birth and its species, the tick love mode ends, the tick the breeding rest ends, and fertility as of
// fertilityTick, from which it recovers with the clock (see Fertility).
public final class BreedingState {
    public static final BreedingState NONE = new BreedingState(-1L, "", -1L, -1L, 1.0, -1L);

    private final long lastBirthTick;
    private final String lastBirthSpecies;
    private final long loveUntil;
    private final long cooldownUntil;
    private final double fertility;
    private final long fertilityTick;

    public BreedingState(long lastBirthTick, String lastBirthSpecies, long loveUntil, long cooldownUntil,
            double fertility, long fertilityTick) {
        this.lastBirthTick = lastBirthTick;
        this.lastBirthSpecies = lastBirthSpecies;
        this.loveUntil = loveUntil;
        this.cooldownUntil = cooldownUntil;
        this.fertility = fertility;
        this.fertilityTick = fertilityTick;
    }

    public BreedingState gaveBirth(long tick, String species) {
        return new BreedingState(tick, species, loveUntil, cooldownUntil, fertility, fertilityTick);
    }

    public BreedingState withLove(long until) {
        return new BreedingState(lastBirthTick, lastBirthSpecies, until, cooldownUntil, fertility, fertilityTick);
    }

    public BreedingState withCooldown(long until) {
        return new BreedingState(lastBirthTick, lastBirthSpecies, loveUntil, until, fertility, fertilityTick);
    }

    public BreedingState withFertility(double fertility, long tick) {
        return new BreedingState(lastBirthTick, lastBirthSpecies, loveUntil, cooldownUntil, fertility, tick);
    }

    public long lastBirthTick() {
        return lastBirthTick;
    }

    public String lastBirthSpecies() {
        return lastBirthSpecies;
    }

    public long loveUntil() {
        return loveUntil;
    }

    public long cooldownUntil() {
        return cooldownUntil;
    }

    public double fertility() {
        return fertility;
    }

    public long fertilityTick() {
        return fertilityTick;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof BreedingState)) {
            return false;
        }
        BreedingState other = (BreedingState) o;
        return lastBirthTick == other.lastBirthTick
                && Objects.equals(lastBirthSpecies, other.lastBirthSpecies)
                && loveUntil == other.loveUntil
                && cooldownUntil == other.cooldownUntil
                && Double.compare(fertility, other.fertility) == 0
                && fertilityTick == other.fertilityTick;
    }

    @Override
    public int hashCode() {
        return Objects.hash(lastBirthTick, lastBirthSpecies, loveUntil, cooldownUntil, fertility, fertilityTick);
    }

    @Override
    public String toString() {
        return "BreedingState[lastBirthTick=" + lastBirthTick + ", lastBirthSpecies=" + lastBirthSpecies + ", loveUntil=" + loveUntil + ", cooldownUntil=" + cooldownUntil + ", fertility=" + fertility + ", fertilityTick=" + fertilityTick + "]";
    }
}
