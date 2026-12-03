package net.modcrafters.minecraft.barnyardromance.look;

import java.util.Objects;

// A point, size or rotation in model pixels or degrees.
public final class Xyz {
    public static final Xyz ZERO = new Xyz(0.0f, 0.0f, 0.0f);

    private final float x;
    private final float y;
    private final float z;

    public Xyz(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public float x() {
        return x;
    }

    public float y() {
        return y;
    }

    public float z() {
        return z;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Xyz)) {
            return false;
        }
        Xyz other = (Xyz) o;
        return Float.compare(x, other.x) == 0 && Float.compare(y, other.y) == 0 && Float.compare(z, other.z) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z);
    }

    @Override
    public String toString() {
        return "Xyz[x=" + x + ", y=" + y + ", z=" + z + "]";
    }
}
