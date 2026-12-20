package net.modcrafters.minecraft.barnyardromance.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Objects;

// What seasons do to animals, when a seasons mod is installed: an on/off switch for the whole feature and for each rule,
// and each rule's numbers. Chances are 0 to 1; factors multiply the usual amount or time.
public final class SeasonSettings {
    private static final double MAX_FACTOR = 4.0;

    public static final SeasonSettings DEFAULTS = new SeasonSettings(true, true, true, true, true, true, true, true, true,
            0.25, 0.5, 0.6, 1.5, 0.75, 3, 0.8, 1.15, 0.75, 1.5, 0.75, 1.5, 0.75, 1.15, 0.85, 0.75, 1.5, 9);

    private final boolean enabled;
    // Winter: a female may refuse love for the day.
    private final boolean refusal;
    // Winter: kids born and animals sheared in the cold are Chilled; grown-up Chilled kids are Frail.
    private final boolean chill;
    // Winter: a hen in the cold may lay nothing for the day.
    private final boolean eggs;
    // Early summer: kids grow faster and grow up Hardy.
    private final boolean summerBorn;
    // Autumn: males fight more, and mating costs less Vigour.
    private final boolean rut;
    // More wool from spring's first shearing, less in summer.
    private final boolean wool;
    // More milk in spring and early summer, less in winter.
    private final boolean milk;
    // Spring eggs hatch sooner, and thrown ones more often.
    private final boolean hatching;
    private final double winterRefusalChance;
    private final double winterNoEggChance;
    private final double chilledSpeed;
    private final double chilledGrowth;
    private final double chilledYield;
    private final int tonicDoses;
    private final double frailFactor;
    private final double hardyFactor;
    private final double summerGrowth;
    private final double rutFightFactor;
    private final double rutMatingCost;
    private final double springWoolFactor;
    private final double summerWoolFactor;
    private final double springMilkFactor;
    private final double winterMilkFactor;
    private final double springHatchFactor;
    private final double springThrownHatchFactor;
    // The block light that makes a spot warm (a torch gives 14, one less a block away).
    private final int warmLight;

