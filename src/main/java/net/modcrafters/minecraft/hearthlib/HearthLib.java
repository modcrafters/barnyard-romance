package net.modcrafters.minecraft.hearthlib;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// Hearth Lib: the generic pieces shared by the mods built on it. It ships inside each mod's jar for now, and nothing in
// it may name a mod that uses it (HearthLibBoundaryScanTest).
public final class HearthLib {
    public static final Logger LOG = LoggerFactory.getLogger("Hearth Lib");

    private HearthLib() {
    }
}
