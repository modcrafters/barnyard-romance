package net.modcrafters.minecraft.barnyardromance.core.config;

import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Optional;

// What another mod's species gets without a config entry, handed in by that mod's compat provider through
// FeatureRegistrar.species. Vanilla's species keep theirs in SpeciesPresets; a user's species entry beats both.
// Start from of(id), which gives nothing special, and add only what the species has.
public record SpeciesDefaults(
        String speciesId,
        @Nullable Birth birth,
        EggSettings eggs,
        boolean fights,
        boolean tames,
        Optional<String> tamingFoodTag,
        Optional<String> shearsInto,
        List<MilkEntry> milk,
        boolean stew,
        Optional<String> ladder,
        Optional<SittingShape> sitting
) {
    // A live birth: how long the pregnancy lasts and how many young it brings, both in ticks and heads.
    public record Birth(Range pregnancyTicks, Range litter) {
        public static final Birth CATTLE = of(60_000, 72_000, 1, 1);
        public static final Birth EQUINE = of(72_000, 96_000, 1, 1);
        public static final Birth SMALL_HERD = of(36_000, 48_000, 1, 2);
        public static final Birth HOG = of(30_000, 36_000, 2, 4);
        public static final Birth PREDATOR = of(24_000, 30_000, 1, 3);
        public static final Birth BEAR = of(48_000, 60_000, 1, 2);

        public static Birth of(long pregnancyMin, long pregnancyMax, long litterMin, long litterMax) {
            return new Birth(new Range(pregnancyMin, pregnancyMax), new Range(litterMin, litterMax));
        }
    }

    // A bird drawn taller than her hitbox, sitting in a nesting box: her drawn height and how much of it is legs, in
    // blocks at full size.
    public record SittingShape(double tall, double legs) {
    }

    public static SpeciesDefaults of(String speciesId) {
        return new SpeciesDefaults(speciesId, null, EggSettings.NONE, false, false, Optional.empty(), Optional.empty(),
                List.of(), false, Optional.empty(), Optional.empty());
    }

    public SpeciesDefaults born(Birth value) {
        return new SpeciesDefaults(speciesId, value, eggs, fights, tames, tamingFoodTag, shearsInto, milk, stew, ladder, sitting);
    }

    public SpeciesDefaults lays(EggSettings value) {
        return new SpeciesDefaults(speciesId, birth, value, fights, tames, tamingFoodTag, shearsInto, milk, stew, ladder, sitting);
    }

    // Its males fight rivals over a female in love.
    public SpeciesDefaults fighter() {
        return new SpeciesDefaults(speciesId, birth, eggs, true, tames, tamingFoodTag, shearsInto, milk, stew, ladder, sitting);
    }

    // It stays wild under its own mod's feeding, so familiarity tames it.
    public SpeciesDefaults tamed() {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, true, tamingFoodTag, shearsInto, milk, stew, ladder, sitting);
    }

    // The item tag of food its own mod tames it with, which is turned down while familiarity tames it.
    public SpeciesDefaults tamingFood(String tag) {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, Optional.of(tag), shearsInto, milk, stew, ladder, sitting);
    }

    // Shearing turns it into this species for good.
    public SpeciesDefaults shearedInto(String species) {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, tamingFoodTag, Optional.of(species), milk, stew, ladder, sitting);
    }

    public SpeciesDefaults milked(MilkEntry... entries) {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, tamingFoodTag, shearsInto, List.of(entries), stew, ladder, sitting);
    }

    // A bowl gives the stew its own mod has it give, under the barnyard's rules.
    public SpeciesDefaults givesStew() {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, tamingFoodTag, shearsInto, milk, true, ladder, sitting);
    }

    // The breeding ladder its births count towards (see Ladders).
    public SpeciesDefaults onLadder(String name) {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, tamingFoodTag, shearsInto, milk, stew, Optional.of(name), sitting);
    }

    public SpeciesDefaults sitsAs(double tall, double legs) {
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, tamingFoodTag, shearsInto, milk, stew, ladder,
                Optional.of(new SittingShape(tall, legs)));
    }
}
