package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.barnyardromance.BarnyardFeatures;
import org.jspecify.annotations.Nullable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

// Every built-in answer SpeciesPresets gives, written out as literals. Moving a mod's rows out of the tables (into its
// compat provider) must leave every one of these as it is.
class SpeciesPresetsSnapshotTest {
    private record Expect(@Nullable Range pregnancy, @Nullable Range litter, Optional<String> shearsInto, EggSettings eggs,
                          boolean fights, boolean tames, Optional<String> tamingFoodTag, List<MilkEntry> milk, boolean stew) {
        Expect shearsInto(String into) {
            return new Expect(pregnancy, litter, Optional.of(into), eggs, fights, tames, tamingFoodTag, milk, stew);
        }

        Expect eggs(EggSettings settings) {
            return new Expect(pregnancy, litter, shearsInto, settings, fights, tames, tamingFoodTag, milk, stew);
        }

        Expect fighter() {
            return new Expect(pregnancy, litter, shearsInto, eggs, true, tames, tamingFoodTag, milk, stew);
        }

        Expect tamed() {
            return new Expect(pregnancy, litter, shearsInto, eggs, fights, true, tamingFoodTag, milk, stew);
        }

        Expect tamingFood(String tag) {
            return new Expect(pregnancy, litter, shearsInto, eggs, fights, tames, Optional.of(tag), milk, stew);
        }

        Expect milk(MilkEntry... entries) {
            return new Expect(pregnancy, litter, shearsInto, eggs, fights, tames, tamingFoodTag, List.of(entries), stew);
        }

        Expect givesStew() {
            return new Expect(pregnancy, litter, shearsInto, eggs, fights, tames, tamingFoodTag, milk, true);
        }
    }

    private static final Expect NOTHING = new Expect(null, null, Optional.empty(), EggSettings.NONE, false, false,
            Optional.empty(), List.of(), false);

    private static Expect born(long pregnancyMin, long pregnancyMax, long litterMin, long litterMax) {
        return new Expect(new Range(pregnancyMin, pregnancyMax), new Range(litterMin, litterMax), Optional.empty(),
                EggSettings.NONE, false, false, Optional.empty(), List.of(), false);
    }

    private static MilkEntry milk(String bucket, String result) {
        return new MilkEntry(bucket, result, null);
    }

    private static final MilkEntry IRON_COW = milk("minecraft:bucket", "minecraft:milk_bucket");
    private static final MilkEntry WOODEN_COW = milk("meadow:wooden_bucket", "meadow:wooden_milk_bucket");

