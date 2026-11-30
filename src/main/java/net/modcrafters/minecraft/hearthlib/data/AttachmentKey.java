package net.modcrafters.minecraft.hearthlib.data;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.function.Supplier;

// Data kept on an animal under <mod id>:<id>, the id of the mod that owns it: saved with the codec, synced to every
// client with the stream codec. The owning mod's loader code registers each of its keys. The default value is what
// NeoForge hands back when asked for data an animal doesn't have yet; Fabric attachments have none.
public record AttachmentKey<T>(String id, Codec<T> codec, StreamCodec<ByteBuf, T> streamCodec, Supplier<T> defaultValue) {
}
