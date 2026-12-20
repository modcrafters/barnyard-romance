package net.modcrafters.minecraft.barnyardromance.core.config;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.Objects;

// The numbers behind familiarity, growth, inheritance, fertility, old age, food healing, milk, yield, Vigour, fights,
// feeders, escapes and grumpy pets. Ranges are in blocks.
// The familiarity losses are per hungry day, per milking and per shearing.
public final class Tuning {
    private static final double MAX_FOOD_HEAL = 20.0;
    private static final long MAX_MILK_TICKS = 2_400_000L;
    private static final int MAX_MILKINGS = 16;
    private static final double MAX_YIELD = 4.0;
    private static final double MAX_HEALTH_COST = 20.0;
    private static final long MAX_RANGE = 64L;

    public static final Tuning DEFAULTS = new Tuning(0.2, 0.3, 15_000, 30_000, 24_000, 0.35, 0.45, 0.25, 0.05, 0.25, 0.1, 0.25, 0.5, 0.1, 0.5, 1.0,
            72_000L, 72_000L, 1, 2, 1.25, 1.0, 0.75, 1.0, 0.05, 0.05, 0.05, 0.4, 0.8, 0.5, 0.2,
            0.3, 0.15, 2.0, 1.0, 16, 0.5, 0.25, 0.05, 8, 1000, 16, 2, 2, 2, 2, 2, 0.10, 0.10, 16);

    private final double familiarityGain;
    private final double familiarityThreshold;
    private final int growthFastTicks;
    private final int growthSlowTicks;
    private final int growthWildTicks;
    private final double improveBaseChance;
    private final double improveNutritionChance;
    private final double improveStep;
    private final double inheritSpread;
    private final double fertilityCostPerBirth;
    private final double fertilityRecoveryPerDay;
    private final double fertilityMinToConceive;
    private final double oldFertilityFactor;
    private final double deathSpread;
    private final double foodHealFactor;
    private final double foodHealDefault;
    private final long lactationTicks;
    private final long milkKeepsFlowingTicks;
    private final int milkingsPerDaySmall;
    private final int milkingsPerDayLarge;
    private final double maleYield;
    private final double femaleYield;
    private final double oldYieldFactor;
    private final double yieldScaleExponent;
    private final double familiarityHungerLoss;
    private final double familiarityMilkingCost;
    private final double familiarityShearingCost;
    private final double wildFamiliarityCap;
    private final double wildPetFamiliarityCap;
    private final double refusalBelow;
    private final double refusalChance;
    private final double vigourPerMating;
    private final double vigourPerEgg;
    private final double hungryMatingHealth;
    private final double hungryEggHealth;
    private final int matingRange;
    private final double rivalFightChance;
    private final double roosterFightChance;
    private final double wildFightChance;
    private final int fightStopRange;
    private final int fightTruceTicks;
    private final int feederRange;
    private final int mangerFullDays;
    private final int feederFullDays;
    private final int troughFullDays;
    private final int birdFeederFullDays;
    private final int petBowlFullDays;
    private final double escapeBelow;
    private final double escapeChance;
    private final int sulkRange;

