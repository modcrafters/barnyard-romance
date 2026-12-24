package net.modcrafters.minecraft.barnyardromance.seasons;

import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.text.Text;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

// What a season leaves on an animal through its life: birth, shearing, the tonic, growing up and its stat lines.
class SeasonLifeTest {
    private static final SeasonSettings C = SeasonSettings.DEFAULTS;
    private static final SeasonState BIRTH_CHILL = SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, 5L, 0, -1L));

    @Test
    void aWinterBabyInTheColdIsChilled() {
        SeasonState state = SeasonRules.born(SeasonState.NONE, SubSeason.MID_WINTER, true, () -> false, 5L, C);
        assertEquals(BIRTH_CHILL.withBornIn(Optional.of(SubSeason.MID_WINTER)), state);
    }

    @Test
    void warmthAndOtherSeasonsLeaveABabyUnchilled() {
        assertEquals(SeasonState.NONE.withBornIn(Optional.of(SubSeason.MID_WINTER)),
                SeasonRules.born(SeasonState.NONE, SubSeason.MID_WINTER, true, () -> true, 5L, C));
        assertEquals(SeasonState.NONE.withBornIn(Optional.of(SubSeason.LATE_AUTUMN)),
                SeasonRules.born(SeasonState.NONE, SubSeason.LATE_AUTUMN, true, () -> false, 5L, C));
    }

    // Its growing up is behind it, so a birth chill would never end by itself.
    @Test
    void aChickHatchedGrownIsNotChilled() {
        assertEquals(SeasonState.NONE.withBornIn(Optional.of(SubSeason.MID_WINTER)),
                SeasonRules.born(SeasonState.NONE, SubSeason.MID_WINTER, false, () -> false, 5L, C));
    }

    @Test
    void shearingInTheColdChillsOnce() {
        SeasonState shorn = SeasonRules.sheared(SeasonState.NONE, SubSeason.EARLY_WINTER, () -> false, 9L, C);
        assertEquals(new SeasonState.Chill(SeasonState.Cause.SHEARING, 9L, 0, -1L), shorn.chill());
        assertSame(BIRTH_CHILL, SeasonRules.sheared(BIRTH_CHILL, SubSeason.EARLY_WINTER, () -> false, 9L, C));
        assertSame(SeasonState.NONE, SeasonRules.sheared(SeasonState.NONE, SubSeason.EARLY_WINTER, () -> true, 9L, C));
        assertSame(SeasonState.NONE, SeasonRules.sheared(SeasonState.NONE, SubSeason.MID_SPRING, () -> false, 9L, C));
    }

    @Test
    void aSpringShearingIsRememberedUntilSpringIsOver() {
        SeasonState first = SeasonRules.woolTaken(SeasonState.NONE, Optional.of(SubSeason.EARLY_SPRING), 7L);
        assertEquals(7L, first.springShearTick());
        assertEquals(7L, SeasonRules.woolTaken(first, Optional.of(SubSeason.MID_SPRING), 90L).springShearTick());
        assertEquals(-1L, SeasonRules.woolTaken(first, Optional.of(SubSeason.MID_SUMMER), 90L).springShearTick());
        assertSame(first, SeasonRules.springOver(first, Optional.of(SubSeason.LATE_SPRING)));
        assertSame(first, SeasonRules.springOver(first, Optional.empty()));
        assertEquals(-1L, SeasonRules.springOver(first, Optional.of(SubSeason.EARLY_SUMMER)).springShearTick());
    }

    @Test
    void growingUpMarksForLife() {
        SeasonState frail = SeasonRules.grownUp(BIRTH_CHILL, true, C);
        assertEquals(SeasonState.NONE.withMark(SeasonState.Mark.FRAIL), frail);
        assertEquals(0.8, SeasonRules.constitution(frail.mark(), C));
        SeasonState summer = SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER));
        SeasonState hardy = SeasonRules.grownUp(summer, true, C);
        assertEquals(SeasonState.Mark.HARDY, hardy.mark());
        assertEquals(1.15, SeasonRules.constitution(hardy.mark(), C));
        assertSame(hardy, SeasonRules.grownUp(hardy, true, C));
        assertEquals(1.0, SeasonRules.constitution(SeasonState.Mark.NONE, C));
    }

    // Without seasons a birth chill still ends with growing up, and leaves no mark; a shearing chill is for its wool to end.
    @Test
    void growingUpWithoutSeasonsOnlyEndsABirthChill() {
        assertEquals(SeasonState.NONE, SeasonRules.grownUp(BIRTH_CHILL, false, C));
        SeasonState summer = SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER));
        assertSame(summer, SeasonRules.grownUp(summer, false, C));
        SeasonState shorn = SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.SHEARING, 5L, 0, -1L));
        assertSame(shorn, SeasonRules.grownUp(shorn, false, C));
    }

    @Test
    void theTonicIsOnceADayAndCures() {
        assertEquals(Optional.of(TonicRules.NOT_CHILLED), TonicRules.refusal(SeasonState.NONE, 3L));
        assertEquals(Optional.empty(), TonicRules.refusal(BIRTH_CHILL, 3L));
        SeasonState first = TonicRules.dosed(BIRTH_CHILL, 3L, C);
        assertEquals(1, first.chill().doses());
        assertEquals(Optional.of(TonicRules.TOMORROW), TonicRules.refusal(first, 3L));
        assertEquals(Optional.empty(), TonicRules.refusal(first, 4L));
        assertEquals(SeasonState.NONE, TonicRules.dosed(TonicRules.dosed(first, 4L, C), 6L, C));
    }

    @Test
    void notesNameBirthChillAndMark() {
        assertEquals(List.of(), SeasonRules.notes(SeasonState.NONE.withBornIn(Optional.of(SubSeason.MID_AUTUMN)), true, C));
        assertEquals(List.of(Text.of("gui.barnyard_romance.season.born_winter"), Text.of("gui.barnyard_romance.season.chilled", 0, 3)),
                SeasonRules.notes(BIRTH_CHILL.withBornIn(Optional.of(SubSeason.LATE_WINTER)), true, C));
        assertEquals(List.of(Text.of("gui.barnyard_romance.season.born_early_summer"), Text.of("gui.barnyard_romance.season.hardy")),
                SeasonRules.notes(SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER)).withMark(SeasonState.Mark.HARDY), true, C));
        assertEquals(List.of(Text.of("gui.barnyard_romance.season.frail")), SeasonRules.notes(SeasonState.NONE.withMark(SeasonState.Mark.FRAIL), true, C));
    }

    // A chill does nothing while its rule or seasons are off, so the stat sheet doesn't mention it; a mark is for life.
    @Test
    void aChillWithItsRuleOffIsNotNoted() {
        SeasonState chilledAndFrail = BIRTH_CHILL.withMark(SeasonState.Mark.FRAIL);
        List<Text> frailOnly = List.of(Text.of("gui.barnyard_romance.season.frail"));
        assertEquals(frailOnly, SeasonRules.notes(chilledAndFrail, true, BarnyardConfig.parse("{\"seasons\": {\"chill\": false}}").seasons()));
        assertEquals(frailOnly, SeasonRules.notes(chilledAndFrail, false, C));
    }
}
