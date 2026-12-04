package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The 1.12.2 save formats of a hen's laying, a box egg and a wild egg, under the newer versions' field names.
class EggNbtTest {
    @Test
    void layingRoundTrips() {
        Laying laying = new Laying(12L, Arrays.asList(9_000, 9_000), 1, 1);
        NBTTagCompound tag = new NBTTagCompound();
        EggSlices.LAYING.write(laying, tag);

        assertEquals(laying, EggSlices.LAYING.read(tag));
        assertEquals(12L, tag.getCompoundTag("laying").getLong("day"));
    }

    @Test
    void oldLayingCountsEveryEggAsLaid() {
        NBTTagCompound laying = new NBTTagCompound();
        laying.setLong("day", 3L);
        laying.setIntArray("times", new int[]{7_000, 7_000, 7_000});
        laying.setInteger("next", 2);
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("laying", laying);

        assertEquals(2, EggSlices.LAYING.read(tag).laid());
    }

    @Test
    void anAnimalWithoutLayingReadsAsNone() {
        assertEquals(Laying.NONE, EggSlices.LAYING.read(new NBTTagCompound()));
        NBTTagCompound tag = new NBTTagCompound();
        EggSlices.LAYING.write(Laying.NONE, tag);
        assertFalse(tag.hasKey("laying"));
    }

    @Test
    void eggDataRoundTrips() {
        EggData data = new EggData("minecraft:chicken", UUID.randomUUID(), UUID.randomUUID(), 0.9, 20_000, 0.4, 0.7,
                1.1, 22_000, 0.6, "", 24_000L, 12_000L, new SizeSettings(0.87, 1.13, 0.1));
        EggData read = EggData.read(data.write());

        assertEquals(data.mother(), read.mother());
        assertEquals(data.father(), read.father());
        assertEquals(data.remainingTicks(), read.remainingTicks());
        assertEquals(data.sizeRange(), read.sizeRange());
        assertEquals(data.motherFamiliarity(), read.motherFamiliarity());
    }

    @Test
    void anEggWithoutAFatherOrRangeReadsWithout() {
        EggData data = new EggData("minecraft:chicken", UUID.randomUUID(), null, 1.0, 24_000, 0.5, 0.0, 1.0, 24_000, 0.5,
                "", 1L, 1L, null);
        EggData read = EggData.read(data.write());

        assertNull(read.father());
        assertNull(read.sizeRange());
        assertNull(EggData.read(new NBTTagCompound()));
    }

    @Test
    void wildEggsOfAKindSaveAlikeUntilAStart() {
        WildEgg one = WildEgg.of("minecraft:chicken", "");
        assertEquals(one.write(), WildEgg.of("minecraft:chicken", "").write());
        WildEgg started = one.withTicks(500L);
        assertTrue(WildEgg.read(started.write()).started());
        assertEquals(one.write(), started.outside().write());
    }
}
