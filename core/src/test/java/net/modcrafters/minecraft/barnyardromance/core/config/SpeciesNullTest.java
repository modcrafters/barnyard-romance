package net.modcrafters.minecraft.barnyardromance.core.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

// A null in a species entry is the same as leaving the setting out, as it is for the settings outside species.
class SpeciesNullTest {
    private static final BarnyardConfig DEFAULTS = BarnyardConfig.parse("{}");

    private static BarnyardConfig withNull(String species, String setting) {
        return BarnyardConfig.parse("{\"species\": {\"" + species + "\": {\"" + setting + "\": null}}}");
    }

    @Test
    void sizesStayTheDefault() {
        SizeSettings usual = DEFAULTS.sizeFor("minecraft:cow");
        assertEquals(usual.femaleScale(), withNull("minecraft:cow", "femaleScale").sizeFor("minecraft:cow").femaleScale());
        assertEquals(usual.maleScale(), withNull("minecraft:cow", "maleScale").sizeFor("minecraft:cow").maleScale());
        assertEquals(usual.variation(), withNull("minecraft:cow", "scaleVariation").sizeFor("minecraft:cow").variation());
    }

    @Test
    void switchesStayTheDefault() {
        assertEquals(DEFAULTS.fightsFor("minecraft:cow"), withNull("minecraft:cow", "fights").fightsFor("minecraft:cow"));
        assertEquals(DEFAULTS.stewFor("minecraft:mooshroom"), withNull("minecraft:mooshroom", "stew").stewFor("minecraft:mooshroom"));
        assertEquals(DEFAULTS.shearingFor("minecraft:sheep"), withNull("minecraft:sheep", "shearing").shearingFor("minecraft:sheep"));
        assertEquals(DEFAULTS.seasonsFor("minecraft:cow"), withNull("minecraft:cow", "seasons").seasonsFor("minecraft:cow"));
        assertEquals(DEFAULTS.speciesEnabled("minecraft:cow"), withNull("minecraft:cow", "enabled").speciesEnabled("minecraft:cow"));
    }
}
