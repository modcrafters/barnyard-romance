package net.modcrafters.minecraft.barnyardromance.drops;

import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SizedDropsTest {
    private static final BarnyardConfig CONFIG = BarnyardConfig.parse("{}");
    private static final SizeSettings COW = CONFIG.sizeFor("minecraft:cow");

    private static int count(Sex sex, double scale, boolean old, String item, boolean sized, int count) {
        return SizedDrops.count(CONFIG, "minecraft:cow", sex, scale, old, item, () -> sized, count, () -> 0.5);
    }

    @Test
    void leatherGoesByTheSpeciesOwnBaseForEachSex() {
        assertEquals(4, count(Sex.FEMALE, 2.0 * COW.femaleScale(), false, "minecraft:leather", true, 2));
        assertEquals(5, count(Sex.MALE, 2.0 * COW.maleScale(), false, "minecraft:leather", true, 2));
        assertEquals(3, count(Sex.FEMALE, 2.0 * COW.femaleScale(), true, "minecraft:leather", true, 2));
    }

    @Test
    void meatGoesByItsCurveOverTheDefaultRange() {
        SizeSettings range = CONFIG.defaultSize();
        assertEquals(3, count(Sex.FEMALE, range.smallest(), false, "minecraft:beef", false, 1));
        assertEquals(9, count(Sex.FEMALE, range.largest(), false, "minecraft:beef", false, 1));
    }

    @Test
    void anythingElseAndNothingAtAllAreLeftAlone() {
        assertEquals(2, count(Sex.MALE, 2.0 * COW.maleScale(), false, "minecraft:stick", false, 2));
        assertEquals(0, count(Sex.MALE, 2.0 * COW.maleScale(), false, "minecraft:beef", false, 0));
    }

    // A species with sizes of its own gives the least meat from its own smallest and the most from its own largest.
    @Test
    void meatGoesByTheSpeciesOwnRange() {
        BarnyardConfig config = BarnyardConfig.parse("{\"species\": {\"minecraft:cow\": {\"femaleScale\": 1.6, \"maleScale\": 2.0}}}");
        SizeSettings range = config.sizeFor("minecraft:cow");
        assertEquals(3, SizedDrops.count(config, "minecraft:cow", Sex.FEMALE, range.smallest(), false, "minecraft:beef", () -> false, 1, () -> 0.5));
        assertEquals(9, SizedDrops.count(config, "minecraft:cow", Sex.FEMALE, range.largest(), false, "minecraft:beef", () -> false, 1, () -> 0.5));
    }
}
