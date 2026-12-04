package net.modcrafters.minecraft.barnyardromance.client;

import net.modcrafters.minecraft.barnyardromance.CommonProxy;
import net.modcrafters.minecraft.barnyardromance.core.config.ClientConfig;

import java.nio.file.Path;

// The client's wiring, loaded only on a client.
public final class ClientProxy extends CommonProxy {
    @Override
    public void preInit(Path configDir) {
        super.preInit(configDir);
        ClientConfig.load(configDir.resolve("barnyard_romance-client.json"));
    }
}
