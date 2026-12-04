package net.modcrafters.minecraft.barnyardromance.pregnancy.api;

import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

// The words for a pregnancy's progress, shared by every version's stat sheet.
public final class PregnancyLines {
    private PregnancyLines() {
    }

    public static Text describe(double progress, long remainingTicks) {
        if (remainingTicks <= 0) {
            return Text.of("gui.barnyard_romance.pregnancy.due_line");
        }
        return Text.of("gui.barnyard_romance.pregnancy.line", percent(progress), Growth.clock(remainingTicks));
    }

    // Rounded, and never 100 while time is left: "due" says that.
    public static int percent(double progress) {
        return Jdk.clamp(Math.round(progress * 100.0), 0, 99);
    }

    public static Text withFather(Text line, String fatherSpecies) {
        if (fatherSpecies == null || fatherSpecies.trim().isEmpty()) {
            return line;
        }
        return Text.of("gui.barnyard_romance.pregnancy.with_father", line, fatherSpecies);
    }

    public static Text clock(long remainingTicks) {
        if (remainingTicks <= 0) {
            return Text.of("gui.barnyard_romance.pregnancy.due");
        }
        return Growth.clock(remainingTicks);
    }
}
