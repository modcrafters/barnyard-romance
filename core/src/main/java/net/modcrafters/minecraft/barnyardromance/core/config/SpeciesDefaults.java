package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.hearthlib.util.Jdk;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

// What another mod's species gets without a config entry, handed in by that mod's compat provider through
// FeatureRegistrar.species. Vanilla's species keep theirs in SpeciesPresets; a user's species entry beats both.
// Start from of(id), which gives nothing special, and add only what the species has.
public final class SpeciesDefaults {
    private final String speciesId;
    private final @Nullable Birth birth;
    private final EggSettings eggs;
    private final boolean fights;
    private final boolean tames;
    private final Optional<String> tamingFoodTag;
    private final Optional<String> shearsInto;
    private final List<MilkEntry> milk;
    private final boolean stew;
    private final Optional<String> ladder;
    private final Optional<SittingShape> sitting;

    public SpeciesDefaults(String speciesId, @Nullable Birth birth, EggSettings eggs, boolean fights, boolean tames,
            Optional<String> tamingFoodTag, Optional<String> shearsInto, List<MilkEntry> milk, boolean stew,
            Optional<String> ladder, Optional<SittingShape> sitting) {
        this.speciesId = speciesId;
        this.birth = birth;
        this.eggs = eggs;
        this.fights = fights;
        this.tames = tames;
        this.tamingFoodTag = tamingFoodTag;
        this.shearsInto = shearsInto;
        this.milk = milk;
        this.stew = stew;
        this.ladder = ladder;
        this.sitting = sitting;
    }

    // A live birth: how long the pregnancy lasts and how many young it brings, both in ticks and heads.
    public static final class Birth {
        public static final Birth CATTLE = of(60_000, 72_000, 1, 1);
        public static final Birth EQUINE = of(72_000, 96_000, 1, 1);
        public static final Birth SMALL_HERD = of(36_000, 48_000, 1, 2);
        public static final Birth HOG = of(30_000, 36_000, 2, 4);
        public static final Birth PREDATOR = of(24_000, 30_000, 1, 3);
        public static final Birth BEAR = of(48_000, 60_000, 1, 2);

        private final Range pregnancyTicks;
        private final Range litter;

        public Birth(Range pregnancyTicks, Range litter) {
            this.pregnancyTicks = pregnancyTicks;
            this.litter = litter;
        }

        public static Birth of(long pregnancyMin, long pregnancyMax, long litterMin, long litterMax) {
            return new Birth(new Range(pregnancyMin, pregnancyMax), new Range(litterMin, litterMax));
        }

        public Range pregnancyTicks() {
            return pregnancyTicks;
        }

        public Range litter() {
            return litter;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Birth)) {
                return false;
            }
            Birth other = (Birth) o;
            return Objects.equals(pregnancyTicks, other.pregnancyTicks) && Objects.equals(litter, other.litter);
        }

        @Override
        public int hashCode() {
            return Objects.hash(pregnancyTicks, litter);
        }

        @Override
        public String toString() {
            return "Birth[pregnancyTicks=" + pregnancyTicks + ", litter=" + litter + "]";
        }
    }

    // A bird drawn taller than her hitbox, sitting in a nesting box: her drawn height and how much of it is legs, in
    // blocks at full size.
    public static final class SittingShape {
        private final double tall;
        private final double legs;

        public SittingShape(double tall, double legs) {
            this.tall = tall;
            this.legs = legs;
        }

        public double tall() {
            return tall;
        }

        public double legs() {
            return legs;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof SittingShape)) {
                return false;
            }
            SittingShape other = (SittingShape) o;
            return Double.compare(tall, other.tall) == 0 && Double.compare(legs, other.legs) == 0;
        }

        @Override
        public int hashCode() {
            return Objects.hash(tall, legs);
        }

        @Override
        public String toString() {
            return "SittingShape[tall=" + tall + ", legs=" + legs + "]";
        }
    }

    public static SpeciesDefaults of(String speciesId) {
        return new SpeciesDefaults(speciesId, null, EggSettings.NONE, false, false, Optional.empty(), Optional.empty(),
                Collections.emptyList(), false, Optional.empty(), Optional.empty());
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
        return new SpeciesDefaults(speciesId, birth, eggs, fights, tames, tamingFoodTag, shearsInto, Jdk.listOf(entries), stew, ladder, sitting);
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

    public String speciesId() {
        return speciesId;
    }

    public @Nullable Birth birth() {
        return birth;
    }

    public EggSettings eggs() {
        return eggs;
    }

    public boolean fights() {
        return fights;
    }

    public boolean tames() {
        return tames;
    }

    public Optional<String> tamingFoodTag() {
        return tamingFoodTag;
    }

    public Optional<String> shearsInto() {
        return shearsInto;
    }

    public List<MilkEntry> milk() {
        return milk;
    }

    public boolean stew() {
        return stew;
    }

    public Optional<String> ladder() {
        return ladder;
    }

    public Optional<SittingShape> sitting() {
        return sitting;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SpeciesDefaults)) {
            return false;
        }
        SpeciesDefaults other = (SpeciesDefaults) o;
        return Objects.equals(speciesId, other.speciesId)
                && Objects.equals(birth, other.birth)
                && Objects.equals(eggs, other.eggs)
                && fights == other.fights
                && tames == other.tames
                && Objects.equals(tamingFoodTag, other.tamingFoodTag)
                && Objects.equals(shearsInto, other.shearsInto)
                && Objects.equals(milk, other.milk)
                && stew == other.stew
                && Objects.equals(ladder, other.ladder)
                && Objects.equals(sitting, other.sitting);
    }

    @Override
    public int hashCode() {
        return Objects.hash(speciesId, birth, eggs, fights, tames, tamingFoodTag, shearsInto, milk, stew, ladder, sitting);
    }

    @Override
    public String toString() {
        return "SpeciesDefaults[speciesId=" + speciesId + ", birth=" + birth + ", eggs=" + eggs + ", fights=" + fights + ", tames=" + tames + ", tamingFoodTag=" + tamingFoodTag + ", shearsInto=" + shearsInto + ", milk=" + milk + ", stew=" + stew + ", ladder=" + ladder + ", sitting=" + sitting + "]";
    }
}