    private static Map<String, Expect> expected() {
        Map<String, Expect> all = new LinkedHashMap<>();
        all.put("minecraft:cow", born(60_000, 72_000, 1, 1).fighter().milk(IRON_COW, WOODEN_COW));
        all.put("minecraft:mooshroom", born(60_000, 72_000, 1, 1).shearsInto("minecraft:cow").fighter()
                .milk(IRON_COW, WOODEN_COW).givesStew());
        all.put("minecraft:horse", born(72_000, 96_000, 1, 1));
        all.put("minecraft:donkey", born(72_000, 96_000, 1, 1));
        all.put("minecraft:llama", born(60_000, 72_000, 1, 1));
        all.put("minecraft:trader_llama", born(60_000, 72_000, 1, 1));
        all.put("minecraft:camel", born(72_000, 96_000, 1, 1));
        all.put("minecraft:sheep", born(36_000, 48_000, 1, 2).fighter().milk(
                milk("minecraft:bucket", "barnyard_romance:sheep_milk_bucket"),
                milk("meadow:wooden_bucket", "meadow:wooden_sheep_milk_bucket")));
        all.put("minecraft:goat", born(36_000, 48_000, 1, 2).fighter().milk(
                milk("minecraft:bucket", "barnyard_romance:goat_milk_bucket"),
                milk("meadow:wooden_bucket", "meadow:wooden_goat_milk_bucket")));
        all.put("minecraft:pig", born(30_000, 36_000, 2, 4).fighter());
        all.put("minecraft:rabbit", born(12_000, 18_000, 2, 5).fighter());
        all.put("minecraft:wolf", born(24_000, 30_000, 1, 3));
        all.put("minecraft:fox", born(24_000, 30_000, 1, 3));
        all.put("minecraft:cat", born(24_000, 30_000, 1, 3));
        all.put("minecraft:ocelot", born(24_000, 30_000, 1, 3));
        all.put("minecraft:panda", born(48_000, 60_000, 1, 2));
        all.put("minecraft:polar_bear", born(48_000, 60_000, 1, 2));
        all.put("minecraft:hoglin", born(30_000, 36_000, 2, 3));
        all.put("minecraft:chicken", NOTHING.eggs(EggSettings.CHICKEN).fighter());

        all.put("naturalist:deer", born(36_000, 48_000, 1, 2).fighter());
        all.put("naturalist:boar", born(30_000, 36_000, 2, 4).fighter());
        all.put("naturalist:duck", NOTHING.eggs(EggSettings.CHICKEN.withPlainEgg("naturalist:duck_egg")).fighter().tamed());
        all.put("naturalist:turkey", NOTHING.eggs(EggSettings.CHICKEN).fighter());
        all.put("naturalist:ostrich", NOTHING.fighter().tamed());
        all.put("untitledduckmod:duck", NOTHING.eggs(EggSettings.CHICKEN.withPlainEgg("untitledduckmod:duck_egg")).fighter()
                .tamed().tamingFood("untitledduckmod:duck_taming_food"));
        all.put("untitledduckmod:goose", NOTHING.eggs(EggSettings.CHICKEN.withPlainEgg("untitledduckmod:goose_egg")).fighter()
                .tamed().tamingFood("untitledduckmod:goose_taming_food"));
        all.put("friendsandfoes:moobloom", born(60_000, 72_000, 1, 1).shearsInto("minecraft:cow").fighter()
                .milk(IRON_COW, WOODEN_COW).givesStew());
        all.put("meadow:water_buffalo", born(60_000, 72_000, 1, 1).fighter().milk(IRON_COW,
                milk("meadow:wooden_bucket", "meadow:wooden_buffalo_milk_bucket")));
        all.put("meadow:wooly_cow", born(60_000, 72_000, 1, 1).fighter().milk(WOODEN_COW,
                milk("#barnyard_romance:pails", "minecraft:milk_bucket")));
        all.put("autumnity:turkey", NOTHING.eggs(EggSettings.CHICKEN.withPlainEgg("autumnity:turkey_egg")).fighter());
        all.put("environmental:duck", NOTHING.eggs(EggSettings.CHICKEN.withPlainEgg("environmental:duck_egg")).fighter());
        all.put("environmental:yak", born(60_000, 72_000, 1, 1).fighter().milk(IRON_COW));

        all.put("naturalist:bear", NOTHING);
        all.put("examplemod:thing", NOTHING);
        return all;
    }

    @BeforeAll
    static void installFeatures() {
        BarnyardFeatures.ensureInstalled();
    }

    @Test
    void everySpeciesGetsTheAnswersItGetsToday() {
        expected().forEach((id, expect) -> {
            SpeciesPresets.Preset preset = SpeciesPresets.get(id);
            if (expect.pregnancy() == null) {
                assertNull(preset, id);
            } else {
                assertEquals(expect.pregnancy(), preset.pregnancyTicks(), id);
                assertEquals(expect.litter(), preset.litter(), id);
            }
            assertEquals(expect.shearsInto(), SpeciesPresets.shearsInto(id), id);
            assertEquals(expect.eggs(), SpeciesPresets.eggs(id), id);
            assertEquals(expect.fights(), SpeciesPresets.fights(id), id);
            assertEquals(expect.tames(), SpeciesPresets.tames(id), id);
            assertEquals(expect.tamingFoodTag(), SpeciesPresets.tamingFoodTag(id), id);
            assertEquals(expect.milk(), SpeciesPresets.milk(id), id);
            assertEquals(expect.stew(), SpeciesPresets.stew(id), id);
        });
    }

    @Test
    void theBuiltInMilkingItemsAreTheBucketsThePailsAndMeadowsWoodenBucket() {
        assertEquals(Set.of("minecraft:bucket", "meadow:wooden_bucket", "#barnyard_romance:pails"),
                SpeciesPresets.milkingItems());
    }
}
