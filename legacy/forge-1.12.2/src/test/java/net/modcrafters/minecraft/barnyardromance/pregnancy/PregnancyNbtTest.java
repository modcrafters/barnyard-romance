package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.TraitsNbt;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalData;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.SkippedTime;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// A pregnancy and the breeding record as 1.12.2 saves them, under the newer versions' field names, and what a client
// is sent of them.
class PregnancyNbtTest {
    private static final UUID FATHER = UUID.fromString("00000000-0000-0000-0000-000000000001");
    private static final UUID BREEDER = UUID.fromString("00000000-0000-0000-0000-000000000002");

    @BeforeAll
    static void register() {
        PregnancySlices.register();
    }

    private static Pregnancy full() {
        NBTTagCompound young = new NBTTagCompound();
        young.setString("id", "minecraft:pig");
        return new Pregnancy(100L, 33_000L, "minecraft:pig", 1.1, 3, 0.8, 20_000, 0.6, Collections.singletonList(young),
                new PregnancyCare(500L, 10L, 20L, 2.0, 0.1), FATHER, new SkippedTime(90L, 1_090L), BREEDER,
                new SizeSettings(0.87, 1.13, 0.1));
    }

    @Test
    void everyFieldRoundTrips() {
        Pregnancy saved = full();
        Pregnancy read = PregnancyNbt.read(PregnancyNbt.write(saved));

        assertEquals(saved.conceivedAt(), read.conceivedAt());
        assertEquals(saved.durationTicks(), read.durationTicks());
        assertEquals(saved.fatherSpecies(), read.fatherSpecies());
        assertEquals(saved.fatherScale(), read.fatherScale());
        assertEquals(saved.litterSize(), read.litterSize());
        assertEquals(saved.motherFamiliarity(), read.motherFamiliarity());
        assertEquals(saved.fatherGrowthTicks(), read.fatherGrowthTicks());
        assertEquals(saved.fatherWeight(), read.fatherWeight());
        assertEquals(saved.litter(), read.litter());
        assertEquals(saved.care(), read.care());
        assertEquals(FATHER, read.fatherId());
        assertEquals(saved.seen(), read.seen());
        assertEquals(BREEDER, read.breederId());
        assertEquals(saved.fatherSizeRange(), read.fatherSizeRange());
    }

    @Test
    void fieldsHaveTheNewerVersionsNames() {
        NBTTagCompound tag = PregnancyNbt.write(full());

        assertEquals(100L, tag.getLong("conceivedAt"));
        assertEquals(33_000L, tag.getLong("durationTicks"));
        assertEquals(3, tag.getInteger("litterSize"));
        assertEquals(1, tag.getTagList("litter", 10).tagCount());
        assertEquals(500L, tag.getCompoundTag("care").getLong("bankedTicks"));
        assertEquals(90L, tag.getLong("seenAt"));
        assertEquals(0.87, tag.getCompoundTag("fatherSizeRange").getDouble("femaleScale"));
    }

    @Test
    void aClientIsNotSentTheLitterOrIds() {
        AnimalData data = new AnimalData();
        data.setPregnancy(full());
        AnimalData client = new AnimalData();
        client.read(data.writeForClient());

        Pregnancy seen = client.pregnancy().get();
        assertTrue(seen.litter().isEmpty());
        assertNull(seen.fatherId());
        assertNull(seen.breederId());
        assertFalse(seen.seen().seen());
        assertEquals(3, seen.litterSize());
        assertEquals(33_000L, seen.durationTicks());
    }

    @Test
    void aSaveWithoutTheOptionalFieldsTakesTheirDefaults() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setLong("conceivedAt", 5L);
        tag.setLong("durationTicks", 10L);
        tag.setString("fatherSpecies", "minecraft:cow");
        tag.setDouble("fatherScale", 1.0);
        tag.setInteger("litterSize", 1);

        Pregnancy read = PregnancyNbt.read(tag);

        assertEquals(0.5, read.fatherWeight());
        assertEquals(PregnancyCare.NONE, read.care());
        assertFalse(read.seen().seen());
        assertNull(read.fatherSizeRange());
        assertNull(PregnancyNbt.read(new NBTTagCompound()));
    }

    @Test
    void theBreedingRecordRoundTripsInline() {
        BreedingState breeding = new BreedingState(10L, "minecraft:pig", 20L, 30L, 0.75, 40L);
        AnimalTraits traits = AnimalTraits.of(Sex.FEMALE, 1.0).with(BREEDING, breeding);
        NBTTagCompound tag = TraitsNbt.write(traits);

        assertEquals(traits, TraitsNbt.read(tag));
        assertEquals(0.75, tag.getDouble("fertility"));
        assertEquals("minecraft:pig", tag.getString("lastBirthSpecies"));
        assertEquals(1.0, TraitsNbt.read(TraitsNbt.write(AnimalTraits.of(Sex.MALE, 1.0))).get(BREEDING).fertility());
    }
}
