package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.ProjectileImpactEvent;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.breeding.ScaleRoll;
import net.modcrafters.minecraft.barnyardromance.breeding.SexRoll;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;

import java.util.Optional;
import java.util.Random;

// Thrown eggs, as on the newer versions. A plain egg never hatches while chickens lay by the mod's rules; a fertilized
// one sometimes does, but it was out in the weather, so the chick is small, light and has no known parents.
public final class ThrownEggs {
    private static final double TAINTED_WEIGHT = 0.25;
    // The middle of the S and M size bands.
    private static final double SMALL = 0.125;
    private static final double MEDIUM = 0.375;

    private ThrownEggs() {
    }

    // Vanilla's thrown egg rolls its own chicks in onImpact, so while chickens lay by the mod's rules the impact is
    // cancelled and done here without them. Other mods' eggs, and the mod's own, are left to their own impact.
    public static void impact(ProjectileImpactEvent.Throwable event) {
        EntityThrowable thrown = event.getThrowable();
        if (thrown.getClass() != EntityEgg.class || thrown.world.isRemote || !BarnyardConfig.current().eggsFor("minecraft:chicken").enabled()) {
            return;
        }
        event.setCanceled(true);
        RayTraceResult hit = event.getRayTraceResult();
        if (hit.entityHit != null) {
            hit.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(thrown, thrown.getThrower()), 0.0F);
        }
        thrown.world.setEntityState(thrown, (byte) 3);
        thrown.setDead();
    }

    public static void land(World world, double x, double y, double z, ItemStack thrown, Random random) {
        EggData data = EggStacks.data(thrown);
        WildEgg wild = EggStacks.wild(thrown);
        String species = data != null ? data.species() : wild != null ? wild.species() : null;
        if (species == null) {
            return;
        }
        try {
            double chance = BarnyardConfig.current().eggsFor(species).thrownHatchChance()
                    * SeasonFactors.thrownHatchFactor(world, new BlockPos(x, y, z), species);
            if (random.nextDouble() < chance) {
                Lineage parents = data == null ? null : new Lineage(data.mother(), data.father());
                Optional<EntityAnimal> chick;
                if (data != null) {
                    SizeSettings size = SizeRanges.orCurrent(data.sizeRange(), data.species());
                    chick = hatchTainted(world, x, y, z, species, SizeClasses.of(Sex.FEMALE, data.motherScale(), size),
                            SizeClasses.of(Sex.MALE, data.fatherScale(), size), random);
                } else {
                    // A wild egg's parents are unknown, so its chick is sized as if both were average.
                    chick = hatchTainted(world, x, y, z, species, SizeClass.M, SizeClass.M, random);
                }
                // Its chick forgets its parents, but the egg knew them, so it counts as bred.
                chick.ifPresent(hatched -> BarnyardAdvancements.hatched(world, hatched, parents));
            }
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to hatch a thrown {} egg", species, exception);
        }
    }

    static Optional<EntityAnimal> hatchTainted(World world, double x, double y, double z, String species, SizeClass mother,
                                               SizeClass father, Random random) {
        Optional<EntityAnimal> created = Hatching.create(world, species);
        if (!created.isPresent()) {
            return Optional.empty();
        }
        EntityAnimal chick = created.get();
        BarnyardConfig config = BarnyardConfig.current();
        SizeSettings size = config.sizeFor(species);
        Sex sex = SexRoll.roll(random.nextDouble(), config.femaleRatio());
        SizeClass chickSize = EggRules.thrownChickSize(mother, father, random.nextDouble());
        int growth = Growth.wild();
        AnimalStore.set(chick, AnimalTraits.of(sex, ScaleRoll.fromPercent(sex, size, chickSize == SizeClass.M ? MEDIUM : SMALL))
                .withGrowthTicks(growth)
                .withWeight(TAINTED_WEIGHT)
                .withBornTick(world.getTotalWorldTime())
                .withSizeRange(size));
        Hatching.place(chick, growth, x, y, z);
        world.spawnEntity(chick);
        SeasonChill.born(chick, new BlockPos(chick), chick.isChild());
        return Optional.of(chick);
    }
}
