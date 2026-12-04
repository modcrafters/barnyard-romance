package net.modcrafters.minecraft.hearthlib.world;

import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;

// The overworld's clock (its day time), which daily limits count days by in every dimension, as the newer versions'
// getOverworldClockTime does. A client only has its own dimension's.
public final class WorldClock {
    private WorldClock() {
    }

    public static long overworld(World world) {
        MinecraftServer server = world.getMinecraftServer();
        if (server != null) {
            WorldServer overworld = server.getWorld(0);
            if (overworld != null) {
                return overworld.getWorldTime();
            }
        }
        return world.getWorldTime();
    }
}
