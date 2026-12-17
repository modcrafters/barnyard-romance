package net.modcrafters.minecraft.barnyardromance.pail;

// The metal pails' tints, as the newer versions' item model definitions (items/copper_pail.json, items/iron_pail.json)
// give them: their textures are grey, tinted on the first layer. The iron pail's grip is its second layer, untinted.
// ModelFilesTest checks them against those files.
public final class PailTints {
    public static final int COPPER = 0xFF9C70;
    public static final int IRON = 0xCCD1DE;
    public static final int NONE = 0xFFFFFF;

    private PailTints() {
    }
}
