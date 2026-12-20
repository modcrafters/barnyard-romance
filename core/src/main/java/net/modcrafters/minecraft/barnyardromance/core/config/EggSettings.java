package net.modcrafters.minecraft.barnyardromance.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import org.jspecify.annotations.Nullable;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Objects;

// How a species lays eggs instead of giving birth. plainEgg is the item a hen lays; null means vanilla's egg for the
// hen's variant. Counts are eggs a day, ranges are blocks, and hatchTicks is how long a fertilized egg sits in a box.
public final class EggSettings {
    public static final EggSettings NONE = new EggSettings(false, null, new Range(24_000L, 24_000L), 0, 0, 0, 0, 0, 0.0);
    public static final EggSettings CHICKEN = new EggSettings(true, null, new Range(20_000L, 28_000L), 1, 2, 1, 16, 16, 0.125);
    private static final long MAX_HATCH_TICKS = 480_000L;
    private static final int MAX_PER_DAY = 16;
    private static final int MAX_RANGE = 64;

    private final boolean enabled;
    private final @Nullable String plainEgg;
    private final Range hatchTicks;
    private final int smallPerDay;
    private final int largePerDay;
    private final int happyBonus;
    private final int boxRange;
    private final int roosterRange;
    private final double thrownHatchChance;

    public EggSettings(boolean enabled, @Nullable String plainEgg, Range hatchTicks, int smallPerDay, int largePerDay,
            int happyBonus, int boxRange, int roosterRange, double thrownHatchChance) {
        this.enabled = enabled;
        this.plainEgg = plainEgg;
        this.hatchTicks = hatchTicks;
        this.smallPerDay = smallPerDay;
        this.largePerDay = largePerDay;
        this.happyBonus = happyBonus;
        this.boxRange = boxRange;
        this.roosterRange = roosterRange;
        this.thrownHatchChance = thrownHatchChance;
    }

    public EggSettings withPlainEgg(String egg) {
        return new EggSettings(enabled, egg, hatchTicks, smallPerDay, largePerDay, happyBonus, boxRange, roosterRange, thrownHatchChance);
    }

    EggSettings disabled() {
        return new EggSettings(false, plainEgg, hatchTicks, smallPerDay, largePerDay, happyBonus, boxRange, roosterRange, thrownHatchChance);
    }

    // A bad or missing value keeps the fallback's; this never throws.
    static EggSettings from(JsonObject object, EggSettings fallback) {
        Range hatch = Range.of(
                whole(object, "hatchTicksMin", fallback.hatchTicks.min()),
                whole(object, "hatchTicksMax", fallback.hatchTicks.max())
        ).clamp(1L, MAX_HATCH_TICKS);
        return new EggSettings(
                object.has("enabled") && isBoolean(object.get("enabled")) ? object.get("enabled").getAsBoolean() : fallback.enabled,
                object.has("plainEgg") && isString(object.get("plainEgg")) ? object.get("plainEgg").getAsString() : fallback.plainEgg,
                hatch,
                (int) Jdk.clamp(whole(object, "smallPerDay", fallback.smallPerDay), 0, MAX_PER_DAY),
                (int) Jdk.clamp(whole(object, "largePerDay", fallback.largePerDay), 0, MAX_PER_DAY),
                (int) Jdk.clamp(whole(object, "happyBonus", fallback.happyBonus), 0, MAX_PER_DAY),
                (int) Jdk.clamp(whole(object, "boxRange", fallback.boxRange), 0, MAX_RANGE),
                (int) Jdk.clamp(whole(object, "roosterRange", fallback.roosterRange), 0, MAX_RANGE),
                Jdk.clamp(number(object, "thrownHatchChance", fallback.thrownHatchChance), 0.0, 1.0)
        );
    }

    private static long whole(JsonObject object, String name, long fallback) {
        JsonElement element = object.get(name);
        return isNumber(element) ? Math.round(element.getAsDouble()) : fallback;
    }

    private static double number(JsonObject object, String name, double fallback) {
        JsonElement element = object.get(name);
        return isNumber(element) ? element.getAsDouble() : fallback;
    }

    private static boolean isNumber(@Nullable JsonElement element) {
        return element instanceof JsonPrimitive && ((JsonPrimitive) element).isNumber();
    }

    private static boolean isBoolean(JsonElement element) {
        return element instanceof JsonPrimitive && ((JsonPrimitive) element).isBoolean();
    }

    private static boolean isString(JsonElement element) {
        return element instanceof JsonPrimitive && ((JsonPrimitive) element).isString();
    }

    public boolean enabled() {
        return enabled;
    }

    public @Nullable String plainEgg() {
        return plainEgg;
    }

    public Range hatchTicks() {
        return hatchTicks;
    }

    public int smallPerDay() {
        return smallPerDay;
    }

    public int largePerDay() {
        return largePerDay;
    }

    public int happyBonus() {
        return happyBonus;
    }

    public int boxRange() {
        return boxRange;
    }

    public int roosterRange() {
        return roosterRange;
    }

    public double thrownHatchChance() {
        return thrownHatchChance;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof EggSettings)) {
            return false;
        }
        EggSettings other = (EggSettings) o;
        return enabled == other.enabled
                && Objects.equals(plainEgg, other.plainEgg)
                && Objects.equals(hatchTicks, other.hatchTicks)
                && smallPerDay == other.smallPerDay
                && largePerDay == other.largePerDay
                && happyBonus == other.happyBonus
                && boxRange == other.boxRange
                && roosterRange == other.roosterRange
                && Double.compare(thrownHatchChance, other.thrownHatchChance) == 0;
    }

    @Override
    public int hashCode() {
        return Objects.hash(enabled, plainEgg, hatchTicks, smallPerDay, largePerDay, happyBonus, boxRange, roosterRange,
                thrownHatchChance);
    }

    @Override
    public String toString() {
        return "EggSettings[enabled=" + enabled + ", plainEgg=" + plainEgg + ", hatchTicks=" + hatchTicks
                + ", smallPerDay=" + smallPerDay + ", largePerDay=" + largePerDay + ", happyBonus=" + happyBonus
                + ", boxRange=" + boxRange + ", roosterRange=" + roosterRange
                + ", thrownHatchChance=" + thrownHatchChance + "]";
    }
}
