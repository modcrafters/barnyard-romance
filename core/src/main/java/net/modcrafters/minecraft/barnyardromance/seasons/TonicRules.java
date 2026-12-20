package net.modcrafters.minecraft.barnyardromance.seasons;

import net.modcrafters.minecraft.barnyardromance.core.config.SeasonSettings;
import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.Optional;

// The Warming Tonic's rules: one dose a day for a Chilled animal, and enough days of it (tonicDoses) cure the chill.
public final class TonicRules {
    public static final Text NOT_CHILLED = Text.of("message.barnyard_romance.tonic.not_chilled");
    public static final Text TOMORROW = Text.of("message.barnyard_romance.tonic.tomorrow");

    private TonicRules() {
    }

    // Why the animal won't drink a tonic on this day (a GameDay), or empty when it will.
    public static Optional<Text> refusal(SeasonState state, long today) {
        if (!state.chilled()) {
            return Optional.of(NOT_CHILLED);
        }
        return state.chill().lastDoseDay() == today ? Optional.of(TOMORROW) : Optional.empty();
    }

    // The animal after today's dose: cured once it has had them all.
    public static SeasonState dosed(SeasonState state, long today, SeasonSettings c) {
        SeasonState.Chill dosed = state.chill().withDose(today);
        return state.withChill(dosed.doses() >= c.tonicDoses() ? SeasonState.Chill.NONE : dosed);
    }
}
