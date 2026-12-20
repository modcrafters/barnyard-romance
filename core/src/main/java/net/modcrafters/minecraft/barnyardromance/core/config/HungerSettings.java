package net.modcrafters.minecraft.barnyardromance.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.util.Objects;

// Whether a hungry pet takes damage, how low it can be starved, how much it loses a day, and how many missed days it
// pays for when the world wakes up after time has passed.
public final class HungerSettings {
    public enum CatchUp { EVERY_DAY, ONE_DAY, NONE }

    public static final HungerSettings DEFAULTS = new HungerSettings(true, 1.0, 1.0, CatchUp.EVERY_DAY);

    private final boolean hurts;
    private final double minHealth;
    private final double dailyDamage;
    private final CatchUp catchUp;

    public HungerSettings(boolean hurts, double minHealth, double dailyDamage, CatchUp catchUp) {
        this.hurts = hurts;
        this.minHealth = minHealth;
        this.dailyDamage = dailyDamage;
        this.catchUp = catchUp;
    }

    // A bad or missing value keeps its default; this never throws.
    static HungerSettings from(JsonObject object) {
        return new HungerSettings(
                isBoolean(object.get("hurts")) ? object.get("hurts").getAsBoolean() : DEFAULTS.hurts,
                Math.max(0.0, number(object, "minHealth", DEFAULTS.minHealth)),
                Math.max(0.0, number(object, "dailyDamage", DEFAULTS.dailyDamage)),
                catchUp(object.get("catchUp"))
        );
    }

    JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.addProperty("hurts", hurts);
        object.addProperty("minHealth", minHealth);
        object.addProperty("dailyDamage", dailyDamage);
        object.addProperty("catchUp", catchUp.name());
        return object;
    }

    // Hand-written config says "one_day" as readily as "ONE_DAY"; anything else is warned about, not silently dropped.
    private static CatchUp catchUp(JsonElement element) {
        if (element == null) {
            return DEFAULTS.catchUp;
        }
        if (element.isJsonPrimitive() && element.getAsJsonPrimitive().isString()) {
            for (CatchUp value : CatchUp.values()) {
                if (value.name().equalsIgnoreCase(element.getAsString().trim())) {
                    return value;
                }
            }
        }
        Constants.LOG.warn("Unknown hunger catchUp {}, using {}: it must be EVERY_DAY, ONE_DAY or NONE", element, DEFAULTS.catchUp);
        return DEFAULTS.catchUp;
    }

    private static double number(JsonObject object, String name, double fallback) {
        JsonElement element = object.get(name);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        double value = element.getAsDouble();
        return Double.isFinite(value) ? value : fallback;
    }

    private static boolean isBoolean(JsonElement element) {
        return element instanceof JsonPrimitive && ((JsonPrimitive) element).isBoolean();
    }

    public boolean hurts() {
        return hurts;
    }

    public double minHealth() {
        return minHealth;
    }

    public double dailyDamage() {
        return dailyDamage;
    }

    public CatchUp catchUp() {
        return catchUp;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof HungerSettings)) {
            return false;
        }
        HungerSettings other = (HungerSettings) o;
        return hurts == other.hurts
                && Double.compare(minHealth, other.minHealth) == 0
                && Double.compare(dailyDamage, other.dailyDamage) == 0
                && Objects.equals(catchUp, other.catchUp);
    }

    @Override
    public int hashCode() {
        return Objects.hash(hurts, minHealth, dailyDamage, catchUp);
    }

    @Override
    public String toString() {
        return "HungerSettings[hurts=" + hurts + ", minHealth=" + minHealth + ", dailyDamage=" + dailyDamage
                + ", catchUp=" + catchUp + "]";
    }
}
