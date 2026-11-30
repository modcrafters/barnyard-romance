package net.modcrafters.minecraft.barnyardromance.compat.meadow;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.core.FeatureRegistrar;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkEntry;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults.Birth;

import java.util.List;

// Let's Do Meadow's water buffalo and wooly cow are matched by id, so this does nothing without the mod. Both are cattle:
// they give milk, the males fight, and they eat from a manger. The mod's wooden bucket milks by the barnyard's rules
// instead of its own unlimited milking, because the animal's interact hook answers the bucket first; the wooly cow's milk
// depends on its variant (WoolyCowMilk). The wooden bucket milks vanilla's cows, goats and sheep and Friends&Foes'
// moobloom too, after their own iron bucket.
public final class MeadowCompat implements AnimalModCompat {
    public static final String WATER_BUFFALO = "meadow:water_buffalo";
    public static final String WOOLY_COW = "meadow:wooly_cow";
    private static final String BUCKET = "minecraft:bucket";
    private static final MilkEntry WOODEN_COW_MILK = new MilkEntry(WoolyCowMilk.WOODEN_BUCKET, "meadow:wooden_milk_bucket", null);

    @Override
    public String name() {
        return "meadow";
    }

    @Override
    public String modId() {
        return "meadow";
    }

    @Override
    public List<SpeciesDefaults> species() {
        return List.of(
                SpeciesDefaults.of(WATER_BUFFALO).born(Birth.CATTLE).fighter().onLadder("water_buffalo").milked(
                        new MilkEntry(BUCKET, "minecraft:milk_bucket", null),
                        new MilkEntry(WoolyCowMilk.WOODEN_BUCKET, "meadow:wooden_buffalo_milk_bucket", null)),
                // Milked with the wooden bucket and with pails, never the iron bucket. What it gives depends on its variant
                // (WoolyCowMilk); these results are the fallback.
                SpeciesDefaults.of(WOOLY_COW).born(Birth.CATTLE).fighter().onLadder("wooly_cow").milked(
                        WOODEN_COW_MILK,
                        new MilkEntry(WoolyCowMilk.PAILS, "minecraft:milk_bucket", null))
        );
    }

    @Override
    public void extras(FeatureRegistrar registrar) {
        registrar.milkResult(WOOLY_COW, new WoolyCowMilk());
        registrar.extraMilk("minecraft:cow", WOODEN_COW_MILK);
        registrar.extraMilk("minecraft:mooshroom", WOODEN_COW_MILK);
        registrar.extraMilk("friendsandfoes:moobloom", WOODEN_COW_MILK);
        registrar.extraMilk("minecraft:goat", new MilkEntry(WoolyCowMilk.WOODEN_BUCKET, "meadow:wooden_goat_milk_bucket", null));
        registrar.extraMilk("minecraft:sheep", new MilkEntry(WoolyCowMilk.WOODEN_BUCKET, "meadow:wooden_sheep_milk_bucket", null));
    }
}
