package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.modcrafters.minecraft.barnyardromance.core.animal.Constitution;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeasonStateTest {
    private static final SeasonState FULL = new SeasonState(Optional.of(SubSeason.MID_WINTER),
            new SeasonState.Chill(SeasonState.Cause.BIRTH, 1234L, 2, 17L), SeasonState.Mark.FRAIL, 5_000L, 12L);

    @Test
    void roundTrip() {
        CompoundTag saved = (CompoundTag) SeasonSlices.SEASONS.codec().codec().encodeStart(NbtOps.INSTANCE, FULL).getOrThrow();
        assertEquals(FULL, SeasonSlices.SEASONS.codec().codec().parse(NbtOps.INSTANCE, (Tag) saved).getOrThrow());
    }

    @Test
    void noneSavesNothing() {
        CompoundTag saved = (CompoundTag) SeasonSlices.SEASONS.codec().codec().encodeStart(NbtOps.INSTANCE, SeasonState.NONE).getOrThrow();
        assertTrue(saved.isEmpty(), saved.toString());
    }

    @Test
    void constitutionDefaultSavesNothing() {
        CompoundTag saved = (CompoundTag) Constitution.SLICE.codec().codec().encodeStart(NbtOps.INSTANCE, Constitution.ONE).getOrThrow();
        assertTrue(saved.isEmpty(), saved.toString());
        CompoundTag frail = (CompoundTag) Constitution.SLICE.codec().codec().encodeStart(NbtOps.INSTANCE, new Constitution(0.8)).getOrThrow();
        assertEquals(new Constitution(0.8), Constitution.SLICE.codec().codec().parse(NbtOps.INSTANCE, (Tag) frail).getOrThrow());
    }
}
