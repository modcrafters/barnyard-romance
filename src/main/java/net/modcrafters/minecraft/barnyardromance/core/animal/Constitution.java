package net.modcrafters.minecraft.barnyardromance.core.animal;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

// How sturdy an animal is for life: one factor on its maximum health, its fertility recovery and its Vigour. 1 for most
// animals; a Frail one (grew up Chilled) has less, a Hardy one (born in early summer) more. Seasons sets it today; it
// lives in core so pregnancy, Vigour and health read it without knowing why, and so inherited constitutions can build on it.
public record Constitution(double factor) {
    public static final Constitution ONE = new Constitution(1.0);
    private static final StreamCodec<ByteBuf, Constitution> STREAM_CODEC = ByteBufCodecs.DOUBLE.map(Constitution::new, Constitution::factor);
    public static final AnimalSlice<Constitution> SLICE = new AnimalSlice<>("constitution", ONE,
            Codec.DOUBLE.xmap(Constitution::new, Constitution::factor).optionalFieldOf("constitution", ONE), STREAM_CODEC);
}