    public Tuning(double familiarityGain, double familiarityThreshold, int growthFastTicks, int growthSlowTicks,
            int growthWildTicks, double improveBaseChance, double improveNutritionChance, double improveStep,
            double inheritSpread, double fertilityCostPerBirth, double fertilityRecoveryPerDay,
            double fertilityMinToConceive, double oldFertilityFactor, double deathSpread, double foodHealFactor,
            double foodHealDefault, long lactationTicks, long milkKeepsFlowingTicks, int milkingsPerDaySmall,
            int milkingsPerDayLarge, double maleYield, double femaleYield, double oldYieldFactor,
            double yieldScaleExponent, double familiarityHungerLoss, double familiarityMilkingCost,
            double familiarityShearingCost, double wildFamiliarityCap, double wildPetFamiliarityCap,
            double refusalBelow, double refusalChance, double vigourPerMating, double vigourPerEgg,
            double hungryMatingHealth, double hungryEggHealth, int matingRange, double rivalFightChance,
            double roosterFightChance, double wildFightChance, int fightStopRange, int fightTruceTicks, int feederRange,
            int mangerFullDays, int feederFullDays, int troughFullDays, int birdFeederFullDays, int petBowlFullDays,
            double escapeBelow, double escapeChance, int sulkRange) {
        this.familiarityGain = familiarityGain;
        this.familiarityThreshold = familiarityThreshold;
        this.growthFastTicks = growthFastTicks;
        this.growthSlowTicks = growthSlowTicks;
        this.growthWildTicks = growthWildTicks;
        this.improveBaseChance = improveBaseChance;
        this.improveNutritionChance = improveNutritionChance;
        this.improveStep = improveStep;
        this.inheritSpread = inheritSpread;
        this.fertilityCostPerBirth = fertilityCostPerBirth;
        this.fertilityRecoveryPerDay = fertilityRecoveryPerDay;
        this.fertilityMinToConceive = fertilityMinToConceive;
        this.oldFertilityFactor = oldFertilityFactor;
        this.deathSpread = deathSpread;
        this.foodHealFactor = foodHealFactor;
        this.foodHealDefault = foodHealDefault;
        this.lactationTicks = lactationTicks;
        this.milkKeepsFlowingTicks = milkKeepsFlowingTicks;
        this.milkingsPerDaySmall = milkingsPerDaySmall;
        this.milkingsPerDayLarge = milkingsPerDayLarge;
        this.maleYield = maleYield;
        this.femaleYield = femaleYield;
        this.oldYieldFactor = oldYieldFactor;
        this.yieldScaleExponent = yieldScaleExponent;
        this.familiarityHungerLoss = familiarityHungerLoss;
        this.familiarityMilkingCost = familiarityMilkingCost;
        this.familiarityShearingCost = familiarityShearingCost;
        this.wildFamiliarityCap = wildFamiliarityCap;
        this.wildPetFamiliarityCap = wildPetFamiliarityCap;
        this.refusalBelow = refusalBelow;
        this.refusalChance = refusalChance;
        this.vigourPerMating = vigourPerMating;
        this.vigourPerEgg = vigourPerEgg;
        this.hungryMatingHealth = hungryMatingHealth;
        this.hungryEggHealth = hungryEggHealth;
        this.matingRange = matingRange;
        this.rivalFightChance = rivalFightChance;
        this.roosterFightChance = roosterFightChance;
        this.wildFightChance = wildFightChance;
        this.fightStopRange = fightStopRange;
        this.fightTruceTicks = fightTruceTicks;
        this.feederRange = feederRange;
        this.mangerFullDays = mangerFullDays;
        this.feederFullDays = feederFullDays;
        this.troughFullDays = troughFullDays;
        this.birdFeederFullDays = birdFeederFullDays;
        this.petBowlFullDays = petBowlFullDays;
        this.escapeBelow = escapeBelow;
        this.escapeChance = escapeChance;
        this.sulkRange = sulkRange;
    }

