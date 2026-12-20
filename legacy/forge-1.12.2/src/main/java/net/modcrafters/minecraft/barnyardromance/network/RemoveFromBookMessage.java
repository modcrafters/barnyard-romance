package net.modcrafters.minecraft.barnyardromance.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;

import java.util.UUID;

// Client to server: take an animal out of the herd book the player is holding.
public final class RemoveFromBookMessage implements IMessage {
    private UUID book = new UUID(0L, 0L);
    private UUID animal = new UUID(0L, 0L);

    public RemoveFromBookMessage() {
    }

    public RemoveFromBookMessage(UUID book, UUID animal) {
        this.book = book;
        this.animal = animal;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        book = new UUID(buf.readLong(), buf.readLong());
        animal = new UUID(buf.readLong(), buf.readLong());
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(book.getMostSignificantBits());
        buf.writeLong(book.getLeastSignificantBits());
        buf.writeLong(animal.getMostSignificantBits());
        buf.writeLong(animal.getLeastSignificantBits());
    }

    public static final class Handler implements IMessageHandler<RemoveFromBookMessage, IMessage> {
        @Override
        public IMessage onMessage(RemoveFromBookMessage message, MessageContext context) {
            EntityPlayerMP player = context.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> HerdBooks.removeRequested(player, message.book, message.animal));
            return null;
        }
    }
}
