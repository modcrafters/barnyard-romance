package net.modcrafters.minecraft.barnyardromance.milk;

import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkStatus;

import java.util.Locale;
import java.util.Optional;

public final class MilkRules {
    public static final Text MALE_TEXT = Text.of("message.barnyard_romance.milk.male");
    public static final Text NO_MILK_TEXT = Text.of("message.barnyard_romance.milk.none");
    public static final Text ENOUGH_TEXT = Text.of("message.barnyard_romance.milk.enough");
    public static final Text DISABLED_TEXT = Text.of("message.barnyard_romance.milk.disabled");
    public static final Text HUNGRY_TEXT = Text.of("message.barnyard_romance.milk.hungry");
    public static final Text START_MALE_TEXT = Text.of("message.barnyard_romance.dairy_mash.male");
    public static final Text START_BABY_TEXT = Text.of("message.barnyard_romance.dairy_mash.baby");
    public static final Text START_NO_MILK_SPECIES_TEXT = Text.of("message.barnyard_romance.dairy_mash.no_milk_species");
    public static final Text START_ALREADY_TEXT = Text.of("message.barnyard_romance.dairy_mash.already");
    public static final Text START_NOT_FAMILIAR_TEXT = Text.of("message.barnyard_romance.not_familiar");
    public static final Text REFUSED_TEXT = Text.of("message.barnyard_romance.refused.milk");
    public static final Text REFUSED_TODAY_TEXT = Text.of("message.barnyard_romance.refused.today");

    public enum Check {
        OK,
        MALE,
        DISABLED,
        NO_MILK,
        HUNGRY,
        ENOUGH_TODAY
    }

    // Whether Dairy Mash can start a female's milk.
    public enum Start {
        OK,
        MALE,
        BABY,
        NO_MILK_SPECIES,
        ALREADY,
        NOT_FAMILIAR
    }

    private MilkRules() {
    }

    public static Start start(Sex sex, boolean baby, boolean givesMilk, boolean hasMilk, boolean familiar) {
        if (!givesMilk) {
            return Start.NO_MILK_SPECIES;
        }
        if (sex == Sex.MALE) {
            return Start.MALE;
        }
        if (baby) {
            return Start.BABY;
        }
        if (!familiar) {
            return Start.NOT_FAMILIAR;
        }
        return hasMilk ? Start.ALREADY : Start.OK;
    }

    public static Text text(Start start) {
        switch (start) {
            case MALE:
                return START_MALE_TEXT;
            case BABY:
                return START_BABY_TEXT;
            case NO_MILK_SPECIES:
                return START_NO_MILK_SPECIES_TEXT;
            case ALREADY:
                return START_ALREADY_TEXT;
            case NOT_FAMILIAR:
                return START_NOT_FAMILIAR_TEXT;
            case OK:
                return Text.EMPTY;
            default:
                throw new IllegalStateException("Unexpected value: " + start);
        }
    }

    // now is game time, for how long milk flows; clock is the overworld clock, for the daily count.
    public static Check check(Sex sex, SizeClass size, Lactation lactation, long now, long clock, Tuning tuning) {
        return check(sex, size, lactation, now, clock, tuning, false);
    }

    // A female that went hungry yesterday has no milk today (see Hunger).
    public static Check check(Sex sex, SizeClass size, Lactation lactation, long now, long clock, Tuning tuning, boolean hungryYesterday) {
        int perDay = perDay(size, tuning);
        return check(sex, lactation, now, clock, tuning, hungryYesterday, perDay, perDay);
    }

    // The same with her milkings a day already worked out: basePerDay by her size alone, which says whether milking is on
    // at all, and perDay as the season scales it (see perDay), which a winter day may bring down to none.
    public static Check check(Sex sex, Lactation lactation, long now, long clock, Tuning tuning, boolean hungryYesterday, int basePerDay, int perDay) {
        if (sex == Sex.MALE) {
            return Check.MALE;
        }
        if (basePerDay <= 0) {
            return Check.DISABLED;
        }
        if (!lactation.hasMilk(now, tuning.milkKeepsFlowingTicks())) {
            return Check.NO_MILK;
        }
        if (hungryYesterday) {
            return Check.HUNGRY;
        }
        if (lactation.milkingsLeft(clock, perDay) <= 0) {
            return Check.ENOUGH_TODAY;
        }
        return Check.OK;
    }

    public static int perDay(SizeClass size, Tuning tuning) {
        return size == SizeClass.L || size == SizeClass.XL ? tuning.milkingsPerDayLarge() : tuning.milkingsPerDaySmall();
    }

    // Scaled by the season's factor, the fraction left over a chance of one more milking; roll is the same all day.
    public static int perDay(SizeClass size, Tuning tuning, double factor, double roll) {
        int base = perDay(size, tuning);
        if (factor == 1.0) {
            return base;
        }
        double amount = base * factor;
        int whole = (int) Math.floor(amount + 1.0e-9);
        return roll < amount - whole - 1.0e-9 ? whole + 1 : whole;
    }

    // What the herd book and the cards show of a female's milk: nothing once she's dry; while she has milk, whether
    // she's nursing, the ticks until she dries up, and her milkings left today, none after a hungry yesterday.
    public static Optional<MilkStatus> status(Lactation lactation, long now, long clock, Tuning tuning, boolean hungryYesterday, int perDay) {
        if (!lactation.hasMilk(now, tuning.milkKeepsFlowingTicks())) {
            return Optional.empty();
        }
        return Optional.of(new MilkStatus(
                lactation.nursing(now),
                lactation.endsAt(tuning.milkKeepsFlowingTicks()) - now,
                hungryYesterday ? 0 : lactation.milkingsLeft(clock, perDay),
                perDay
        ));
    }

    // An animal's first join since Stage 5. Babies and males are only marked. An adult female from before Stage 5,
    // or a wild one, gets one milk window so dairy farms keep working; a mother with a recorded birth instead gets
    // the milk that birth would have started, with her young growing at the wild rate.
    public static Lactation firstJoin(Sex sex, boolean baby, long lastBirthTick, Lactation lactation, long now, Tuning tuning) {
        if (lactation.graceGiven()) {
            return lactation;
        }
        if (sex != Sex.FEMALE || baby) {
            return lactation.withGraceGiven();
        }
        if (lastBirthTick >= 0L) {
            return lactation.afterBirth(lastBirthTick, lastBirthTick + tuning.growthWildTicks(), tuning.lactationTicks());
        }
        return lactation.grace(now, tuning.milkKeepsFlowingTicks());
    }

    public static Text text(Check check) {
        switch (check) {
            case MALE:
                return MALE_TEXT;
            case DISABLED:
                return DISABLED_TEXT;
            case NO_MILK:
                return NO_MILK_TEXT;
            case HUNGRY:
                return HUNGRY_TEXT;
            case ENOUGH_TODAY:
                return ENOUGH_TEXT;
            case OK:
                return Text.EMPTY;
            default:
                throw new IllegalStateException("Unexpected value: " + check);
        }
    }

    // What Dairy Mash says it does: how many days its milk lasts, whole or to one decimal place.
    public static Text dairyMashEffect(long ticks) {
        double days = ticks / 24_000.0;
        if (days == 1.0) {
            return Text.of("item.barnyard_romance.dairy_mash.effect_one");
        }
        String shown = days == Math.rint(days) ? Long.toString((long) days) : String.format(Locale.ROOT, "%.1f", days);
        return Text.of("item.barnyard_romance.dairy_mash.effect", shown);
    }
}
