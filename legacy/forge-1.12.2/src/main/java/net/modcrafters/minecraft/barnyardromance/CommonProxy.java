package net.modcrafters.minecraft.barnyardromance;

import net.modcrafters.minecraft.barnyardromance.network.AnimalSyncMessage;

import java.nio.file.Path;

// What runs on both sides; the dedicated server's proxy. ClientProxy adds the client's wiring on top.
public class CommonProxy {
    public void preInit(Path configDir) {
    }

    // Client-bound messages: a dedicated server never receives them.
    public void receiveAnimalSync(AnimalSyncMessage message) {
    }
}
