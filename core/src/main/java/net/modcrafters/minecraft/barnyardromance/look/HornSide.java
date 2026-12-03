package net.modcrafters.minecraft.barnyardromance.look;

// LEFT is +X, the animal's own left. A goat that lost a horn skips that side.
public enum HornSide {
    ANY,
    LEFT,
    RIGHT;

    public HornSide mirrored() {
        switch (this) {
            case ANY:
                return ANY;
            case LEFT:
                return RIGHT;
            case RIGHT:
                return LEFT;
            default:
                throw new IllegalStateException("Unexpected value: " + this);
        }
    }
}
