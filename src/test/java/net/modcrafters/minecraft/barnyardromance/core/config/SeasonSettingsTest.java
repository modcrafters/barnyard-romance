package net.modcrafters.minecraft.barnyardromance.core.config;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeasonSettingsTest {
    @Test
    void defaults_matchSpec() {
        SeasonSettings d = SeasonSettings.DEFAULTS;
        assertTrue(d.enabled() && d.refusal() && d.chill() && d.eggs() && d.summerBorn() && d.rut() && d.wool() && d.milk() && d.hatching());
        assertEquals(0.25, d.winterRefusalChance());
        assertEquals(0.5, d.winterNoEggChance());
        assertEquals(0.6, d.chilledSpeed());
        assertEquals(1.5, d.chilledGrowth());
        assertEquals(0.75, d.chilledYield());
        assertEquals(3, d.tonicDoses());
        assertEquals(0.8, d.frailFactor());
        assertEquals(1.15, d.hardyFactor());
        assertEquals(0.75, d.summerGrowth());
        assertEquals(1.5, d.rutFightFactor());
        assertEquals(0.75, d.rutMatingCost());
        assertEquals(1.5, d.springWoolFactor());
        assertEquals(0.75, d.summerWoolFactor());
        assertEquals(1.15, d.springMilkFactor());
        assertEquals(0.85, d.winterMilkFactor());
        assertEquals(0.75, d.springHatchFactor());
        assertEquals(1.5, d.springThrownHatchFactor());
        assertEquals(9, d.warmLight());
    }

    @Test
    void missingBlock_usesDefaults() {
        assertEquals(SeasonSettings.DEFAULTS, BarnyardConfig.parse("{}").seasons());
        assertEquals(SeasonSettings.DEFAULTS, SeasonSettings.from(new JsonObject()));
    }

    @Test
    void badValues_areClampedOrDefaulted() {
        SeasonSettings settings = SeasonSettings.from(object("{\"winterRefusalChance\": 3, \"tonicDoses\": 0, \"chilledSpeed\": \"x\", \"warmLight\": 40, \"hardyFactor\": 0.5, \"rut\": \"maybe\"}"));
        assertEquals(1.0, settings.winterRefusalChance());
        assertEquals(1, settings.tonicDoses());
        assertEquals(0.6, settings.chilledSpeed());
        assertEquals(15, settings.warmLight());
        assertEquals(1.0, settings.hardyFactor());
        assertTrue(settings.rut());
    }

    @Test
    void switchesAndNumbersAreRead() {
        SeasonSettings settings = BarnyardConfig.parse("{\"seasons\": {\"enabled\": false, \"milk\": false, \"springMilkFactor\": 1.3}}").seasons();
        assertFalse(settings.enabled());
        assertFalse(settings.milk());
        assertEquals(1.3, settings.springMilkFactor());
    }

    @Test
    void roundTrip() {
        SeasonSettings settings = SeasonSettings.from(object("{\"enabled\": false, \"tonicDoses\": 5, \"frailFactor\": 0.7, \"wool\": false}"));
        assertEquals(settings, SeasonSettings.from(settings.toJson()));
        BarnyardConfig config = BarnyardConfig.parse("{\"seasons\": {\"tonicDoses\": 5}}");
        assertEquals(config.seasons(), BarnyardConfig.parse(config.toJson()).seasons());
    }

    @Test
    void speciesSwitch_turnsOneSpeciesOff() {
        BarnyardConfig config = BarnyardConfig.parse("{\"species\": {\"minecraft:cow\": {\"seasons\": false}}}");
        assertFalse(config.seasonsFor("minecraft:cow"));
        assertTrue(config.seasonsFor("minecraft:sheep"));
        assertEquals(config.toJson(), BarnyardConfig.parse(config.toJson()).toJson());
    }

    @Test
    void featureOff_turnsEverySpeciesOff() {
        BarnyardConfig config = BarnyardConfig.parse("{\"seasons\": {\"enabled\": false}}");
        assertFalse(config.seasonsFor("minecraft:sheep"));
    }

    private static JsonObject object(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }
}
