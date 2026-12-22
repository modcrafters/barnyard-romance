package net.modcrafters.minecraft.barnyardromance.seasons;

import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.hearthlib.season.Season;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.UUID;
import java.util.function.BooleanSupplier;

// The season rules as plain numbers, with no world: what a part of the year does to an amount, a time or a chance.
// No season (no seasons mod, a tropical biome) always gives the plain amount.
public final class SeasonRules {
    private SeasonRules() {
    }

    public enum Heart {
        NONE,
        FROZEN,
        GOLDEN
    }

    // The heart over an animal: frozen while Chilled, golden over a Summer-born baby; none while seasons don't apply to it
    // (no seasons mod, the feature or its species switched off) or the rule behind the heart is off.
    public static Heart heart(SeasonState state, boolean baby, boolean applies, SeasonSettings c) {
        if (!applies) {
            return Heart.NONE;
        }
        if (state.chilled() && c.chill()) {
            return Heart.FROZEN;
        }
        return baby && c.summerBorn() && state.bornIn().map(SeasonRules::earlySummer).orElse(false) ? Heart.GOLDEN : Heart.NONE;
    }

    public static boolean winter(SubSeason season) {
        return season.season() == Season.WINTER;
    }

    public static boolean earlySummer(SubSeason season) {
        return season == SubSeason.EARLY_SUMMER;
    }

    // Spring grass: more milk in spring and early summer, less in winter; a Chilled animal gives less still.
    public static double milkFactor(Optional<SubSeason> season, boolean chilled, SeasonSettings c) {
        double factor = 1.0;
        if (c.milk() && season.isPresent()) {
            SubSeason s = season.get();
            if (s.season() == Season.SPRING || earlySummer(s)) {
                factor = c.springMilkFactor();
            } else if (winter(s)) {
                factor = c.winterMilkFactor();
            }
        }
        return chilled && c.chill() ? factor * c.chilledYield() : factor;
    }

    // The winter coat: the first shearing of spring gives more, summer's less; a Chilled animal gives less still.
    public static double woolFactor(Optional<SubSeason> season, boolean shornThisSpring, boolean chilled, SeasonSettings c) {
        double factor = 1.0;
        if (c.wool() && season.isPresent()) {
            Season s = season.get().season();
            if (s == Season.SPRING && !shornThisSpring) {
                factor = c.springWoolFactor();
            } else if (s == Season.SUMMER) {
                factor = c.summerWoolFactor();
            }
        }
        return chilled && c.chill() ? factor * c.chilledYield() : factor;
    }

    // The autumn rut: males fight more often.
    public static double fightFactor(Optional<SubSeason> season, SeasonSettings c) {
        return c.rut() && is(season, Season.AUTUMN) ? c.rutFightFactor() : 1.0;
    }

    // The autumn rut: a mating costs a male less of his Vigour.
    public static double matingCostFactor(Optional<SubSeason> season, SeasonSettings c) {
        return c.rut() && is(season, Season.AUTUMN) ? c.rutMatingCost() : 1.0;
    }

    // Spring: a fertilized egg in a box hatches sooner (a share of its usual time).
    public static double hatchFactor(Optional<SubSeason> season, SeasonSettings c) {
        return c.hatching() && is(season, Season.SPRING) ? c.springHatchFactor() : 1.0;
    }

    // Spring: a thrown egg hatches more often (its chance times this, at most 1).
    public static double thrownHatchFactor(Optional<SubSeason> season, SeasonSettings c) {
        return c.hatching() && is(season, Season.SPRING) ? c.springThrownHatchFactor() : 1.0;
    }

    private static boolean is(Optional<SubSeason> season, Season which) {
        return season.isPresent() && season.get().season() == which;
    }