    public SeasonSettings(boolean enabled, boolean refusal, boolean chill, boolean eggs, boolean summerBorn,
            boolean rut, boolean wool, boolean milk, boolean hatching, double winterRefusalChance,
            double winterNoEggChance, double chilledSpeed, double chilledGrowth, double chilledYield, int tonicDoses,
            double frailFactor, double hardyFactor, double summerGrowth, double rutFightFactor, double rutMatingCost,
            double springWoolFactor, double summerWoolFactor, double springMilkFactor, double winterMilkFactor,
            double springHatchFactor, double springThrownHatchFactor, int warmLight) {
        this.enabled = enabled;
        this.refusal = refusal;
        this.chill = chill;
        this.eggs = eggs;
        this.summerBorn = summerBorn;
        this.rut = rut;
        this.wool = wool;
        this.milk = milk;
        this.hatching = hatching;
        this.winterRefusalChance = winterRefusalChance;
        this.winterNoEggChance = winterNoEggChance;
        this.chilledSpeed = chilledSpeed;
        this.chilledGrowth = chilledGrowth;
        this.chilledYield = chilledYield;
        this.tonicDoses = tonicDoses;
        this.frailFactor = frailFactor;
        this.hardyFactor = hardyFactor;
        this.summerGrowth = summerGrowth;
        this.rutFightFactor = rutFightFactor;
        this.rutMatingCost = rutMatingCost;
        this.springWoolFactor = springWoolFactor;
        this.summerWoolFactor = summerWoolFactor;
        this.springMilkFactor = springMilkFactor;
        this.winterMilkFactor = winterMilkFactor;
        this.springHatchFactor = springHatchFactor;
        this.springThrownHatchFactor = springThrownHatchFactor;
        this.warmLight = warmLight;
    }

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
        JsonElement value = object.get(name);
        return value instanceof JsonPrimitive && ((JsonPrimitive) value).isBoolean() ? value.getAsBoolean() : fallback;
    }

    private static double clamp(JsonObject object, String name, double fallback, double min, double max) {
        JsonElement element = object.get(name);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        double value = element.getAsDouble();
        return Double.isFinite(value) ? Jdk.clamp(value, min, max) : fallback;
    }

    public boolean enabled() {
        return enabled;
    }

    public boolean refusal() {
        return refusal;
    }

    public boolean chill() {
        return chill;
    }

    public boolean eggs() {
        return eggs;
    }

    public boolean summerBorn() {
        return summerBorn;
    }

    public boolean rut() {
        return rut;
    }

    public boolean wool() {
        return wool;
    }

    public boolean milk() {
        return milk;
    }

    public boolean hatching() {
        return hatching;
    }

    public double winterRefusalChance() {
        return winterRefusalChance;
    }

    public double winterNoEggChance() {
        return winterNoEggChance;
    }

    public double chilledSpeed() {
        return chilledSpeed;
    }

    public double chilledGrowth() {
        return chilledGrowth;
    }

    public double chilledYield() {
        return chilledYield;
    }

    public int tonicDoses() {
        return tonicDoses;
    }

    public double frailFactor() {
        return frailFactor;
    }

    public double hardyFactor() {
        return hardyFactor;
    }

    public double summerGrowth() {
        return summerGrowth;
    }

    public double rutFightFactor() {
        return rutFightFactor;
    }

    public double rutMatingCost() {
        return rutMatingCost;
    }

    public double springWoolFactor() {
        return springWoolFactor;
    }

    public double summerWoolFactor() {
        return summerWoolFactor;
    }

    public double springMilkFactor() {
        return springMilkFactor;
    }

    public double winterMilkFactor() {
        return winterMilkFactor;
    }

    public double springHatchFactor() {
        return springHatchFactor;
    }

    public double springThrownHatchFactor() {
        return springThrownHatchFactor;
    }

    public int warmLight() {
        return warmLight;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SeasonSettings)) {
            return false;
        }
        SeasonSettings other = (SeasonSettings) o;
        return enabled == other.enabled
                && refusal == other.refusal
                && chill == other.chill
                && eggs == other.eggs
                && summerBorn == other.summerBorn
                && rut == other.rut
                && wool == other.wool
                && milk == other.milk
                && hatching == other.hatching
                && Double.compare(winterRefusalChance, other.winterRefusalChance) == 0
                && Double.compare(winterNoEggChance, other.winterNoEggChance) == 0
                && Double.compare(chilledSpeed, other.chilledSpeed) == 0
                && Double.compare(chilledGrowth, other.chilledGrowth) == 0
                && Double.compare(chilledYield, other.chilledYield) == 0
                && tonicDoses == other.tonicDoses
                && Double.compare(frailFactor, other.frailFactor) == 0
                && Double.compare(hardyFactor, other.hardyFactor) == 0
                && Double.compare(summerGrowth, other.summerGrowth) == 0
                && Double.compare(rutFightFactor, other.rutFightFactor) == 0
                && Double.compare(rutMatingCost, other.rutMatingCost) == 0
                && Double.compare(springWoolFactor, other.springWoolFactor) == 0
                && Double.compare(summerWoolFactor, other.summerWoolFactor) == 0
                && Double.compare(springMilkFactor, other.springMilkFactor) == 0
                && Double.compare(winterMilkFactor, other.winterMilkFactor) == 0
                && Double.compare(springHatchFactor, other.springHatchFactor) == 0
                && Double.compare(springThrownHatchFactor, other.springThrownHatchFactor) == 0
                && warmLight == other.warmLight;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, refusal, chill, eggs, summerBorn, rut, wool, milk, hatching, winterRefusalChance, winterNoEggChance, chilledSpeed, chilledGrowth, chilledYield, tonicDoses, frailFactor, hardyFactor, summerGrowth, rutFightFactor, rutMatingCost, springWoolFactor, summerWoolFactor, springMilkFactor, winterMilkFactor, springHatchFactor, springThrownHatchFactor, warmLight);
    }

    @Override
    public String toString() {
        return "SeasonSettings[enabled=" + enabled + ", refusal=" + refusal + ", chill=" + chill + ", eggs=" + eggs + ", summerBorn=" + summerBorn + ", rut=" + rut + ", wool=" + wool + ", milk=" + milk + ", hatching=" + hatching + ", winterRefusalChance=" + winterRefusalChance + ", winterNoEggChance=" + winterNoEggChance + ", chilledSpeed=" + chilledSpeed + ", chilledGrowth=" + chilledGrowth + ", chilledYield=" + chilledYield + ", tonicDoses=" + tonicDoses + ", frailFactor=" + frailFactor + ", hardyFactor=" + hardyFactor + ", summerGrowth=" + summerGrowth + ", rutFightFactor=" + rutFightFactor + ", rutMatingCost=" + rutMatingCost + ", springWoolFactor=" + springWoolFactor + ", summerWoolFactor=" + summerWoolFactor + ", springMilkFactor=" + springMilkFactor + ", winterMilkFactor=" + winterMilkFactor + ", springHatchFactor=" + springHatchFactor + ", springThrownHatchFactor=" + springThrownHatchFactor + ", warmLight=" + warmLight + "]";
    }
}
