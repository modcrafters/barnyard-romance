package net.modcrafters.minecraft.barnyardromance.herd;

import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.text.Names;
import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

// The one-line summary the info stick prints, for every version. Its words are lower case mid-sentence, so it has its
// own keys. familiarity and fertility are worked out by the caller; fertility is shown for females only.
public final class InfoLine {
    private static final String SEPARATOR = ", ";

    private InfoLine() {
    }

    public static Text format(
            String name,
            String speciesId,
            Optional<AnimalTraits> traits,
            double attributeScale,
            AgeStage stage,
            Optional<Text> pregnancyLine,
            SizeSettings size,
            double familiarity,
            double fertility,
            Text milkText
    ) {
        String attribute = formatScale(attributeScale);
        List<Text> parts = new ArrayList<>();
        if (!traits.isPresent()) {
            parts.add(Text.of("gui.barnyard_romance.info.unassigned"));
            parts.add(Text.of("gui.barnyard_romance.info.attribute", attribute));
            parts.add(life(stage));
        } else {
            AnimalTraits value = traits.get();
            parts.add(label(value, size));
            parts.add(Text.of("gui.barnyard_romance.info.scale", formatScale(value.scale()), attribute));
            parts.add(life(stage));
            parts.add(Text.of("gui.barnyard_romance.info.familiar", Names.percent(familiarity)));
            parts.add(Text.of("gui.barnyard_romance.info.growth", Growth.clock(value.growthTicks())));
            parts.add(Text.of("gui.barnyard_romance.info.weight", Names.percent(value.weight())));
            if (value.sex() == Sex.FEMALE) {
                parts.add(Text.of("gui.barnyard_romance.info.fertility", Names.percent(fertility)));
            }
            if (!milkText.isEmpty()) {
                parts.add(Text.of("gui.barnyard_romance.info.milk", milkText));
            }
        }
        pregnancyLine.ifPresent(parts::add);
        return Text.of("gui.barnyard_romance.info.line", name, speciesId, Text.join(SEPARATOR, parts));
    }

    public static List<Text> hoverLines(
            String name,
            Optional<AnimalTraits> traits,
            AgeStage stage,
            Optional<Text> pregnancyLine,
            SizeSettings size
    ) {
        if (!traits.isPresent()) {
            return Collections.emptyList();
        }
        AnimalTraits value = traits.get();
        Text detail = Text.join(SEPARATOR, Arrays.asList(
                label(value, size),
                life(stage),
                Text.of("gui.barnyard_romance.info.growth", Growth.clock(value.growthTicks()))
        ));
        if (!pregnancyLine.isPresent()) {
            return Arrays.asList(Text.plain(name), detail);
        }
        return Arrays.asList(Text.plain(name), detail, pregnancyLine.get());
    }

    private static Text label(AnimalTraits traits, SizeSettings size) {
        String letter = SizeClasses.of(traits.sex(), traits.scale(), size).name();
        return traits.sex() == Sex.FEMALE
                ? Text.of("gui.barnyard_romance.info.female", letter)
                : Text.of("gui.barnyard_romance.info.male", letter);
    }

    private static Text life(AgeStage stage) {
        switch (stage) {
            case BABY:
                return Text.of("gui.barnyard_romance.info.baby");
            case YOUNG:
                return Text.of("gui.barnyard_romance.info.young");
            case OLD:
                return Text.of("gui.barnyard_romance.info.old");
            default:
                return Text.of("gui.barnyard_romance.info.adult");
        }
    }

    private static String formatScale(double scale) {
        return String.format(Locale.ROOT, "%.4f", scale);
    }
}