    // A bad or missing value keeps its default; this never throws.
    static Tuning from(JsonObject object) {
        int fast = ticks(object, "growthFastTicks", DEFAULTS.growthFastTicks);
        int slow = ticks(object, "growthSlowTicks", DEFAULTS.growthSlowTicks);
        if (fast > slow) {
            int swap = fast;
            fast = slow;
            slow = swap;
        }
        int wild = Jdk.clamp(ticks(object, "growthWildTicks", DEFAULTS.growthWildTicks), fast, slow);
        return new Tuning(
                unit(object, "familiarityGain", DEFAULTS.familiarityGain),
                unit(object, "familiarityThreshold", DEFAULTS.familiarityThreshold),
                fast,
                slow,
                wild,
                unit(object, "improveBaseChance", DEFAULTS.improveBaseChance),
                unit(object, "improveNutritionChance", DEFAULTS.improveNutritionChance),
                unit(object, "improveStep", DEFAULTS.improveStep),
                unit(object, "inheritSpread", DEFAULTS.inheritSpread),
                unit(object, "fertilityCostPerBirth", DEFAULTS.fertilityCostPerBirth),
                unit(object, "fertilityRecoveryPerDay", DEFAULTS.fertilityRecoveryPerDay),
                unit(object, "fertilityMinToConceive", DEFAULTS.fertilityMinToConceive),
                unit(object, "oldFertilityFactor", DEFAULTS.oldFertilityFactor),
                unit(object, "deathSpread", DEFAULTS.deathSpread),
                unit(object, "foodHealFactor", DEFAULTS.foodHealFactor),
                Jdk.clamp(number(object, "foodHealDefault", DEFAULTS.foodHealDefault), 0.0, MAX_FOOD_HEAL),
                milkTicks(object, "lactationTicks", DEFAULTS.lactationTicks),
                milkTicks(object, "milkKeepsFlowingTicks", DEFAULTS.milkKeepsFlowingTicks),
                milkings(object, "milkingsPerDaySmall", DEFAULTS.milkingsPerDaySmall),
                milkings(object, "milkingsPerDayLarge", DEFAULTS.milkingsPerDayLarge),
                yieldFactor(object, "maleYield", DEFAULTS.maleYield),
                yieldFactor(object, "femaleYield", DEFAULTS.femaleYield),
                yieldFactor(object, "oldYieldFactor", DEFAULTS.oldYieldFactor),
                yieldFactor(object, "yieldScaleExponent", DEFAULTS.yieldScaleExponent),
                unit(object, "familiarityHungerLoss", DEFAULTS.familiarityHungerLoss),
                unit(object, "familiarityMilkingCost", DEFAULTS.familiarityMilkingCost),
                unit(object, "familiarityShearingCost", DEFAULTS.familiarityShearingCost),
                unit(object, "wildFamiliarityCap", DEFAULTS.wildFamiliarityCap),
                unit(object, "wildPetFamiliarityCap", DEFAULTS.wildPetFamiliarityCap),
                unit(object, "refusalBelow", DEFAULTS.refusalBelow),
                unit(object, "refusalChance", DEFAULTS.refusalChance),
                unit(object, "vigourPerMating", DEFAULTS.vigourPerMating),
                unit(object, "vigourPerEgg", DEFAULTS.vigourPerEgg),
                Jdk.clamp(number(object, "hungryMatingHealth", DEFAULTS.hungryMatingHealth), 0.0, MAX_HEALTH_COST),
                Jdk.clamp(number(object, "hungryEggHealth", DEFAULTS.hungryEggHealth), 0.0, MAX_HEALTH_COST),
                // Configs from before the rename say rivalRange.
                range(object, object.has("matingRange") ? "matingRange" : "rivalRange", DEFAULTS.matingRange),
                unit(object, "rivalFightChance", DEFAULTS.rivalFightChance),
                unit(object, "roosterFightChance", DEFAULTS.roosterFightChance),
                unit(object, "wildFightChance", DEFAULTS.wildFightChance),
                range(object, "fightStopRange", DEFAULTS.fightStopRange),
                (int) Jdk.clamp(Math.round(number(object, "fightTruceTicks", DEFAULTS.fightTruceTicks)), 0L, Integer.MAX_VALUE),
                range(object, "feederRange", DEFAULTS.feederRange),
                (int) Jdk.clamp(Math.round(number(object, "mangerFullDays", DEFAULTS.mangerFullDays)), 1L, 365L),
                (int) Jdk.clamp(Math.round(number(object, "feederFullDays", DEFAULTS.feederFullDays)), 1L, 365L),
                (int) Jdk.clamp(Math.round(number(object, "troughFullDays", DEFAULTS.troughFullDays)), 1L, 365L),
                (int) Jdk.clamp(Math.round(number(object, "birdFeederFullDays", DEFAULTS.birdFeederFullDays)), 1L, 365L),
                (int) Jdk.clamp(Math.round(number(object, "petBowlFullDays", DEFAULTS.petBowlFullDays)), 1L, 365L),
                unit(object, "escapeBelow", DEFAULTS.escapeBelow),
                unit(object, "escapeChance", DEFAULTS.escapeChance),
                range(object, "sulkRange", DEFAULTS.sulkRange)
        );
    }

