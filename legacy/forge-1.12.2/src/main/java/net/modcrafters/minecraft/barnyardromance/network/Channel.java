package net.modcrafters.minecraft.barnyardromance.network;

import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

// The mod's one network channel. Each message registers here with its own id, in the order below; the ids are the
// wire format, so a message keeps its id once released.
public final class Channel {
    public static final SimpleNetworkWrapper INSTANCE = NetworkRegistry.INSTANCE.newSimpleChannel(Constants.MOD_ID);

    private Channel() {
    }

    public static void register() {
        INSTANCE.registerMessage(AnimalSyncMessage.Handler.class, AnimalSyncMessage.class, 0, Side.CLIENT);
        INSTANCE.registerMessage(ShowBookMessage.Handler.class, ShowBookMessage.class, 1, Side.CLIENT);
        INSTANCE.registerMessage(RemoveFromBookMessage.Handler.class, RemoveFromBookMessage.class, 2, Side.SERVER);
    }
}
