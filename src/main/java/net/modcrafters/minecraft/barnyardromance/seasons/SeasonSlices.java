package net.modcrafters.minecraft.barnyardromance.seasons;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSlice;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;

import java.util.Optional;

// Seasons' field in the animal record, saved under seasons; an animal the seasons never touched saves nothing.
public final class SeasonSlices {
    private static final Codec<SubSeason> SUB_SEASON = Codec.STRING.comapFlatMap(SeasonSlices::subSeason, SubSeason::name);
    private static final Codec<SeasonState.Chill> CHILL_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            enumCodec(SeasonState.Cause.class).optionalFieldOf("cause", SeasonState.Cause.NONE).forGetter(SeasonState.Chill::cause),
            Codec.LONG.optionalFieldOf("since", -1L).forGetter(SeasonState.Chill::since),
            Codec.INT.optionalFieldOf("doses", 0).forGetter(SeasonState.Chill::doses),
            Codec.LONG.optionalFieldOf("lastDoseDay", -1L).forGetter(SeasonState.Chill::lastDoseDay)
    ).apply(instance, SeasonState.Chill::new));
    private static final Codec<SeasonState> STATE_CODEC = RecordCodecBuilder.create(instance -> instance.group(
            SUB_SEASON.optionalFieldOf("bornIn").forGetter(SeasonState::bornIn),
            CHILL_CODEC.optionalFieldOf("chill", SeasonState.Chill.NONE).forGetter(SeasonState::chill),
            enumCodec(SeasonState.Mark.class).optionalFieldOf("mark", SeasonState.Mark.NONE).forGetter(SeasonState::mark),
            Codec.LONG.optionalFieldOf("springShearTick", -1L).forGetter(SeasonState::springShearTick),
            Codec.LONG.optionalFieldOf("loveRefusedDay", -1L).forGetter(SeasonState::loveRefusedDay)
    ).apply(instance, SeasonState::new));
    private static final StreamCodec<ByteBuf, SeasonState.Chill> CHILL_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT.map(i -> SeasonState.Cause.values()[i], Enum::ordinal),
            SeasonState.Chill::cause,
            ByteBufCodecs.VAR_LONG,
            SeasonState.Chill::since,
            ByteBufCodecs.VAR_INT,
            SeasonState.Chill::doses,
            ByteBufCodecs.VAR_LONG,
            SeasonState.Chill::lastDoseDay,
            SeasonState.Chill::new
    );
    private static final StreamCodec<ByteBuf, SeasonState> STATE_STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT.map(i -> SubSeason.values()[i], Enum::ordinal)),
            SeasonState::bornIn,
            CHILL_STREAM_CODEC,
            SeasonState::chill,
            ByteBufCodecs.VAR_INT.map(i -> SeasonState.Mark.values()[i], Enum::ordinal),
            SeasonState::mark,
            ByteBufCodecs.VAR_LONG,
            SeasonState::springShearTick,
            ByteBufCodecs.VAR_LONG,
            SeasonState::loveRefusedDay,
            SeasonState::new
    );
    public static final AnimalSlice<SeasonState> SEASONS = new AnimalSlice<>("seasons", SeasonState.NONE,
            STATE_CODEC.optionalFieldOf("seasons", SeasonState.NONE), STATE_STREAM_CODEC);

    private SeasonSlices() {
    }

    private static DataResult<SubSeason> subSeason(String name) {
        try {
            return DataResult.success(SubSeason.valueOf(name));
        } catch (IllegalArgumentException exception) {
            return DataResult.error(() -> "Unknown sub-season " + name);
        }
    }

    private static <E extends Enum<E>> Codec<E> enumCodec(Class<E> type) {
        return Codec.STRING.comapFlatMap(name -> {
            try {
                return DataResult.success(Enum.valueOf(type, name));
            } catch (IllegalArgumentException exception) {
                return DataResult.error(() -> "Unknown " + type.getSimpleName() + " " + name);
            }
        }, Enum::name);
    }
}