    JsonObject toJson() {
        JsonObject object = new JsonObject();
        object.addProperty("familiarityGain", familiarityGain);
        object.addProperty("familiarityThreshold", familiarityThreshold);
        object.addProperty("growthFastTicks", growthFastTicks);
        object.addProperty("growthSlowTicks", growthSlowTicks);
        object.addProperty("growthWildTicks", growthWildTicks);
        object.addProperty("improveBaseChance", improveBaseChance);
        object.addProperty("improveNutritionChance", improveNutritionChance);
        object.addProperty("improveStep", improveStep);
        object.addProperty("inheritSpread", inheritSpread);
        object.addProperty("fertilityCostPerBirth", fertilityCostPerBirth);
        object.addProperty("fertilityRecoveryPerDay", fertilityRecoveryPerDay);
        object.addProperty("fertilityMinToConceive", fertilityMinToConceive);
        object.addProperty("oldFertilityFactor", oldFertilityFactor);
        object.addProperty("deathSpread", deathSpread);
        object.addProperty("foodHealFactor", foodHealFactor);
        object.addProperty("foodHealDefault", foodHealDefault);
        object.addProperty("lactationTicks", lactationTicks);
        object.addProperty("milkKeepsFlowingTicks", milkKeepsFlowingTicks);
        object.addProperty("milkingsPerDaySmall", milkingsPerDaySmall);
        object.addProperty("milkingsPerDayLarge", milkingsPerDayLarge);
        object.addProperty("maleYield", maleYield);
        object.addProperty("femaleYield", femaleYield);
        object.addProperty("oldYieldFactor", oldYieldFactor);
        object.addProperty("yieldScaleExponent", yieldScaleExponent);
        object.addProperty("familiarityHungerLoss", familiarityHungerLoss);
        object.addProperty("familiarityMilkingCost", familiarityMilkingCost);
        object.addProperty("familiarityShearingCost", familiarityShearingCost);
        object.addProperty("wildFamiliarityCap", wildFamiliarityCap);
        object.addProperty("wildPetFamiliarityCap", wildPetFamiliarityCap);
        object.addProperty("refusalBelow", refusalBelow);
        object.addProperty("refusalChance", refusalChance);
        object.addProperty("vigourPerMating", vigourPerMating);
        object.addProperty("vigourPerEgg", vigourPerEgg);
        object.addProperty("hungryMatingHealth", hungryMatingHealth);
        object.addProperty("hungryEggHealth", hungryEggHealth);
        object.addProperty("matingRange", matingRange);
        object.addProperty("rivalFightChance", rivalFightChance);
        object.addProperty("roosterFightChance", roosterFightChance);
        object.addProperty("wildFightChance", wildFightChance);
        object.addProperty("fightStopRange", fightStopRange);
        object.addProperty("fightTruceTicks", fightTruceTicks);
        object.addProperty("feederRange", feederRange);
        object.addProperty("mangerFullDays", mangerFullDays);
        object.addProperty("feederFullDays", feederFullDays);
        object.addProperty("troughFullDays", troughFullDays);
        object.addProperty("birdFeederFullDays", birdFeederFullDays);
        object.addProperty("petBowlFullDays", petBowlFullDays);
        object.addProperty("escapeBelow", escapeBelow);
        object.addProperty("escapeChance", escapeChance);
        object.addProperty("sulkRange", sulkRange);
        return object;
    }

    private static double unit(JsonObject object, String name, double fallback) {
        return Jdk.clamp(number(object, name, fallback), 0.0, 1.0);
    }

    private static long milkTicks(JsonObject object, String name, long fallback) {
        return Jdk.clamp(Math.round(number(object, name, fallback)), 1L, MAX_MILK_TICKS);
    }

