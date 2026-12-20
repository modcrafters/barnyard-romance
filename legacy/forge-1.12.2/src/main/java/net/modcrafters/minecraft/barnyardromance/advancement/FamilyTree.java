package net.modcrafters.minecraft.barnyardromance.advancement;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdLedger;

import org.jspecify.annotations.Nullable;

import java.util.UUID;

// Whether a baby is the third generation of a line: its mother or father has a known parent of its own. A parent that
// isn't loaded is looked up in the herd books; one in neither counts as unknown.
final class FamilyTree {
    private FamilyTree() {
    }

    static boolean third(World world, Lineage baby) {
        return world instanceof WorldServer && (hasParent((WorldServer) world, baby.mother()) || hasParent((WorldServer) world, baby.father()));
    }

    private static boolean hasParent(WorldServer world, @Nullable UUID animal) {
        if (animal == null) {
            return false;
        }
        Entity loaded = world.getEntityFromUuid(animal);
        if (loaded instanceof EntityAnimal) {
            Lineage lineage = AnimalStore.get((EntityAnimal) loaded).map(AnimalTraits::lineage).orElse(Lineage.UNKNOWN);
            return lineage.mother() != null || lineage.father() != null;
        }
        HerdLedger.Node node = HerdBookData.get(world).ledger().node(animal);
        return node != null && (node.mother() != null || node.father() != null);
    }
}
