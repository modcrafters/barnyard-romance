package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.EntityAgeable;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.TraitSetup;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import org.jspecify.annotations.Nullable;

import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

// A baby from vanilla breeding (pregnancy turned off, or a pair the mod leaves be) still remembers its parents. Births
// through a pregnancy set their own lineage, so a baby whose parents are already known is left alone. The breeder earns
// the pregnancy and birth advancements at once; vanilla already counted the pair for Two by Two.
public final class VanillaBirth {
    private VanillaBirth() {
    }

    // Called before the baby joins the world, so its traits are made now, the way joining would make them.
    public static void born(EntityAnimal parent, EntityAnimal partner, @Nullable EntityAgeable baby) {
        if (!(baby instanceof EntityAnimal) || parent.world.isRemote) {
            return;
        }
        EntityAnimal child = (EntityAnimal) baby;
        EntityAnimal mother;
        EntityAnimal father;
        try {
            TraitSetup.rememberAndApply(child, true);
            Optional<AnimalTraits> traits = AnimalStore.get(child);
            if (!traits.isPresent() || !traits.get().lineage().equals(Lineage.UNKNOWN)) {
                return;
            }
            mother = female(partner) && !female(parent) ? partner : parent;
            father = mother == parent ? partner : parent;
            AnimalStore.set(child, traits.get().withLineage(new Lineage(mother.getUniqueID(), father.getUniqueID())));
            // Vanilla may not have put the baby beside its parents, or made it a baby, yet.
            SeasonChill.born(child, new BlockPos(parent), true);
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to record a {} birth's parents", Species.id(parent), exception);
            return;
        }
        UUID breeder = BarnyardAdvancements.breeder(mother, father);
        BarnyardAdvancements.conceived(mother, breeder);
        BarnyardAdvancements.born(mother, Collections.singletonList(child), breeder);
    }

    private static boolean female(EntityAnimal animal) {
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        return traits.isPresent() && traits.get().sex() == Sex.FEMALE;
    }
}
