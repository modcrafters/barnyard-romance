package net.modcrafters.minecraft.barnyardromance.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.modcrafters.minecraft.barnyardromance.BarnyardRomanceForge;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;

// Server to client: one animal's data (AnimalData, as it saves, less what stays on the server), for the client's copy.
public final class AnimalSyncMessage implements IMessage {
    private int entityId;
    private NBTTagCompound data = new NBTTagCompound();

    public AnimalSyncMessage() {
    }

    public static AnimalSyncMessage of(EntityAnimal animal) {
        AnimalSyncMessage message = new AnimalSyncMessage();
        message.entityId = animal.getEntityId();
        message.data = AnimalDataCapability.get(animal).writeForClient();
        return message;
    }

    public int entityId() {
        return entityId;
    }

    public NBTTagCompound data() {
        return data;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        entityId = buf.readInt();
        NBTTagCompound read = ByteBufUtils.readTag(buf);
        data = read == null ? new NBTTagCompound() : read;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeInt(entityId);
        ByteBufUtils.writeTag(buf, data);
    }

    // Handed to the client proxy, so this class names nothing client-only and loads on a server too.
    public static final class Handler implements IMessageHandler<AnimalSyncMessage, IMessage> {
        @Override
        public IMessage onMessage(AnimalSyncMessage message, MessageContext context) {
            BarnyardRomanceForge.proxy.receiveAnimalSync(message);
            return null;
        }
    }
}