    // An animal born or hatched in this part of the year: it keeps its birth season, and a baby born in the cold in winter
    // is Chilled. One that hatched grown (its egg was due long before anyone came near) has no growing up left to turn a
    // chill into anything, so it gets none. warm is only asked when the answer matters.
    public static SeasonState born(SeasonState state, SubSeason season, boolean baby, BooleanSupplier warm, long now, SeasonSettings c) {
        SeasonState born = state.withBornIn(Optional.of(season));
        return baby && c.chill() && winter(season) && !warm.getAsBoolean()
                ? born.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, now, 0, -1L))
                : born;
    }

    // An animal shorn in the cold in winter is Chilled; one that's Chilled already keeps the chill it has.
    public static SeasonState sheared(SeasonState state, SubSeason season, BooleanSupplier warm, long now, SeasonSettings c) {
        return c.chill() && winter(season) && !state.chilled() && !warm.getAsBoolean()
                ? state.withChill(new SeasonState.Chill(SeasonState.Cause.SHEARING, now, 0, -1L))
                : state;
    }

    // What a shearing at now is remembered as: the first of a spring by its time, any in another season by nothing.
    public static SeasonState woolTaken(SeasonState state, Optional<SubSeason> season, long now) {
        if (!is(season, Season.SPRING)) {
            return state.withSpringShearTick(-1L);
        }
        return state.shornThisSpring() ? state : state.withSpringShearTick(now);
    }

    // Once an animal stands outside spring, last spring's shearing is forgotten, so next spring's first gets the bonus.
    public static SeasonState springOver(SeasonState state, Optional<SubSeason> season) {
        return state.shornThisSpring() && season.isPresent() && !is(season, Season.SPRING) ? state.withSpringShearTick(-1L) : state;
    }

    // Growing up marks an animal for life, once: a kid still Chilled from its birth is Frail, a Summer-born one Hardy.
    // It ends a birth chill either way; only while seasons and the rule apply to the animal does it leave a mark.
    public static SeasonState grownUp(SeasonState state, boolean applies, SeasonSettings c) {
        boolean birthChill = state.chill().cause() == SeasonState.Cause.BIRTH;
        if (!applies || birthChill && !c.chill()) {
            return birthChill ? state.withChill(SeasonState.Chill.NONE) : state;
        }
        if (state.mark() != SeasonState.Mark.NONE) {
            return state;
        }
        if (birthChill) {
            return state.withChill(SeasonState.Chill.NONE).withMark(SeasonState.Mark.FRAIL);
        }
        return c.summerBorn() && state.bornIn().map(SeasonRules::earlySummer).orElse(false) ? state.withMark(SeasonState.Mark.HARDY) : state;
    }

    // A mark's lifelong factor on maximum health, fertility recovery and Vigour.
    public static double constitution(SeasonState.Mark mark, SeasonSettings c) {
        switch (mark) {
            case FRAIL:
                return c.frailFactor();
            case HARDY:
                return c.hardyFactor();
            default:
                return 1.0;
        }
    }

    // What the seasons did to an animal, for its stat sheet: its birth season (early summer or winter only), its chill
    // with the tonic days given, and its lifelong mark. A chill does nothing while seasons don't apply to the animal or
    // the rule is off, so it isn't mentioned then.
    public static List<Text> notes(SeasonState state, boolean seasonsApply, SeasonSettings c) {
        List<Text> notes = new ArrayList<>();
        if (state.bornIn().map(SeasonRules::earlySummer).orElse(false)) {
            notes.add(Text.of("gui.barnyard_romance.season.born_early_summer"));
        } else if (state.bornIn().map(SeasonRules::winter).orElse(false)) {
            notes.add(Text.of("gui.barnyard_romance.season.born_winter"));
        }
        if (state.chilled() && seasonsApply && c.chill()) {
            notes.add(Text.of("gui.barnyard_romance.season.chilled", state.chill().doses(), c.tonicDoses()));
        }
        if (state.mark() == SeasonState.Mark.FRAIL) {
            notes.add(Text.of("gui.barnyard_romance.season.frail"));
        } else if (state.mark() == SeasonState.Mark.HARDY) {
            notes.add(Text.of("gui.barnyard_romance.season.hardy"));
        }
        return notes;
    }

    // How much longer (over 1) or shorter (under 1) a baby takes to grow up.
    public static double growthFactor(boolean chilled, boolean summerBorn, boolean baby, SeasonSettings c) {
        if (!baby) {
            return 1.0;
        }
        if (chilled && c.chill()) {
            return c.chilledGrowth();
        }
        return summerBorn && c.summerBorn() ? c.summerGrowth() : 1.0;
    }

    // One size class (a quarter of the range, see SizeClass) smaller, no smaller than the range's smallest.
    public static double frailScale(double scale, double base, double variation) {
        return Math.max(base - variation, scale - variation / 2.0);
    }

    // What to add to a baby's age this tick, on top of vanilla's one, so it takes factor times as long to grow up: 1.5
    // takes one tick back every third tick, 0.75 adds one every third. Spread by game time, so it needs no saved state.
    public static int ageStep(long gameTime, double factor) {
        double extra = 1.0 / factor - 1.0;
        return (int) (Math.floor((gameTime + 1) * extra) - Math.floor(gameTime * extra));
    }

    // The same roll all day for one animal, from its UUID and the day, so a count decided once a day stays decided.
    public static double dailyRoll(UUID animal, long day) {
        return new Random(animal.getMostSignificantBits() ^ animal.getLeastSignificantBits() * 31L ^ day * 0x9E3779B97F4A7C15L).nextDouble();
    }

    public static boolean rolls(double chance, double roll) {
        return roll < chance;
    }

    // A whole count scaled by a factor: the fraction left over is a chance of one more.
    public static int dailyCount(int base, double factor, double roll) {
        double amount = base * factor;
        int whole = (int) Math.floor(amount + 1.0e-9);
        return roll < amount - whole - 1.0e-9 ? whole + 1 : whole;
    }
}
