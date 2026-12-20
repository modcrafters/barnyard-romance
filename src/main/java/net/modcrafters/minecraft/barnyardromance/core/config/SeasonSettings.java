package net.modcrafters.minecraft.barnyardromance.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

// What seasons do to animals, when a seasons mod is installed: an on/off switch for the whole feature and for each rule,
// and each rule's numbers. Chances are 0 to 1; factors multiply the usual amount or time.
public record SeasonSettings(
        boolean enabled,
        // Winter: a female may refuse love for the day.
        boolean refusal,
        // Winter: kids born and animals sheared in the cold are Chilled; grown-up Chilled kids are Frail.
        boolean chill,
        // Winter: a hen in the cold may lay nothing for the day.
        boolean eggs,
        // Early summer: kids grow faster and grow up Hardy.
        boolean summerBorn,
        // Autumn: males fight more, and mating costs less Vigour.
        boolean rut,
        // More wool from spring's first shearing, less in summer.
        boolean wool,
        // More milk in spring and early summer, less in winter.
        boolean milk,
        // Spring eggs hatch sooner, and thrown ones more often.
        boolean hatching,
        double winterRefusalChance,
        double winterNoEggChance,
        double chilledSpeed,
        double chilledGrowth,
        double chilledYield,
        int tonicDoses,
        double frailFactor,
        double hardyFactor,
        double summerGrowth,
        double rutFightFactor,
        double rutMatingCost,
        double springWoolFactor,
        double summerWoolFactor,
        double springMilkFactor,
        double winterMilkFactor,
        double springHatchFactor,
        double springThrownHatchFactor,
        // The block light that makes a spot warm (a torch gives 14, one less a block away).
        int warmLight
) {
    private static final double MAX_FACTOR = 4.0;

    public static final SeasonSettings DEFAULTS = new SeasonSettings(true, true, true, true, true, true, true, true, true,
            0.25, 0.5, 0.6, 1.5, 0.75, 3, 0.8, 1.15, 0.75, 1.5, 0.75, 1.5, 0.75, 1.15, 0.85, 0.75, 1.5, 9);

    // A bad or missing value keeps its default, and one out of range is clamped; this never throws.
    static SeasonSettings from(JsonObject object) {
        SeasonSettings d = DEFAULTS;
        return new SeasonSettings(
                bool(object, "enabled", d.enabled),
                bool(object, "refusal", d.refusal),
                bool(object, "chill", d.chill),
                bool(object, "eggs", d.eggs),
                bool(object, "summerBorn", d.summerBorn),
                bool(object, "rut", d.rut),
                bool(object, "wool", d.wool),
                bool(object, "milk", d.milk),
                bool(object, "hatching", d.hatching),
                clamp(object, "winterRefusalChance", d.winterRefusalChance, 0.0, 1.0),
                clamp(object, "winterNoEggChance", d.winterNoEggChance, 0.0, 1.0),
                clamp(object, "chilledSpeed", d.chilledSpeed, 0.05, 1.0),
                clamp(object, "chilledGrowth", d.chilledGrowth, 0.1, 10.0),
                clamp(object, "chilledYield", d.chilledYield, 0.05, 1.0),
                (int) Math.round(clamp(object, "tonicDoses", d.tonicDoses, 1, 16)),
                clamp(object, "frailFactor", d.frailFactor, 0.1, 1.0),
                clamp(object, "hardyFactor", d.hardyFactor, 1.0, 2.0),
                clamp(object, "summerGrowth", d.summerGrowth, 0.1, 10.0),
                clamp(object, "rutFightFactor", d.rutFightFactor, 0.0, MAX_FACTOR),
                clamp(object, "rutMatingCost", d.rutMatingCost, 0.0, MAX_FACTOR),
                clamp(object, "springWoolFactor", d.springWoolFactor, 0.0, MAX_FACTOR),
                clamp(object, "summerWoolFactor", d.summerWoolFactor, 0.0, MAX_FACTOR),
                clamp(object, "springMilkFactor", d.springMilkFactor, 0.0, MAX_FACTOR),
                clamp(object, "winterMilkFactor", d.winterMilkFactor, 0.0, MAX_FACTOR),
                clamp(object, "springHatchFactor", d.springHatchFactor, 0.1, MAX_FACTOR),
                clamp(object, "springThrownHatchFactor", d.springThrownHatchFactor, 0.0, MAX_FACTOR),
                (int) Math.round(clamp(object, "warmLight", d.warmLight, 0, 15))
        );
    }

    JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.addProperty("enabled", enabled);
        object.addProperty("refusal", refusal);
        object.addProperty("chill", chill);
        object.addProperty("eggs", eggs);
        object.addProperty("summerBorn", summerBorn);
        object.addProperty("rut", rut);
        object.addProperty("wool", wool);
        object.addProperty("milk", milk);
        object.addProperty("hatching", hatching);
        object.addProperty("winterRefusalChance", winterRefusalChance);
        object.addProperty("winterNoEggChance", winterNoEggChance);
        object.addProperty("chilledSpeed", chilledSpeed);
        object.addProperty("chilledGrowth", chilledGrowth);
        object.addProperty("chilledYield", chilledYield);
        object.addProperty("tonicDoses", tonicDoses);
        object.addProperty("frailFactor", frailFactor);
        object.addProperty("hardyFactor", hardyFactor);
        object.addProperty("summerGrowth", summerGrowth);
        object.addProperty("rutFightFactor", rutFightFactor);
        object.addProperty("rutMatingCost", rutMatingCost);
        object.addProperty("springWoolFactor", springWoolFactor);
        object.addProperty("summerWoolFactor", summerWoolFactor);
        object.addProperty("springMilkFactor", springMilkFactor);
        object.addProperty("winterMilkFactor", winterMilkFactor);
        object.addProperty("springHatchFactor", springHatchFactor);
        object.addProperty("springThrownHatchFactor", springThrownHatchFactor);
        object.addProperty("warmLight", warmLight);
        return object;
    }

    private static boolean bool(JsonObject object, String name, boolean fallback) {
        return object.get(name) instanceof JsonPrimitive primitive && primitive.isBoolean() ? primitive.getAsBoolean() : fallback;
    }

    private static double clamp(JsonObject object, String name, double fallback, double min, double max) {
        JsonElement element = object.get(name);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        double value = element.getAsDouble();
        return Double.isFinite(value) ? Jdk.clamp(value, min, max) : fallback;
    }
}
