package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// An animal's record as 1.12.2 saves it: every field round-trips, under the newer versions' names, and fields a save
// lacks read as the newer versions read them.
class TraitsNbtTest {
    @Test
    void everyFieldRoundTrips() {
        AnimalTraits traits = AnimalTraits.of(Sex.FEMALE, 0.93)
                .withGrowthTicks(12345)
                .withWeight(0.8)
                .withBornTick(77L)
                .withLineage(new Lineage(UUID.randomUUID(), UUID.randomUUID()))
                .withSizeRange(new SizeSettings(0.87, 1.13, 0.1));

        assertEquals(traits, TraitsNbt.read(TraitsNbt.write(traits)));
    }

    @Test
    void anUnknownParentAndNoRangeRoundTrip() {
        AnimalTraits traits = AnimalTraits.of(Sex.MALE, 1.1).withLineage(new Lineage(UUID.randomUUID(), null));

        AnimalTraits read = TraitsNbt.read(TraitsNbt.write(traits));

        assertEquals(traits, read);
        assertNull(read.lineage().father());
        assertEquals(Optional.empty(), read.sizeRange());
    }

    @Test
    void fieldsUseTheNewerVersionsNames() {
        NBTTagCompound tag = TraitsNbt.write(AnimalTraits.of(Sex.FEMALE, 0.9).withSizeRange(new SizeSettings(0.87, 1.13, 0.1)));

        assertEquals("FEMALE", tag.getString("sex"));
        assertEquals(0.9, tag.getDouble("scale"));
        assertEquals(0.1, tag.getCompoundTag("sizeRange").getDouble("scaleVariation"));
    }

    @Test
    void missingFieldsReadAsDefaults() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setString("sex", "MALE");
        tag.setDouble("scale", 1.2);

        AnimalTraits read = TraitsNbt.read(tag);

        assertEquals(Growth.wild(), read.growthTicks());
        assertEquals(0.5, read.weight());
        assertEquals(-1L, read.bornTick());
        assertEquals(Lineage.UNKNOWN, read.lineage());
    }

    @Test
    void aCompoundWithoutASexIsNoRecord() {
        assertNull(TraitsNbt.read(new NBTTagCompound()));
        NBTTagCompound garbage = new NBTTagCompound();
        garbage.setString("sex", "WHATEVER");
        assertNull(TraitsNbt.read(garbage));
    }
}
