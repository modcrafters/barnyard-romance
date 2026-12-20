package net.modcrafters.minecraft.barnyardromance.look;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// Rotation is in degrees, applied Z, then Y, then X, like vanilla model parts. Children are placed relative to it.
public final class HornPart {
    private final Xyz pivot;
    private final Xyz rotation;
    private final HornSide side;
    private final List<HornCube> cubes;
    private final List<HornPart> children;

    public HornPart(Xyz pivot, Xyz rotation, HornSide side, List<HornCube> cubes, List<HornPart> children) {
        cubes = Jdk.copyOf(cubes);
        children = Jdk.copyOf(children);
        this.pivot = pivot;
        this.rotation = rotation;
        this.side = side;
        this.cubes = cubes;
        this.children = children;
    }

    public Xyz pivot() {
        return pivot;
    }

    public Xyz rotation() {
        return rotation;
    }

    public HornSide side() {
        return side;
    }

    public List<HornCube> cubes() {
        return cubes;
    }

    public List<HornPart> children() {
        return children;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HornPart)) {
            return false;
        }
        HornPart other = (HornPart) o;
        return Objects.equals(pivot, other.pivot)
                && Objects.equals(rotation, other.rotation)
                && Objects.equals(side, other.side)
                && Objects.equals(cubes, other.cubes)
                && Objects.equals(children, other.children);
    }

    @Override
    public int hashCode() {
        return Objects.hash(pivot, rotation, side, cubes, children);
    }

    @Override
    public String toString() {
        return "HornPart[pivot=" + pivot + ", rotation=" + rotation + ", side=" + side + ", cubes=" + cubes + ", children=" + children + "]";
    }
}
