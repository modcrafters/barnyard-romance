package net.modcrafters.minecraft.barnyardromance.pail;

// The pail window's layout, for every version: the contents line, the one slot, the Pour out button, then the player's
// inventory, laid out as a chest's is under its rows.
public final class PailLayout {
    public static final int WIDTH = 176;
    public static final int LINE_Y = 20;
    public static final int SLOT_X = 8;
    public static final int SLOT_Y = 35;
    public static final int BUTTON_WIDTH = 70;
    public static final int BUTTON_HEIGHT = 20;
    public static final int BUTTON_X = WIDTH - 8 - BUTTON_WIDTH;
    public static final int BUTTON_Y = SLOT_Y - 2;
    // The part above the inventory: the title, the contents line and the slot's row.
    public static final int TOP = SLOT_Y + 22;
    public static final int HEIGHT = TOP + 97;
    public static final int INVENTORY_Y = TOP + 14;

    private PailLayout() {
    }
}
