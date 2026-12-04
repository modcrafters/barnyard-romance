package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.text.English;
import net.modcrafters.minecraft.hearthlib.text.Text;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class InfoLineTest {
    private final SizeSettings size = new SizeSettings(0.8, 1.2, 0.1);

    @Test
    void aFemaleShowsTheFamiliarityAndFertilityGiven() {
        String text = English.of(InfoLine.format("Cow", "minecraft:cow", Optional.of(AnimalTraits.of(Sex.FEMALE, 0.90)), 0.90,
                AgeStage.ADULT, Optional.empty(), size, 0.4, 0.75, Text.EMPTY));
        assertEquals("Cow (minecraft:cow): XL female, scale 0.9000 (attribute 0.9000), adult, familiar 40%, growth 20m 0s, weight 50%, fertility 75%", text);
    }

    @Test
    void aMaleHasNoFertility() {
        String text = English.of(InfoLine.format("Pig", "minecraft:pig", Optional.of(AnimalTraits.of(Sex.MALE, 1.0)), 1.0,
                AgeStage.OLD, Optional.empty(), size, 1.0, 0.5, Text.EMPTY));
        assertEquals("Pig (minecraft:pig): S male, scale 1.0000 (attribute 1.0000), old, familiar 100%, growth 20m 0s, weight 50%", text);
    }

    @Test
    void anAnimalWithNoTraitsSaysSo() {
        String text = English.of(InfoLine.format("Bat", "minecraft:bat", Optional.empty(), 1.0, AgeStage.ADULT, Optional.empty(), size,
                0.0, -1.0, Text.EMPTY));
        assertEquals("Bat (minecraft:bat): unassigned, attribute 1.0000, adult", text);
    }
}
