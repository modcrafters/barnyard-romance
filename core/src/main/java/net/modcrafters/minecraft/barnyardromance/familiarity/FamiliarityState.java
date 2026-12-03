package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;

import java.util.Objects;

// Familiarity's slice of the animal record (see FamiliaritySlices.CARE). familiarity runs 0 to 1; lastFedTick is the
// overworld clock time of the last hand feeding, -1 for never. origin says whether the animal was raised from young or
// won over as an adult (see WildCaught); upkeep what the herd's upkeep has done to it.
public final class FamiliarityState {
    public static final FamiliarityState NONE = new FamiliarityState(0.0, -1L, Hunger.NONE, Origin.UNKNOWN, Refusals.NONE, Upkeep.NONE);

    private final double familiarity;
    private final long lastFedTick;
    private final Hunger hunger;
    private final Origin origin;
    private final Refusals refusals;
    private final Upkeep upkeep;

    public FamiliarityState(double familiarity, long lastFedTick, Hunger hunger, Origin origin, Refusals refusals,
            Upkeep upkeep) {
        this.familiarity = familiarity;
        this.lastFedTick = lastFedTick;
        this.hunger = hunger;
        this.origin = origin;
        this.refusals = refusals;
        this.upkeep = upkeep;
    }

    public FamiliarityState fed(double familiarity, long lastFedTick) {
        return new FamiliarityState(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    public FamiliarityState withFamiliarity(double familiarity) {
        return new FamiliarityState(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    public FamiliarityState withHunger(Hunger hunger) {
        return new FamiliarityState(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    public FamiliarityState withOrigin(Origin origin) {
        return new FamiliarityState(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    public FamiliarityState withRefusals(Refusals refusals) {
        return new FamiliarityState(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    public FamiliarityState withUpkeep(Upkeep upkeep) {
        return new FamiliarityState(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    public double familiarity() {
        return familiarity;
    }

    public long lastFedTick() {
        return lastFedTick;
    }

    public Hunger hunger() {
        return hunger;
    }

    public Origin origin() {
        return origin;
    }

    public Refusals refusals() {
        return refusals;
    }

    public Upkeep upkeep() {
        return upkeep;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof FamiliarityState)) {
            return false;
        }
        FamiliarityState other = (FamiliarityState) o;
        return Double.compare(familiarity, other.familiarity) == 0
                && lastFedTick == other.lastFedTick
                && Objects.equals(hunger, other.hunger)
                && Objects.equals(origin, other.origin)
                && Objects.equals(refusals, other.refusals)
                && Objects.equals(upkeep, other.upkeep);
    }

    @Override
    public int hashCode() {
        return Objects.hash(familiarity, lastFedTick, hunger, origin, refusals, upkeep);
    }

    @Override
    public String toString() {
        return "FamiliarityState[familiarity=" + familiarity + ", lastFedTick=" + lastFedTick + ", hunger=" + hunger + ", origin=" + origin + ", refusals=" + refusals + ", upkeep=" + upkeep + "]";
    }
}
