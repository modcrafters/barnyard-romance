package net.modcrafters.minecraft.barnyardromance.client;

import java.util.Objects;

public final class ScreenPoint {
    private final int x;
    private final int y;

    public ScreenPoint(int x, int y) {
        this.x = x;
        this.y = y;
    }

    public int x() {
        return x;
    }

    public int y() {
        return y;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ScreenPoint)) {
            return false;
        }
        ScreenPoint other = (ScreenPoint) o;
        return x == other.x && y == other.y;
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y);
    }

    @Override
    public String toString() {
        return "ScreenPoint[x=" + x + ", y=" + y + "]";
    }
}