    private static int milkings(JsonObject object, String name, int fallback) {
        return (int) Jdk.clamp(Math.round(number(object, name, fallback)), 0L, MAX_MILKINGS);
    }

    private static double yieldFactor(JsonObject object, String name, double fallback) {
        return Jdk.clamp(number(object, name, fallback), 0.0, MAX_YIELD);
    }

    private static int range(JsonObject object, String name, int fallback) {
        return (int) Jdk.clamp(Math.round(number(object, name, fallback)), 1L, MAX_RANGE);
    }

    private static int ticks(JsonObject object, String name, int fallback) {
        return (int) Jdk.clamp(Math.round(number(object, name, fallback)), 1L, Integer.MAX_VALUE);
    }

    private static double number(JsonObject object, String name, double fallback) {
        JsonElement element = object.get(name);
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isNumber()) {
            return fallback;
        }
        double value = element.getAsDouble();
        return Double.isFinite(value) ? value : fallback;
    }

    public double familiarityGain() {
        return familiarityGain;
    }

    public double familiarityThreshold() {
        return familiarityThreshold;
    }

    public int growthFastTicks() {
        return growthFastTicks;
    }

    public int growthSlowTicks() {
        return growthSlowTicks;
    }

    public int growthWildTicks() {
        return growthWildTicks;
    }

    public double improveBaseChance() {
        return improveBaseChance;
    }

    public double improveNutritionChance() {
        return improveNutritionChance;
    }

    public double improveStep() {
        return improveStep;
    }

    public double inheritSpread() {
        return inheritSpread;
    }

    public double fertilityCostPerBirth() {
        return fertilityCostPerBirth;
    }

    public double fertilityRecoveryPerDay() {
        return fertilityRecoveryPerDay;
    }

    public double fertilityMinToConceive() {
        return fertilityMinToConceive;
    }

    public double oldFertilityFactor() {
        return oldFertilityFactor;
    }

    public double deathSpread() {
        return deathSpread;
    }

    public double foodHealFactor() {
        return foodHealFactor;
    }

    public double foodHealDefault() {
        return foodHealDefault;
    }

    public long lactationTicks() {
        return lactationTicks;
    }

    public long milkKeepsFlowingTicks() {
        return milkKeepsFlowingTicks;
    }

    public int milkingsPerDaySmall() {
        return milkingsPerDaySmall;
    }

    public int milkingsPerDayLarge() {
        return milkingsPerDayLarge;
    }

    public double maleYield() {
        return maleYield;
    }

    public double femaleYield() {
        return femaleYield;
    }

    public double oldYieldFactor() {
        return oldYieldFactor;
    }

    public double yieldScaleExponent() {
        return yieldScaleExponent;
    }

    public double familiarityHungerLoss() {
        return familiarityHungerLoss;
    }

    public double familiarityMilkingCost() {
        return familiarityMilkingCost;
    }

    public double familiarityShearingCost() {
        return familiarityShearingCost;
    }

    public double wildFamiliarityCap() {
        return wildFamiliarityCap;
    }

    public double wildPetFamiliarityCap() {
        return wildPetFamiliarityCap;
    }

    public double refusalBelow() {
        return refusalBelow;
    }

    public double refusalChance() {
        return refusalChance;
    }

    public double vigourPerMating() {
        return vigourPerMating;
    }

    public double vigourPerEgg() {
        return vigourPerEgg;
    }

    public double hungryMatingHealth() {
        return hungryMatingHealth;
    }

    public double hungryEggHealth() {
        return hungryEggHealth;
    }

    public int matingRange() {
        return matingRange;
    }

    public double rivalFightChance() {
        return rivalFightChance;
    }

    public double roosterFightChance() {
        return roosterFightChance;
    }

    public double wildFightChance() {
        return wildFightChance;
    }

    public int fightStopRange() {
        return fightStopRange;
    }

    public int fightTruceTicks() {
        return fightTruceTicks;
    }

    public int feederRange() {
        return feederRange;
    }

    public int mangerFullDays() {
        return mangerFullDays;
    }

    public int feederFullDays() {
        return feederFullDays;
    }

    public int troughFullDays() {
        return troughFullDays;
    }

    public int birdFeederFullDays() {
        return birdFeederFullDays;
    }

    public int petBowlFullDays() {
        return petBowlFullDays;
    }

    public double escapeBelow() {
        return escapeBelow;
    }

    public double escapeChance() {
        return escapeChance;
    }

    public int sulkRange() {
        return sulkRange;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Tuning)) {
            return false;
        }
        Tuning other = (Tuning) o;
        return Double.compare(familiarityGain, other.familiarityGain) == 0
                && Double.compare(familiarityThreshold, other.familiarityThreshold) == 0
                && growthFastTicks == other.growthFastTicks
                && growthSlowTicks == other.growthSlowTicks
                && growthWildTicks == other.growthWildTicks
                && Double.compare(improveBaseChance, other.improveBaseChance) == 0
                && Double.compare(improveNutritionChance, other.improveNutritionChance) == 0
                && Double.compare(improveStep, other.improveStep) == 0
                && Double.compare(inheritSpread, other.inheritSpread) == 0
                && Double.compare(fertilityCostPerBirth, other.fertilityCostPerBirth) == 0
                && Double.compare(fertilityRecoveryPerDay, other.fertilityRecoveryPerDay) == 0
                && Double.compare(fertilityMinToConceive, other.fertilityMinToConceive) == 0
                && Double.compare(oldFertilityFactor, other.oldFertilityFactor) == 0
                && Double.compare(deathSpread, other.deathSpread) == 0
                && Double.compare(foodHealFactor, other.foodHealFactor) == 0
                && Double.compare(foodHealDefault, other.foodHealDefault) == 0
                && lactationTicks == other.lactationTicks
                && milkKeepsFlowingTicks == other.milkKeepsFlowingTicks
                && milkingsPerDaySmall == other.milkingsPerDaySmall
                && milkingsPerDayLarge == other.milkingsPerDayLarge
                && Double.compare(maleYield, other.maleYield) == 0
                && Double.compare(femaleYield, other.femaleYield) == 0
                && Double.compare(oldYieldFactor, other.oldYieldFactor) == 0
                && Double.compare(yieldScaleExponent, other.yieldScaleExponent) == 0
                && Double.compare(familiarityHungerLoss, other.familiarityHungerLoss) == 0
                && Double.compare(familiarityMilkingCost, other.familiarityMilkingCost) == 0
                && Double.compare(familiarityShearingCost, other.familiarityShearingCost) == 0
                && Double.compare(wildFamiliarityCap, other.wildFamiliarityCap) == 0
                && Double.compare(wildPetFamiliarityCap, other.wildPetFamiliarityCap) == 0
                && Double.compare(refusalBelow, other.refusalBelow) == 0
                && Double.compare(refusalChance, other.refusalChance) == 0
                && Double.compare(vigourPerMating, other.vigourPerMating) == 0
                && Double.compare(vigourPerEgg, other.vigourPerEgg) == 0
                && Double.compare(hungryMatingHealth, other.hungryMatingHealth) == 0
                && Double.compare(hungryEggHealth, other.hungryEggHealth) == 0
                && matingRange == other.matingRange
                && Double.compare(rivalFightChance, other.rivalFightChance) == 0
                && Double.compare(roosterFightChance, other.roosterFightChance) == 0
                && Double.compare(wildFightChance, other.wildFightChance) == 0
                && fightStopRange == other.fightStopRange
                && fightTruceTicks == other.fightTruceTicks
                && feederRange == other.feederRange
                && mangerFullDays == other.mangerFullDays
                && feederFullDays == other.feederFullDays
                && troughFullDays == other.troughFullDays
                && birdFeederFullDays == other.birdFeederFullDays
                && petBowlFullDays == other.petBowlFullDays
                && Double.compare(escapeBelow, other.escapeBelow) == 0
                && Double.compare(escapeChance, other.escapeChance) == 0
                && sulkRange == other.sulkRange;
    }

    @Override
    public int hashCode() {
        return Objects.hash(familiarityGain, familiarityThreshold, growthFastTicks, growthSlowTicks, growthWildTicks, improveBaseChance, improveNutritionChance, improveStep, inheritSpread, fertilityCostPerBirth, fertilityRecoveryPerDay, fertilityMinToConceive, oldFertilityFactor, deathSpread, foodHealFactor, foodHealDefault, lactationTicks, milkKeepsFlowingTicks, milkingsPerDaySmall, milkingsPerDayLarge, maleYield, femaleYield, oldYieldFactor, yieldScaleExponent, familiarityHungerLoss, familiarityMilkingCost, familiarityShearingCost, wildFamiliarityCap, wildPetFamiliarityCap, refusalBelow, refusalChance, vigourPerMating, vigourPerEgg, hungryMatingHealth, hungryEggHealth, matingRange, rivalFightChance, roosterFightChance, wildFightChance, fightStopRange, fightTruceTicks, feederRange, mangerFullDays, feederFullDays, troughFullDays, birdFeederFullDays, petBowlFullDays, escapeBelow, escapeChance, sulkRange);
    }

    @Override
    public String toString() {
        return "Tuning[familiarityGain=" + familiarityGain + ", familiarityThreshold=" + familiarityThreshold + ", growthFastTicks=" + growthFastTicks + ", growthSlowTicks=" + growthSlowTicks + ", growthWildTicks=" + growthWildTicks + ", improveBaseChance=" + improveBaseChance + ", improveNutritionChance=" + improveNutritionChance + ", improveStep=" + improveStep + ", inheritSpread=" + inheritSpread + ", fertilityCostPerBirth=" + fertilityCostPerBirth + ", fertilityRecoveryPerDay=" + fertilityRecoveryPerDay + ", fertilityMinToConceive=" + fertilityMinToConceive + ", oldFertilityFactor=" + oldFertilityFactor + ", deathSpread=" + deathSpread + ", foodHealFactor=" + foodHealFactor + ", foodHealDefault=" + foodHealDefault + ", lactationTicks=" + lactationTicks + ", milkKeepsFlowingTicks=" + milkKeepsFlowingTicks + ", milkingsPerDaySmall=" + milkingsPerDaySmall + ", milkingsPerDayLarge=" + milkingsPerDayLarge + ", maleYield=" + maleYield + ", femaleYield=" + femaleYield + ", oldYieldFactor=" + oldYieldFactor + ", yieldScaleExponent=" + yieldScaleExponent + ", familiarityHungerLoss=" + familiarityHungerLoss + ", familiarityMilkingCost=" + familiarityMilkingCost + ", familiarityShearingCost=" + familiarityShearingCost + ", wildFamiliarityCap=" + wildFamiliarityCap + ", wildPetFamiliarityCap=" + wildPetFamiliarityCap + ", refusalBelow=" + refusalBelow + ", refusalChance=" + refusalChance + ", vigourPerMating=" + vigourPerMating + ", vigourPerEgg=" + vigourPerEgg + ", hungryMatingHealth=" + hungryMatingHealth + ", hungryEggHealth=" + hungryEggHealth + ", matingRange=" + matingRange + ", rivalFightChance=" + rivalFightChance + ", roosterFightChance=" + roosterFightChance + ", wildFightChance=" + wildFightChance + ", fightStopRange=" + fightStopRange + ", fightTruceTicks=" + fightTruceTicks + ", feederRange=" + feederRange + ", mangerFullDays=" + mangerFullDays + ", feederFullDays=" + feederFullDays + ", troughFullDays=" + troughFullDays + ", birdFeederFullDays=" + birdFeederFullDays + ", petBowlFullDays=" + petBowlFullDays + ", escapeBelow=" + escapeBelow + ", escapeChance=" + escapeChance + ", sulkRange=" + sulkRange + "]";
    }
}
