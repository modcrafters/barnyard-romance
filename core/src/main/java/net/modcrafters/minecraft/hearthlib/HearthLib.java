package net.modcrafters.minecraft.hearthlib;

import net.modcrafters.minecraft.hearthlib.util.Log;

// Hearth Lib: the generic pieces shared by the mods built on it. It ships inside each mod's jar for now, and nothing in
// it may name a mod that uses it (HearthLibBoundaryScanTest).
public final class HearthLib {
    public static final Log LOG = Log.named("Hearth Lib");

    private HearthLib() {
    }
}
