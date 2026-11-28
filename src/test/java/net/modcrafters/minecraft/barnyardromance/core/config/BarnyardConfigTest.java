package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.barnyardromance.BarnyardFeatures;
import net.modcrafters.minecraft.barnyardromance.breeding.ScaleRoll;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.SexRoll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BarnyardConfigTest {
    // Naturalist registers its tracked-by-default species.
    @BeforeAll
    static void installFeatures() {
        BarnyardFeatures.ensureInstalled();
    }

    @AfterEach
    void restoreTags() {
        BarnyardConfig.setIncludedByTag(id -> false);
        BarnyardConfig.setExcludedByTag(id -> false);
    }

    @Test
    void vanillaFarmWorkingAndPetsAreTracked() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        for (String id : List.of("cow", "mooshroom", "sheep", "goat", "pig", "chicken", "rabbit", "hoglin", "horse", "donkey",
                "mule", "llama", "trader_llama", "camel", "wolf", "cat")) {
            assertTrue(config.speciesEnabled("minecraft:" + id), id);
        }
        assertEquals(16, BuiltInSpecies.VANILLA.size());
    }

    @Test
    void wildVanillaAnimalsAreNot() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        for (String id : List.of("fox", "ocelot", "panda", "polar_bear", "bee", "turtle", "axolotl", "frog", "armadillo", "sniffer",
                "strider", "parrot", "skeleton_horse", "zombie_horse")) {
            assertFalse(config.speciesEnabled("minecraft:" + id), id);
        }
    }

    @Test
    void shearingTurnsMooshroomsAndMoobloomsIntoCows() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertEquals(Optional.of("minecraft:cow"), config.shearsInto("minecraft:mooshroom"));
        assertEquals(Optional.of("minecraft:cow"), config.shearsInto("friendsandfoes:moobloom"));
        assertEquals(Optional.empty(), config.shearsInto("minecraft:sheep"));
    }

    @Test
    void naturalistDeerIsOut() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertFalse(config.speciesEnabled("naturalist:deer"));
        for (String id : List.of("boar", "duck", "turkey", "ostrich")) {
            assertTrue(config.speciesEnabled("naturalist:" + id), id);
        }
    }

    @Test
    void unknownModAnimalsAreOut() {
        assertFalse(BarnyardConfig.parse("{}").speciesEnabled("somemod:cow"));
    }

    @Test
    void explicitEnabledBringsOneBack() {
        assertTrue(BarnyardConfig.parse("""
                { "species": { "minecraft:fox": { "enabled": true } } }
                """).speciesEnabled("minecraft:fox"));
    }

    @Test
    void includedTagBringsOneBack() {
        BarnyardConfig.setIncludedByTag("somemod:cow"::equals);

        assertTrue(BarnyardConfig.parse("{}").speciesEnabled("somemod:cow"));
    }

    @Test
    void excludeBeatsIncludedTag() {
        BarnyardConfig.setIncludedByTag("somemod:cow"::equals);

        assertFalse(BarnyardConfig.parse("""
                { "exclude": ["somemod:*"] }
                """).speciesEnabled("somemod:cow"));
    }

    @Test
    void ignoringTagsSkipsBothTags() {
        BarnyardConfig.setIncludedByTag("somemod:cow"::equals);
        BarnyardConfig.setExcludedByTag("minecraft:pig"::equals);
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertFalse(config.speciesEnabledIgnoringTags("somemod:cow"));
        assertTrue(config.speciesEnabledIgnoringTags("minecraft:pig"));
        assertFalse(config.speciesEnabled("minecraft:pig"));
    }

    @Test
    void tamesThroughFamiliarity() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.tamesThroughFamiliarity("naturalist:duck"));
        assertFalse(config.tamesThroughFamiliarity("minecraft:cow"));
        assertFalse(BarnyardConfig.parse("""
                { "exclude": ["naturalist:duck"] }
                """).tamesThroughFamiliarity("naturalist:duck"));
    }

    @Test
    void hungerDefaultsWhenMissing() {
        assertEquals(HungerSettings.DEFAULTS, BarnyardConfig.parse("{}").hunger());
    }

    @Test
    void hungerBlockParses() {
        assertEquals(new HungerSettings(false, 0.0, 2.0, HungerSettings.CatchUp.ONE_DAY), BarnyardConfig.parse("""
                { "hunger": { "hurts": false, "minHealth": 0, "dailyDamage": 2, "catchUp": "ONE_DAY" } }
                """).hunger());
    }

    @Test
    void catchUpIgnoresCase() {
        assertEquals(HungerSettings.CatchUp.NONE, BarnyardConfig.parse("""
                { "hunger": { "catchUp": "none" } }
                """).hunger().catchUp());
        assertEquals(HungerSettings.CatchUp.ONE_DAY, BarnyardConfig.parse("""
                { "hunger": { "catchUp": "one_day" } }
                """).hunger().catchUp());
        assertEquals(HungerSettings.CatchUp.EVERY_DAY, BarnyardConfig.parse("""
                { "hunger": { "catchUp": "Every_Day" } }
                """).hunger().catchUp());
    }

    @Test
    void unknownCatchUpFallsBackToEveryDay() {
        assertEquals(HungerSettings.CatchUp.EVERY_DAY, BarnyardConfig.parse("""
                { "hunger": { "catchUp": "SOMETIMES" } }
                """).hunger().catchUp());
    }

    @Test
    void negativeNumbersClampToZero() {
        HungerSettings hunger = BarnyardConfig.parse("""
                { "hunger": { "minHealth": -3, "dailyDamage": -1 } }
                """).hunger();

        assertEquals(0.0, hunger.minHealth());
        assertEquals(0.0, hunger.dailyDamage());
    }

    @Test
    void hungerRoundTrips() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "hunger": { "hurts": false, "minHealth": 2.5, "dailyDamage": 3, "catchUp": "NONE" } }
                """);

        assertEquals(config.hunger(), BarnyardConfig.parse(config.toJson()).hunger());
    }

    @Test
    void goatLongJumpsAreOffByDefault() {
        assertFalse(BarnyardConfig.parse("{}").goatLongJumps());
        assertFalse(BarnyardConfig.defaults().goatLongJumps());
    }

    @Test
    void goatLongJumpsRoundTrip() {
        BarnyardConfig config = BarnyardConfig.parse("{\"goatLongJumps\": true}");

        assertTrue(config.goatLongJumps());
        assertTrue(BarnyardConfig.parse(config.toJson()).goatLongJumps());
    }

    // 1.20.1 draws sizes with its own hooks, which another mod could clash with, so only its config has the switch.
    //? if <1.20.5 {
    /*@Test
    void visibleSizeIsOnByDefaultAndWritten() {
        assertTrue(BarnyardConfig.parse("{}").visibleSize());
        assertTrue(BarnyardConfig.defaults().visibleSize());
        assertTrue(BarnyardConfig.defaults().toJson().contains("\"visibleSize\": true"));
    }

    @Test
    void visibleSizeRoundTrips() {
        BarnyardConfig config = BarnyardConfig.parse("{\"visibleSize\": false}");

        assertFalse(config.visibleSize());
        assertFalse(BarnyardConfig.parse(config.toJson()).visibleSize());
    }
    *///?} else {
    @Test
    void visibleSizeIsNotWrittenOnNewerVersions() {
        assertFalse(BarnyardConfig.defaults().toJson().contains("visibleSize"));
        assertTrue(BarnyardConfig.parse("{\"visibleSize\": false}").visibleSize());
    }
    //?}

    @Test
    void colouredSheepAndSheepDyeingAreOffByDefault() {
        assertFalse(BarnyardConfig.parse("{}").colouredSheep());
        assertFalse(BarnyardConfig.parse("{}").sheepDyeing());
        assertFalse(BarnyardConfig.defaults().colouredSheep());
        assertFalse(BarnyardConfig.defaults().sheepDyeing());
    }

    @Test
    void colouredSheepAndSheepDyeingRoundTrip() {
        BarnyardConfig config = BarnyardConfig.parse("{\"colouredSheep\": true, \"sheepDyeing\": true}");

        assertTrue(config.colouredSheep());
        assertTrue(config.sheepDyeing());
        assertTrue(BarnyardConfig.parse(config.toJson()).colouredSheep());
        assertTrue(BarnyardConfig.parse(config.toJson()).sheepDyeing());
    }

    @Test
    void milkConversionIsOffByDefault() {
        assertFalse(BarnyardConfig.parse("{}").milkConversion());
        assertFalse(BarnyardConfig.defaults().milkConversion());
    }

    @Test
    void milkConversionRoundTrips() {
        BarnyardConfig config = BarnyardConfig.parse("{\"milkConversion\": true}");

        assertTrue(config.milkConversion());
        assertTrue(BarnyardConfig.parse(config.toJson()).milkConversion());
    }

    @Test
    void herdSticksAreOffByDefault() {
        assertFalse(BarnyardConfig.parse("{}").herdSticks());
    }

    @Test
    void aConfigCanTurnHerdSticksOn() {
        assertTrue(BarnyardConfig.parse("{\"herdSticks\": true}").herdSticks());
    }

    @Test
    void theFileWinsOverTheDefault() {
        System.setProperty("barnyard_romance.herd_sticks", "true");
        try {
            assertTrue(BarnyardConfig.parse("{}").herdSticks());
            assertFalse(BarnyardConfig.parse("{\"herdSticks\": false}").herdSticks());
        } finally {
            System.clearProperty("barnyard_romance.herd_sticks");
        }
    }

    @Test
    void emptyConfigUsesTheDesignDefaults() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.speciesEnabled("minecraft:cow"));
        assertEquals(Sex.FEMALE, SexRoll.roll(0.49, config.femaleRatio()));
        assertEquals(Sex.MALE, SexRoll.roll(0.5, config.femaleRatio()));
        SizeSettings size = config.sizeFor("minecraft:cow");
        assertEquals(0.77, ScaleRoll.roll(Sex.FEMALE, size, 0.0), 1.0e-9);
        assertEquals(1.23, ScaleRoll.roll(Sex.MALE, size, 1.0), 1.0e-9);
    }

    @Test
    void dietOverrideReadsAndWrites() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:pig": { "diet": "barnyard_romance:grazer" } } }
                """);

        assertEquals("barnyard_romance:grazer", config.dietOverride("minecraft:pig"));
        assertEquals(null, config.dietOverride("minecraft:cow"));
        assertEquals("barnyard_romance:grazer", BarnyardConfig.parse(config.toJson()).dietOverride("minecraft:pig"));
        assertThrows(IllegalArgumentException.class, () -> BarnyardConfig.parse("""
                { "species": { "minecraft:pig": { "diet": 3 } } }
                """));
    }

    @Test
    void speciesEntriesOverrideOnlyTheFieldsTheySet() {
        BarnyardConfig config = BarnyardConfig.parse("""
                {
                  "species": {
                    "minecraft:chicken": { "femaleScale": 0.8, "scaleVariation": 0.01 },
                    "minecraft:cow": { "enabled": false, "maleScale": 1.4 }
                  }
                }
                """);

        assertFalse(config.speciesEnabled("minecraft:cow"));
        assertTrue(config.speciesEnabled("minecraft:chicken"));
        assertEquals(new SizeSettings(0.8, 1.13, 0.01), config.sizeFor("minecraft:chicken"));
        assertEquals(new SizeSettings(0.87, 1.4, 0.1), config.sizeFor("minecraft:cow"));
        assertEquals(new SizeSettings(0.87, 1.13, 0.1), config.sizeFor("minecraft:pig"));
    }

    @Test
    void turningTheModOffDisablesEverySpecies() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "enabled": false, "species": { "minecraft:pig": { "enabled": true } } }
                """);

        assertFalse(config.speciesEnabled("minecraft:pig"));
    }

    @Test
    void outOfRangeNumbersAreClampedBeforeTheyAffectRolls() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "femaleRatio": 2, "scaleVariation": -3, "femaleScale": 0.9 }
                """);

        assertEquals(Sex.FEMALE, SexRoll.roll(0.99, config.femaleRatio()));
        SizeSettings size = config.sizeFor("minecraft:sheep");
        assertEquals(0.9, ScaleRoll.roll(Sex.FEMALE, size, 0.0), 1.0e-9);
        assertEquals(0.9, ScaleRoll.roll(Sex.FEMALE, size, 1.0), 1.0e-9);
    }

    @Test
    void brokenJsonIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> BarnyardConfig.parse("{"));
    }

    @Test
    void pregnancyDefaultsToOneDayAndOneBabyForUnknownSpecies() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.pregnancyEnabled());
        assertEquals(new Range(24_000, 24_000), config.pregnancyRange("mod:unknown"));
        assertEquals(new Range(1, 1), config.litterRange("mod:unknown"));
    }

    @Test
    void speciesCanShortenPregnancyAndRaiseTheLitter() {
        BarnyardConfig config = BarnyardConfig.parse("""
                {
                  "species": {
                    "minecraft:chicken": { "pregnancyTicks": 12000, "litterSize": 3 }
                  }
                }
                """);

        assertEquals(new Range(12_000, 12_000), config.pregnancyRange("minecraft:chicken"));
        assertEquals(new Range(3, 3), config.litterRange("minecraft:chicken"));
        assertEquals(new Range(60_000, 72_000), config.pregnancyRange("minecraft:cow"));
    }

    @Test
    void legacyLitterSizeMeansAFixedLitter() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "litterSize": 3 }
                """);

        assertEquals(new Range(3, 3), config.litterRange("x:y"));
    }

    @Test
    void invertedRangesAreSwapped() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:pig": { "litterMin": 5, "litterMax": 2 } } }
                """);

        assertEquals(new Range(2, 5), config.litterRange("minecraft:pig"));
    }

    @Test
    void outOfRangeRangesAreClamped() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "litterMin": -4, "litterMax": 40, "pregnancyTicksMin": -10, "pregnancyTicksMax": 9000000 }
                """);

        assertEquals(new Range(1, 8), config.litterRange("mod:unknown"));
        assertEquals(new Range(1, 480_000), config.pregnancyRange("mod:unknown"));
    }

    @Test
    void userValueBeatsPresetBeatsGlobal() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:pig": { "litterMax": 6 } } }
                """);

        assertEquals(new Range(2, 6), config.litterRange("minecraft:pig"));
        assertEquals(new Range(1, 1), config.litterRange("minecraft:cow"));
        assertEquals(new Range(60_000, 72_000), config.pregnancyRange("minecraft:cow"));
        assertEquals(new Range(1, 1), config.litterRange("mod:unknown"));
        assertEquals(new Range(24_000, 24_000), config.pregnancyRange("mod:unknown"));
    }

    @Test
    void rangesRoundTripThroughTheConfigFileText() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "litterMin": 2, "litterMax": 3, "species": { "minecraft:pig": { "pregnancyTicksMin": 100, "pregnancyTicksMax": 200 } } }
                """);
        BarnyardConfig parsed = BarnyardConfig.parse(config.toJson());

        assertEquals(new Range(2, 3), parsed.litterRange("mod:unknown"));
        assertEquals(new Range(100, 200), parsed.pregnancyRange("minecraft:pig"));
    }

    @Test
    void pregnancyCanBeTurnedOffWithoutDisablingSexAndSize() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "pregnancyEnabled": false }
                """);

        assertFalse(config.pregnancyEnabled());
        assertTrue(config.speciesEnabled("minecraft:cow"));
    }

    @Test
    void agesDefaultThenGlobalThenSpecies() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "oldAfterTicks": 500000, "species": { "minecraft:rabbit": { "youngTicks": 12000, "deathAfterTicks": 0 } } }
                """);

        assertEquals(AgeSettings.DEFAULTS, BarnyardConfig.defaults().ageFor("minecraft:cow"));
        assertEquals(new AgeSettings(24_000L, 500_000L, 1_440_000L), config.ageFor("minecraft:cow"));
        assertEquals(new AgeSettings(12_000L, 500_000L, 0L), config.ageFor("minecraft:rabbit"));
    }

    @Test
    void badAgesAreClamped() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "youngTicks": -5, "deathAfterTicks": 999999999999, "species": { "minecraft:pig": { "oldAfterTicks": -1 } } }
                """);

        assertEquals(new AgeSettings(0L, 720_000L, 24_000_000L), config.ageFor("minecraft:cow"));
        assertEquals(new AgeSettings(0L, 0L, 24_000_000L), config.ageFor("minecraft:pig"));
    }

    @Test
    void agesRoundTripThroughTheConfigFileText() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "youngTicks": 100, "species": { "minecraft:pig": { "oldAfterTicks": 200, "deathAfterTicks": 300 } } }
                """);
        BarnyardConfig parsed = BarnyardConfig.parse(config.toJson());

        assertEquals(new AgeSettings(100L, 720_000L, 1_440_000L), parsed.ageFor("minecraft:cow"));
        assertEquals(new AgeSettings(100L, 200L, 300L), parsed.ageFor("minecraft:pig"));
    }

    @Test
    void defaultsRoundTripThroughTheConfigFileText() {
        String json = BarnyardConfig.defaults().toJson();
        BarnyardConfig parsed = BarnyardConfig.parse(json);

        assertTrue(json.contains("\"femaleScale\""));
        assertEquals(0.5, parsed.femaleRatio(), 1.0e-9);
        assertEquals(new SizeSettings(0.87, 1.13, 0.1), parsed.sizeFor("minecraft:cow"));
        assertTrue(parsed.speciesEnabled("minecraft:cow"));
    }

    @Test
    void newInstallsGetGentlerSizes() {
        assertEquals(new SizeSettings(0.87, 1.13, 0.1), BarnyardConfig.parse("{}").sizeFor("minecraft:cow"));
    }

    @Test
    void bellyDefaults() {
        assertEquals(BellySettings.DEFAULTS, BarnyardConfig.parse("{}").bellyFor("minecraft:cow"));
    }

    @Test
    void bellyPerSpecies() {
        BarnyardConfig config = BarnyardConfig.parse("""
                {"bellyMaxWiden": 0.2, "bellyStart": 0.5, "species": {"minecraft:pig": {"bellyMaxWiden": 0.3}}}
                """);

        assertEquals(new BellySettings(0.3, 0.5), config.bellyFor("minecraft:pig"));
        assertEquals(new BellySettings(0.2, 0.5), config.bellyFor("minecraft:cow"));
    }

    @Test
    void bellyIsClamped() {
        assertEquals(new BellySettings(0.0, 0.99), BarnyardConfig.parse("{\"bellyMaxWiden\": -1, \"bellyStart\": 1.5}").bellyFor("minecraft:cow"));
        assertEquals(new BellySettings(1.0, 0.0), BarnyardConfig.parse("{\"bellyMaxWiden\": 5, \"bellyStart\": -1}").bellyFor("minecraft:cow"));
        assertEquals(new BellySettings(1.0, 0.0), BarnyardConfig.parse("""
                {"species": {"minecraft:cow": {"bellyMaxWiden": 5, "bellyStart": -1}}}
                """).bellyFor("minecraft:cow"));
    }

    @Test
    void bellyRoundTrips() {
        BarnyardConfig config = BarnyardConfig.parse("""
                {"bellyMaxWiden": 0.2, "species": {"minecraft:pig": {"bellyStart": 0.6}}}
                """);

        BarnyardConfig parsed = BarnyardConfig.parse(config.toJson());

        assertEquals(new BellySettings(0.2, 0.6), parsed.bellyFor("minecraft:pig"));
        assertEquals(new BellySettings(0.2, 0.4), parsed.bellyFor("minecraft:cow"));
    }

    @Test
    void excludeById() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["minecraft:parrot"] }
                """);

        assertFalse(config.speciesEnabled("minecraft:parrot"));
        assertTrue(config.speciesEnabled("minecraft:cow"));
    }

    @Test
    void excludeWholeMod() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["somemod:*"] }
                """);

        assertFalse(config.speciesEnabled("somemod:yak"));
        assertTrue(config.speciesEnabled("minecraft:cow"));
    }

    @Test
    void explicitEnabledBeatsExclude() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["somemod:*"], "species": { "somemod:yak": { "enabled": true } } }
                """);

        assertTrue(config.speciesEnabled("somemod:yak"));
        assertFalse(config.speciesEnabled("somemod:ox"));
    }

    @Test
    void explicitEnabledBeatsTag() {
        BarnyardConfig.setExcludedByTag("minecraft:cow"::equals);
        try {
            assertFalse(BarnyardConfig.parse("{}").speciesEnabled("minecraft:cow"));
            assertTrue(BarnyardConfig.parse("""
                    { "species": { "minecraft:cow": { "enabled": true } } }
                    """).speciesEnabled("minecraft:cow"));
        } finally {
            BarnyardConfig.setExcludedByTag(id -> false);
        }
    }

    @Test
    void explicitDisabledStaysOff() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:cow": { "enabled": false } } }
                """);

        assertFalse(config.speciesEnabled("minecraft:cow"));
    }

    @Test
    void malformedExcludeEntriesAreSkipped() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["", "nocolon", 5, ":*", "minecraft:parrot"] }
                """);

        assertEquals(java.util.List.of("minecraft:parrot"), config.exclude());
        assertTrue(config.speciesEnabled("minecraft:cow"));
        assertFalse(config.speciesEnabled("minecraft:parrot"));
    }

    @Test
    void excludeRoundTrips() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["somemod:*", "minecraft:parrot"] }
                """);

        assertEquals(java.util.List.of("somemod:*", "minecraft:parrot"), BarnyardConfig.parse(config.toJson()).exclude());
        assertEquals(java.util.List.of(), BarnyardConfig.parse("{}").exclude());
    }

    @Test
    void livestockFightByDefault() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.fightsFor("minecraft:cow"));
        assertTrue(config.fightsFor("minecraft:chicken"));
        assertTrue(config.fightsFor("naturalist:turkey"));
        assertFalse(config.fightsFor("minecraft:wolf"));
        assertFalse(config.fightsFor("minecraft:horse"));
        assertFalse(config.fightsFor("minecraft:fox"));
        assertFalse(config.fightsFor("modded:yak"));
    }

    @Test
    void speciesEntriesSwitchFightingOnAndOff() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:cow": { "fights": false }, "modded:yak": { "enabled": true, "fights": true } } }
                """);

        assertFalse(config.fightsFor("minecraft:cow"));
        assertTrue(config.fightsFor("modded:yak"));
        BarnyardConfig reread = BarnyardConfig.parse(config.toJson());
        assertFalse(reread.fightsFor("minecraft:cow"));
        assertTrue(reread.fightsFor("modded:yak"));
    }

    @Test
    void stewPresets() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.stewFor("minecraft:mooshroom"));
        assertFalse(config.stewFor("minecraft:cow"));
    }

    @Test
    void stewFromConfig() {
        BarnyardConfig config = BarnyardConfig.parse("{\"species\":{\"minecraft:cow\":{\"stew\":true}}}");

        assertTrue(config.stewFor("minecraft:cow"));
        assertTrue(BarnyardConfig.parse(config.toJson()).stewFor("minecraft:cow"));
        assertFalse(BarnyardConfig.parse("{\"species\":{\"minecraft:mooshroom\":{\"stew\":false}}}").stewFor("minecraft:mooshroom"));
        assertFalse(BarnyardConfig.parse("{\"species\":{\"minecraft:mooshroom\":{\"enabled\":false}}}").stewFor("minecraft:mooshroom"));
    }

    @Test
    void shearingDefaultsOnAndCanBeSwitchedOff() {
        BarnyardConfig defaults = BarnyardConfig.parse("{}");
        BarnyardConfig off = BarnyardConfig.parse("{\"species\":{\"minecraft:mooshroom\":{\"shearing\":false}}}");

        assertTrue(defaults.shearingFor("minecraft:cow"));
        assertTrue(defaults.shearingFor("minecraft:mooshroom"));
        assertFalse(off.shearingFor("minecraft:mooshroom"));
        assertTrue(off.shearingFor("minecraft:sheep"));
        assertFalse(BarnyardConfig.parse(off.toJson()).shearingFor("minecraft:mooshroom"));
        assertFalse(BarnyardConfig.parse("{\"species\":{\"minecraft:mooshroom\":{\"enabled\":false}}}").shearingFor("minecraft:mooshroom"));
    }

    @Test
    void chickenLaysByDefault() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.eggsFor("minecraft:chicken").enabled());
        assertEquals(EggSettings.CHICKEN, config.eggsFor("minecraft:chicken"));
        assertEquals(EggSettings.NONE, config.eggsFor("minecraft:cow"));
    }

    @Test
    void eggsBlockOverridesPreset() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:chicken": { "eggs": { "largePerDay": 4, "hatchTicksMin": 100, "hatchTicksMax": 200 } } } }
                """);

        EggSettings eggs = config.eggsFor("minecraft:chicken");
        assertEquals(4, eggs.largePerDay());
        assertEquals(new Range(100L, 200L), eggs.hatchTicks());
        assertEquals(EggSettings.CHICKEN.smallPerDay(), eggs.smallPerDay());
        assertEquals(EggSettings.CHICKEN.roosterRange(), eggs.roosterRange());
        assertEquals(eggs, BarnyardConfig.parse(config.toJson()).eggsFor("minecraft:chicken"));
    }

    @Test
    void eggsBlockIsReadOnceButTagsStillExclude() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:chicken": { "eggs": { "largePerDay": 4 } } } }
                """);

        assertSame(config.eggsFor("minecraft:chicken"), config.eggsFor("minecraft:chicken"));
        try {
            BarnyardConfig.setExcludedByTag("minecraft:chicken"::equals);
            assertEquals(EggSettings.NONE, config.eggsFor("minecraft:chicken"));
        } finally {
            BarnyardConfig.setExcludedByTag(id -> false);
        }
        assertEquals(4, config.eggsFor("minecraft:chicken").largePerDay());
    }

    @Test
    void eggsBlockCanMakeAnyBirdLay() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "somemod:duck": { "enabled": true, "eggs": { "enabled": true, "plainEgg": "somemod:duck_egg" } } } }
                """);

        EggSettings eggs = config.eggsFor("somemod:duck");
        assertTrue(eggs.enabled());
        assertEquals("somemod:duck_egg", eggs.plainEgg());
        assertEquals(EggSettings.CHICKEN.hatchTicks(), eggs.hatchTicks());
    }

    @Test
    void badEggValuesKeepTheirDefaults() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "minecraft:chicken": { "eggs": { "smallPerDay": "lots", "thrownHatchChance": 7 } } } }
                """);

        EggSettings eggs = config.eggsFor("minecraft:chicken");
        assertEquals(EggSettings.CHICKEN.smallPerDay(), eggs.smallPerDay());
        assertEquals(1.0, eggs.thrownHatchChance(), 1.0e-9);
    }

    @Test
    void excludedChickenDoesNotLay() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["minecraft:chicken"] }
                """);

        assertEquals(EggSettings.NONE, config.eggsFor("minecraft:chicken"));
        assertFalse(config.eggsFor("minecraft:chicken").enabled());
    }

    @Test
    void duckModBirdsAreTrackedAndLay() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        for (String bird : List.of("duck", "goose")) {
            String id = "untitledduckmod:" + bird;
            assertTrue(config.speciesEnabled(id), id);
            assertTrue(config.eggsFor(id).enabled(), id);
            assertEquals("untitledduckmod:" + bird + "_egg", config.eggsFor(id).plainEgg(), id);
            assertTrue(config.fightsFor(id), id);
            assertTrue(config.tamesThroughFamiliarity(id), id);
        }
        assertFalse(config.speciesEnabled("untitledduckmod:some_future_bird"));
    }

    @Test
    void duckModBirdsHaveTamingFoodTags() {
        assertEquals(java.util.Optional.of("untitledduckmod:duck_taming_food"), SpeciesPresets.tamingFoodTag("untitledduckmod:duck"));
        assertEquals(java.util.Optional.of("untitledduckmod:goose_taming_food"), SpeciesPresets.tamingFoodTag("untitledduckmod:goose"));
        assertEquals(java.util.Optional.empty(), SpeciesPresets.tamingFoodTag("naturalist:duck"));
    }

    @Test
    void moobloomPresets() {
        BarnyardConfig config = BarnyardConfig.parse("{}");
        String id = "friendsandfoes:moobloom";

        assertTrue(config.speciesEnabled(id));
        assertEquals(config.pregnancyRange("minecraft:cow"), config.pregnancyRange(id));
        assertEquals(config.litterRange("minecraft:cow"), config.litterRange(id));
        assertEquals(new Range(60_000, 72_000), config.pregnancyRange(id));
        assertEquals(java.util.Set.of(new MilkEntry("minecraft:bucket", "minecraft:milk_bucket", null),
                new MilkEntry("meadow:wooden_bucket", "meadow:wooden_milk_bucket", null)),
                java.util.Set.copyOf(config.milkFor(id).entries()));
        assertTrue(config.stewFor(id));
        assertTrue(config.fightsFor(id));
        assertFalse(config.speciesEnabled("friendsandfoes:crab"));
        assertFalse(config.speciesEnabled("friendsandfoes:penguin"));
    }

    @Test
    void meadowPresets() {
        BarnyardConfig config = BarnyardConfig.parse("{}");
        for (String id : java.util.List.of("meadow:water_buffalo", "meadow:wooly_cow")) {
            assertTrue(config.speciesEnabled(id), id);
            assertEquals(new Range(60_000, 72_000), config.pregnancyRange(id), id);
            assertEquals(config.litterRange("minecraft:cow"), config.litterRange(id), id);
            assertTrue(config.fightsFor(id), id);
            assertFalse(config.stewFor(id), id);
        }
        assertEquals(java.util.Set.of(new MilkEntry("minecraft:bucket", "minecraft:milk_bucket", null),
                new MilkEntry("meadow:wooden_bucket", "meadow:wooden_buffalo_milk_bucket", null)),
                java.util.Set.copyOf(config.milkFor("meadow:water_buffalo").entries()));
        // The wooly cow is milked with the wooden bucket and pails, never the iron bucket. What it gives depends on its
        // variant (WoolyCowMilk); these rows are the fallback.
        assertEquals(java.util.List.of(new MilkEntry("meadow:wooden_bucket", "meadow:wooden_milk_bucket", null),
                        new MilkEntry("#barnyard_romance:pails", "minecraft:milk_bucket", null)),
                java.util.List.copyOf(config.milkFor("meadow:wooly_cow").entries()));
    }

    @Test
    void autumnityAndEnvironmentalPresets() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertTrue(config.speciesEnabled("autumnity:turkey"));
        assertTrue(config.eggsFor("autumnity:turkey").enabled());
        assertEquals("autumnity:turkey_egg", config.eggsFor("autumnity:turkey").plainEgg());
        assertTrue(config.speciesEnabled("environmental:duck"));
        assertTrue(config.eggsFor("environmental:duck").enabled());
        assertEquals("environmental:duck_egg", config.eggsFor("environmental:duck").plainEgg());
        assertTrue(config.speciesEnabled("environmental:yak"));
        assertEquals(new Range(60_000, 72_000), config.pregnancyRange("environmental:yak"));
        assertEquals(config.litterRange("minecraft:cow"), config.litterRange("environmental:yak"));
        assertEquals(java.util.List.of(new MilkEntry("minecraft:bucket", "minecraft:milk_bucket", null)),
                config.milkFor("environmental:yak").entries());
        for (String id : List.of("autumnity:turkey", "environmental:duck", "environmental:yak")) {
            assertTrue(config.fightsFor(id), id);
        }
        for (String id : List.of("environmental:deer", "environmental:reindeer", "environmental:zebra", "environmental:slabfish")) {
            assertFalse(config.speciesEnabled(id), id);
        }
    }

    @Test
    void naturalistLivestockIsTracked() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        for (String id : List.of("boar", "duck", "turkey", "ostrich")) {
            assertTrue(config.speciesEnabled("naturalist:" + id), id);
        }
    }

    @Test
    void otherNaturalistCreaturesAreIgnored() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        for (String id : List.of("firefly", "whale", "capybara", "zebra", "some_future_creature")) {
            assertFalse(config.speciesEnabled("naturalist:" + id), id);
        }
    }

    @Test
    void otherModsAreNotTrackedUnlessEnabled() {
        assertFalse(BarnyardConfig.parse("{}").speciesEnabled("somemod:firefly"));
    }

    @Test
    void explicitEntryTurnsANaturalistCreatureOn() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "species": { "naturalist:capybara": { "enabled": true } } }
                """);

        assertTrue(config.speciesEnabled("naturalist:capybara"));
    }

    @Test
    void packCanExcludeNaturalistLivestock() {
        BarnyardConfig config = BarnyardConfig.parse("""
                { "exclude": ["naturalist:duck"] }
                """);

        assertFalse(config.speciesEnabled("naturalist:duck"));
        assertFalse(config.eggsFor("naturalist:duck").enabled());
    }

    @Test
    void deerAndBoarHavePregnancyPresets() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        assertEquals(Range.of(36_000L, 48_000L), config.pregnancyRange("naturalist:deer"));
        assertEquals(Range.of(1L, 2L), config.litterRange("naturalist:deer"));
        assertEquals(Range.of(30_000L, 36_000L), config.pregnancyRange("naturalist:boar"));
        assertEquals(Range.of(2L, 4L), config.litterRange("naturalist:boar"));
    }

    @Test
    void ducksAndTurkeysLayLikeChickens() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        EggSettings duck = config.eggsFor("naturalist:duck");
        assertTrue(duck.enabled());
        assertEquals("naturalist:duck_egg", duck.plainEgg());
        assertEquals(EggSettings.CHICKEN.hatchTicks(), duck.hatchTicks());
        EggSettings turkey = config.eggsFor("naturalist:turkey");
        assertTrue(turkey.enabled());
        assertNull(turkey.plainEgg());
    }

    @Test
    void deerBoarAndOstrichDoNotLay() {
        BarnyardConfig config = BarnyardConfig.parse("{}");

        for (String id : List.of("deer", "boar", "ostrich")) {
            assertFalse(config.eggsFor("naturalist:" + id).enabled(), id);
        }
    }
}
