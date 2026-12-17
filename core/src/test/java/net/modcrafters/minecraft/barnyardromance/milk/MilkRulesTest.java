package net.modcrafters.minecraft.barnyardromance.milk;

import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.milk.api.MilkStatus;
import net.modcrafters.minecraft.barnyardromance.core.text.English;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MilkRulesTest {
    private static final Tuning TUNING = Tuning.DEFAULTS;
    private static final Lactation MOTHER = Lactation.NONE.afterBirth(0L, 24_000L, 72_000L);

    @Test
    void milkingCanBeTurnedOff() {
        Tuning off = BarnyardConfig.parse("""
                { "tuning": { "milkingsPerDaySmall": 0, "milkingsPerDayLarge": 0 } }
                """).tuning();

        assertEquals(MilkRules.Check.DISABLED, MilkRules.check(Sex.FEMALE, SizeClass.XL, MOTHER, 100L, 100L, off));
        assertEquals("Milking is turned off.", English.of(MilkRules.text(MilkRules.Check.DISABLED)));
        assertEquals("She gives milk for 3 days", English.of(MilkRules.dairyMashEffect(72_000L)));
        assertEquals("She gives milk for 1 day", English.of(MilkRules.dairyMashEffect(24_000L)));
        assertEquals("She gives milk for 1.5 days", English.of(MilkRules.dairyMashEffect(36_000L)));
        assertEquals("Only mothers give milk.", English.of(MilkRules.text(MilkRules.Check.MALE)));
        assertEquals("She has no milk.", English.of(MilkRules.text(MilkRules.Check.NO_MILK)));
        assertEquals("Milked enough for today.", English.of(MilkRules.text(MilkRules.Check.ENOUGH_TODAY)));
        assertTrue(MilkRules.text(MilkRules.Check.OK).isEmpty());
    }

    @Test
    void malesNeverMilk() {
        assertEquals(MilkRules.Check.MALE, MilkRules.check(Sex.MALE, SizeClass.XL, MOTHER, 100L, 100L, TUNING));
    }

    @Test
    void smallAndMediumMilkOnce() {
        Lactation milked = MOTHER.milked(100L, 100L, 72_000L);

        assertEquals(1, MilkRules.perDay(SizeClass.S, TUNING));
        assertEquals(1, MilkRules.perDay(SizeClass.M, TUNING));
        assertEquals(MilkRules.Check.OK, MilkRules.check(Sex.FEMALE, SizeClass.M, MOTHER, 100L, 100L, TUNING));
        assertEquals(MilkRules.Check.ENOUGH_TODAY, MilkRules.check(Sex.FEMALE, SizeClass.M, milked, 200L, 200L, TUNING));
    }

    @Test
    void largeAndExtraLargeMilkTwice() {
        Lactation milked = MOTHER.milked(100L, 100L, 72_000L);

        assertEquals(2, MilkRules.perDay(SizeClass.L, TUNING));
        assertEquals(2, MilkRules.perDay(SizeClass.XL, TUNING));
        assertEquals(MilkRules.Check.OK, MilkRules.check(Sex.FEMALE, SizeClass.L, milked, 200L, 200L, TUNING));
        assertEquals(MilkRules.Check.ENOUGH_TODAY, MilkRules.check(Sex.FEMALE, SizeClass.L, milked.milked(200L, 200L, 72_000L), 300L, 300L, TUNING));
    }

    @Test
    void dryFemaleHasNoMilk() {
        assertEquals(MilkRules.Check.NO_MILK, MilkRules.check(Sex.FEMALE, SizeClass.XL, Lactation.NONE, 100L, 100L, TUNING));
    }

    // A baby is marked at its first join, so it never gets the window when it grows up.
    @Test
    void bornAnimalsGetNoGrace() {
        Lactation baby = MilkRules.firstJoin(Sex.FEMALE, true, -1L, Lactation.NONE, 1_000L, TUNING);

        assertTrue(baby.graceGiven());
        assertFalse(baby.hasMilk(1_000L, TUNING.milkKeepsFlowingTicks()));
        assertEquals(baby, MilkRules.firstJoin(Sex.FEMALE, false, -1L, baby, 50_000L, TUNING));
    }

    // Wild adults, and adults bred before Stage 5 that never calved, get one window.
    @Test
    void wildAdultFemalesGetGrace() {
        Lactation wild = MilkRules.firstJoin(Sex.FEMALE, false, -1L, Lactation.NONE, 1_000L, TUNING);

        assertTrue(wild.graceGiven());
        assertTrue(wild.hasMilk(1_000L + 72_000L - 1L, TUNING.milkKeepsFlowingTicks()));
        assertFalse(wild.hasMilk(1_000L + 72_000L, TUNING.milkKeepsFlowingTicks()));
    }

    @Test
    void malesGetNoGrace() {
        Lactation male = MilkRules.firstJoin(Sex.MALE, false, -1L, Lactation.NONE, 1_000L, TUNING);

        assertTrue(male.graceGiven());
        assertFalse(male.hasMilk(1_000L, TUNING.milkKeepsFlowingTicks()));
    }

    // A mother from before Stage 5 has her milk worked out from her recorded birth.
    @Test
    void oldMothersMilkFromTheirLastBirth() {
        Lactation recent = MilkRules.firstJoin(Sex.FEMALE, false, 90_000L, Lactation.NONE, 100_000L, TUNING);
        Lactation longAgo = MilkRules.firstJoin(Sex.FEMALE, false, 1_000L, Lactation.NONE, 500_000L, TUNING);

        assertTrue(recent.nursing(100_000L));
        assertTrue(recent.hasMilk(100_000L, TUNING.milkKeepsFlowingTicks()));
        assertTrue(longAgo.graceGiven());
        assertFalse(longAgo.hasMilk(500_000L, TUNING.milkKeepsFlowingTicks()));
    }

    @Test
    void hungryYesterdayGivesNoMilk() {
        assertEquals(MilkRules.Check.HUNGRY, MilkRules.check(Sex.FEMALE, SizeClass.XL, MOTHER, 100L, 100L, TUNING, true));
        assertEquals(MilkRules.Check.OK, MilkRules.check(Sex.FEMALE, SizeClass.XL, MOTHER, 100L, 100L, TUNING, false));
        assertEquals("She went hungry yesterday, so she has no milk today.", English.of(MilkRules.text(MilkRules.Check.HUNGRY)));
    }

    @Test
    void maleStaysMaleWhenHungry() {
        assertEquals(MilkRules.Check.MALE, MilkRules.check(Sex.MALE, SizeClass.XL, MOTHER, 100L, 100L, TUNING, true));
        assertEquals(MilkRules.Check.NO_MILK, MilkRules.check(Sex.FEMALE, SizeClass.XL, Lactation.NONE, 100L, 100L, TUNING, true));
    }

    @Test
    void dairyMashStartsMilkOnlyForADryFamiliarFemale() {
        assertEquals(MilkRules.Start.OK, MilkRules.start(Sex.FEMALE, false, true, false, true));
        assertEquals(MilkRules.Start.MALE, MilkRules.start(Sex.MALE, false, true, false, true));
        assertEquals(MilkRules.Start.BABY, MilkRules.start(Sex.FEMALE, true, true, false, true));
        assertEquals(MilkRules.Start.NO_MILK_SPECIES, MilkRules.start(Sex.FEMALE, false, false, false, true));
        assertEquals(MilkRules.Start.ALREADY, MilkRules.start(Sex.FEMALE, false, true, true, true));
        assertEquals(MilkRules.Start.NOT_FAMILIAR, MilkRules.start(Sex.FEMALE, false, true, false, false));
        assertEquals("Only females give milk.", English.of(MilkRules.text(MilkRules.Start.MALE)));
        assertEquals("She's too young to give milk.", English.of(MilkRules.text(MilkRules.Start.BABY)));
        assertEquals("This animal doesn't give milk.", English.of(MilkRules.text(MilkRules.Start.NO_MILK_SPECIES)));
        assertEquals("She already has milk.", English.of(MilkRules.text(MilkRules.Start.ALREADY)));
    }

    @Test
    void perDay_seasonalFactor() {
        assertEquals(2, MilkRules.perDay(SizeClass.S, TUNING, 1.15, 0.1));
        assertEquals(1, MilkRules.perDay(SizeClass.S, TUNING, 1.15, 0.5));
        assertEquals(1, MilkRules.perDay(SizeClass.L, TUNING, 0.75, 0.9));
        assertEquals(2, MilkRules.perDay(SizeClass.L, TUNING, 1.0, 0.0));
    }

    // A winter day can scale a small cow's one milking down to none: that's enough for today, not milking turned off.
    @Test
    void aSeasonDayWithNoMilkingsIsEnoughNotDisabled() {
        assertEquals(MilkRules.Check.ENOUGH_TODAY, MilkRules.check(Sex.FEMALE, MOTHER, 100L, 100L, TUNING, false, 1, 0));
        assertEquals(MilkRules.Check.DISABLED, MilkRules.check(Sex.FEMALE, MOTHER, 100L, 100L, TUNING, false, 0, 0));
    }

    @Test
    void statusShowsMilkLeftTodayUntilShesDry() {
        long keep = TUNING.milkKeepsFlowingTicks();
        Lactation lactation = Lactation.NONE.started(0L, keep).milked(100L, 100L, keep);

        MilkStatus status = MilkRules.status(lactation, 200L, 200L, TUNING, false, 2).orElseThrow();
        assertEquals(1, status.left());
        assertEquals(2, status.perDay());
        assertFalse(status.nursing());
        assertEquals(lactation.endsAt(keep) - 200L, status.ticksLeft());
        assertEquals(0, MilkRules.status(lactation, 200L, 200L, TUNING, true, 2).orElseThrow().left());
        assertTrue(MilkRules.status(lactation, lactation.endsAt(keep), 0L, TUNING, false, 2).isEmpty());
    }
}
