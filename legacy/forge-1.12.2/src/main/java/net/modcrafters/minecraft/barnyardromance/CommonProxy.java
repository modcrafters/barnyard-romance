package net.modcrafters.minecraft.barnyardromance;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.jspecify.annotations.Nullable;
import net.modcrafters.minecraft.barnyardromance.network.AnimalSyncMessage;
import net.modcrafters.minecraft.barnyardromance.network.ShowBookMessage;

import java.nio.file.Path;

// What runs on both sides; the dedicated server's proxy. ClientProxy adds the client's wiring on top.
public class CommonProxy {
    public void preInit(Path configDir) {
    }

    // A window's screen; a dedicated server has none.
    public @Nullable Object clientGui(int id, EntityPlayer player, World world, BlockPos pos) {
        return null;
    }

    // Client-bound messages: a dedicated server never receives them.
    public void receiveAnimalSync(AnimalSyncMessage message) {
    }

    public void showHerdBook(ShowBookMessage message) {
    }
}
