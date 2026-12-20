package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.pregnancy.api.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyLines;
import net.modcrafters.minecraft.hearthlib.text.Text;

// A pregnancy's progress line; the words themselves are core's PregnancyLines, shared with 1.12.2.
public final class PregnancyText {
    private PregnancyText() {
    }

    public static Text describe(double progress, long remainingTicks) {
        return PregnancyLines.describe(progress, remainingTicks);
    }

    public static int percent(double progress) {
        return PregnancyLines.percent(progress);
    }

    public static Text withFather(Text line, String fatherSpecies) {
        return PregnancyLines.withFather(line, fatherSpecies);
    }

    public static Text line(Pregnancy pregnancy, long now, boolean includeFather) {
        Text described = describe(
                PregnancyClock.progress(now, pregnancy),
                PregnancyClock.remainingTicks(now, pregnancy)
        );
        if (!includeFather) {
            return described;
        }
        return withFather(described, pregnancy.fatherSpecies());
    }

    public static Text clock(long remainingTicks) {
        return PregnancyLines.clock(remainingTicks);
    }
}
