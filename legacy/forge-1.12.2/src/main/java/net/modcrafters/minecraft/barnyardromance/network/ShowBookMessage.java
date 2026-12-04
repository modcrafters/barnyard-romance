package net.modcrafters.minecraft.barnyardromance.network;

import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.fml.common.network.ByteBufUtils;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.modcrafters.minecraft.barnyardromance.BarnyardRomanceForge;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// Server to client: a whole herd book. open is false for a reply that only refreshes a book still open; focus, when
// set, turns it to that animal's page.
public final class ShowBookMessage implements IMessage {
    private @Nullable UUID book;
    private List<HerdEntry> entries = Collections.emptyList();
    private boolean open;
    private @Nullable UUID focus;

    public ShowBookMessage() {
    }

    public ShowBookMessage(@Nullable UUID book, List<HerdEntry> entries, boolean open, @Nullable UUID focus) {
        this.book = book;
        this.entries = entries;
        this.open = open;
        this.focus = focus;
    }

    public @Nullable UUID book() {
        return book;
    }

    public List<HerdEntry> entries() {
        return entries;
    }

    public boolean open() {
        return open;
    }

    public @Nullable UUID focus() {
        return focus;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        NBTTagCompound tag = ByteBufUtils.readTag(buf);
        if (tag == null) {
            return;
        }
        book = tag.hasUniqueId("book") ? tag.getUniqueId("book") : null;
        focus = tag.hasUniqueId("focus") ? tag.getUniqueId("focus") : null;
        open = tag.getBoolean("open");
        List<HerdEntry> read = new ArrayList<>();
        NBTTagList list = tag.getTagList("entries", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            read.add(HerdEntry.read(list.getCompoundTagAt(i)));
        }
        entries = read;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NBTTagCompound tag = new NBTTagCompound();
        if (book != null) {
            tag.setUniqueId("book", book);
        }
        if (focus != null) {
            tag.setUniqueId("focus", focus);
        }
        tag.setBoolean("open", open);
        NBTTagList list = new NBTTagList();
        entries.forEach(entry -> list.appendTag(entry.write()));
        tag.setTag("entries", list);
        ByteBufUtils.writeTag(buf, tag);
    }

    public static final class Handler implements IMessageHandler<ShowBookMessage, IMessage> {
        @Override
        public IMessage onMessage(ShowBookMessage message, MessageContext context) {
            BarnyardRomanceForge.proxy.showHerdBook(message);
            return null;
        }
    }
}
