package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

// What the seasons did to an animal as 1.12.2 saves it, inside its record, under the newer versions' field names.
class SeasonSlicesTest {
    private static final AnimalTraits COW = AnimalTraits.of(Sex.FEMALE, 1.0);

    @BeforeAll
    static void register() {
        SeasonSlices.register();
        SeasonSlices.register();
    }

    @Test
    void everyFieldRoundTrips() {
        SeasonState state = new SeasonState(Optional.of(SubSeason.LATE_WINTER), new SeasonState.Chill(SeasonState.Cause.BIRTH, 12L, 2, 7L),
                SeasonState.Mark.FRAIL, 34L, 56L);
        AnimalTraits traits = COW.with(SEASONS, state).with(CONSTITUTION, 0.8);

        assertEquals(traits, TraitsNbt.read(TraitsNbt.write(traits)));
    }

    @Test
    void fieldsUseTheNewerVersionsNames() {
        NBTTagCompound tag = TraitsNbt.write(COW.with(CONSTITUTION, 1.15).with(SEASONS, SeasonState.NONE.withBornIn(Optional.of(SubSeason.MID_WINTER))
                .withChill(new SeasonState.Chill(SeasonState.Cause.SHEARING, 12L, 1, 7L))));

        assertEquals(1.15, tag.getDouble("constitution"));
        NBTTagCompound seasons = tag.getCompoundTag("seasons");
        assertEquals("MID_WINTER", seasons.getString("bornIn"));
        assertEquals("SHEARING", seasons.getCompoundTag("chill").getString("cause"));
        assertEquals(7L, seasons.getCompoundTag("chill").getLong("lastDoseDay"));
    }

    @Test
    void anUntouchedAnimalSavesNothing() {
        NBTTagCompound tag = TraitsNbt.write(COW);

        assertFalse(tag.hasKey("seasons"));
        assertFalse(tag.hasKey("constitution"));
        assertEquals(SeasonState.NONE, TraitsNbt.read(tag).get(SEASONS));
        assertEquals(1.0, TraitsNbt.read(tag).get(CONSTITUTION));
    }

    @Test
    void namesThisVersionDoesNotKnowReadAsNothing() {
        NBTTagCompound chill = new NBTTagCompound();
        chill.setString("cause", "BLIZZARD");
        NBTTagCompound seasons = new NBTTagCompound();
        seasons.setString("bornIn", "MONSOON");
        seasons.setString("mark", "LUCKY");
        seasons.setTag("chill", chill);
        NBTTagCompound tag = TraitsNbt.write(COW);
        tag.setTag("seasons", seasons);

        assertEquals(SeasonState.NONE, TraitsNbt.read(tag).get(SEASONS));
    }
}
