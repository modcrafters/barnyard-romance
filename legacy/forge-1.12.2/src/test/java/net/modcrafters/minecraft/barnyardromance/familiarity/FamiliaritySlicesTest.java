package net.modcrafters.minecraft.barnyardromance.familiarity;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static org.junit.jupiter.api.Assertions.assertEquals;

// Familiarity as 1.12.2 saves it, inside the animal record, under the newer versions' field names.
class FamiliaritySlicesTest {
    @BeforeAll
    static void register() {
        FamiliaritySlices.register();
        FamiliaritySlices.register();
    }

    @Test
    void everyFieldRoundTrips() {
        FamiliarityState care = new FamiliarityState(0.65, 123_456L, new Hunger(10L, 9L, 8L), Origin.WILD, new Refusals(7L, 6L),
                new Upkeep(true, true, 5L, "barnyard_romance:trough", true));
        AnimalTraits traits = AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, care);

        assertEquals(traits, TraitsNbt.read(TraitsNbt.write(traits)));
    }

    @Test
    void fieldsSitInlineUnderTheNewerVersionsNames() {
        NBTTagCompound tag = TraitsNbt.write(AnimalTraits.of(Sex.MALE, 1.0).with(CARE, FamiliarityState.NONE.fed(0.4, 9L)));

        assertEquals(0.4, tag.getDouble("familiarity"));
        assertEquals(9L, tag.getLong("lastFedTick"));
        assertEquals(-1L, tag.getCompoundTag("hunger").getLong("lastAteDay"));
        assertEquals(-1L, tag.getLong("milkRefusedDay"));
    }

    @Test
    void aRecordWithoutFamiliarityReadsAsNone() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("sex", "FEMALE");
        tag.setDouble("scale", 1.0);

        FamiliarityState care = TraitsNbt.read(tag).get(CARE);

        assertEquals(0.0, care.familiarity());
        assertEquals(-1L, care.lastFedTick());
        assertEquals(Hunger.NONE, care.hunger());
        // No upkeep saved: a record from before it was kept.
        assertEquals(Upkeep.UNKNOWN, care.upkeep());
    }

    @Test
    void anOriginThisVersionDoesNotKnowReadsAsUnknown() {
        NBTTagCompound tag = TraitsNbt.write(AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.withOrigin(Origin.FARM)));
        tag.setString("origin", "MARS");

        assertEquals(Origin.UNKNOWN, TraitsNbt.read(tag).get(CARE).origin());
    }
}
