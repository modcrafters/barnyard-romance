package net.modcrafters.minecraft.barnyardromance.core.animal;

import org.jspecify.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

// An animal's parents, set at birth and never changed. Null means unknown: wild, spawned, or from an older save.
public final class Lineage {
    public static final Lineage UNKNOWN = new Lineage(null, null);

    private final @Nullable UUID mother;
    private final @Nullable UUID father;

    public Lineage(@Nullable UUID mother, @Nullable UUID father) {
        this.mother = mother;
        this.father = father;
    }

    public boolean knows(UUID id) {
        return id.equals(mother) || id.equals(father);
    }

    public @Nullable UUID mother() {
        return mother;
    }

    public @Nullable UUID father() {
        return father;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Lineage)) {
            return false;
        }
        Lineage other = (Lineage) o;
        return Objects.equals(mother, other.mother) && Objects.equals(father, other.father);
    }

    @Override
    public int hashCode() {
        return Objects.hash(mother, father);
    }

    @Override
    public String toString() {
        return "Lineage[mother=" + mother + ", father=" + father + "]";
    }
}
