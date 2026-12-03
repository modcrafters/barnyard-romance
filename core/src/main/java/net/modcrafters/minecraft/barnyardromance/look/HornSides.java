package net.modcrafters.minecraft.barnyardromance.look;

public final class HornSides {
    private HornSides() {
    }

    // Goats lose a horn when they ram something; the other animals always have both.
    public static boolean drawn(HornSide side, boolean hasLeft, boolean hasRight) {
        switch (side) {
            case ANY:
                return true;
            case LEFT:
                return hasLeft;
            case RIGHT:
                return hasRight;
            default:
                throw new IllegalStateException("Unexpected value: " + side);
        }
    }
}
