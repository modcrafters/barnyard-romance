package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.FamiliarityApi;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyApi;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;

import java.util.List;
import java.util.Optional;

// The one-line summary the info stick prints, from a loaded animal; the words are core's InfoLine, shared with 1.12.2.
public final class AnimalInfoText {
    private AnimalInfoText() {
    }

    public static Text format(
            String name,
            String speciesId,
            Optional<AnimalTraits> traits,
            double attributeScale,
            AgeStage stage,
            SizeSettings size
    ) {
        return format(name, speciesId, traits, attributeScale, stage, Optional.empty(), size, 0L);
    }

    public static Text format(
            String name,
            String speciesId,
            Optional<AnimalTraits> traits,
            double attributeScale,
            AgeStage stage,
            Optional<Text> pregnancyLine,
            SizeSettings size,
            long now
    ) {
        return format(name, speciesId, traits, attributeScale, stage, pregnancyLine, size, now, Text.EMPTY);
    }

    public static Text format(
            String name,
            String speciesId,
            Optional<AnimalTraits> traits,
            double attributeScale,
            AgeStage stage,
            Optional<Text> pregnancyLine,
            SizeSettings size,
            long now,
            Text milkText
    ) {
        double familiarity = traits.map(value -> FeaturesRepository.get(FamiliarityApi.class).familiarity(value)).orElse(0.0);
        double fertility = traits.filter(value -> value.sex() == Sex.FEMALE)
                .map(value -> FeaturesRepository.get(PregnancyApi.class).fertility(value, BarnyardConfig.current().ageFor(speciesId), now))
                .orElse(-1.0);
        return InfoLine.format(name, speciesId, traits, attributeScale, stage, pregnancyLine, size, familiarity, fertility, milkText);
    }

    public static List<Text> hoverLines(String name, Optional<AnimalTraits> traits, AgeStage stage, SizeSettings size) {
        return hoverLines(name, traits, stage, Optional.empty(), size);
    }

    public static List<Text> hoverLines(
            String name,
            Optional<AnimalTraits> traits,
            AgeStage stage,
            Optional<Text> pregnancyLine,
            SizeSettings size
    ) {
        return InfoLine.hoverLines(name, traits, stage, pregnancyLine, size);
    }
}
