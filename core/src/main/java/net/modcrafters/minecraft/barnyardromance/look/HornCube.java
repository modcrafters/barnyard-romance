package net.modcrafters.minecraft.barnyardromance.look;

import java.util.Objects;

public final class HornCube {
    private final Xyz from;
    private final Xyz size;
    private final int u;
    private final int v;
    private final float inflate;
    private final boolean mirror;

    public HornCube(Xyz from, Xyz size, int u, int v, float inflate, boolean mirror) {
        this.from = from;
        this.size = size;
        this.u = u;
        this.v = v;
        this.inflate = inflate;
        this.mirror = mirror;
    }

    public Xyz from() {
        return from;
    }

    public Xyz size() {
        return size;
    }

    public int u() {
        return u;
    }

    public int v() {
        return v;
    }

    public float inflate() {
        return inflate;
    }

    public boolean mirror() {
        return mirror;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HornCube)) {
            return false;
        }
        HornCube other = (HornCube) o;
        return Objects.equals(from, other.from)
                && Objects.equals(size, other.size)
                && u == other.u
                && v == other.v
                && Float.compare(inflate, other.inflate) == 0
                && mirror == other.mirror;
    }

    @Override
    public int hashCode() {
        return Objects.hash(from, size, u, v, inflate, mirror);
    }

    @Override
    public String toString() {
        return "HornCube[from=" + from + ", size=" + size + ", u=" + u + ", v=" + v + ", inflate=" + inflate + ", mirror=" + mirror + "]";
    }
}
