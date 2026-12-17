package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.hearthlib.path.Reach;
import net.modcrafters.minecraft.hearthlib.path.Walk;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Finding a feeding block's herd (FeederHerd) again, as the newer versions' HerdRefresh: one path search for each animal
// in reach, so it's only done now and then. Animals that join are marked as in a herd, and those that leave every
// loaded herd as not.
final class HerdRefresh {
    private HerdRefresh() {
    }

    static void refresh(FeederTile feeder) {
        World world = feeder.getWorld();
        List<UUID> before = new ArrayList<>(feeder.herd());
        feeder.setHerd(find(world, feeder.getPos(), feeder.kind(), new HashSet<>(before)));
        for (UUID id : feeder.herd()) {
            mark(world, id, true);
        }
        for (UUID id : before) {
            if (!feeder.herdHolds(id) && !FeederIndex.held(id)) {
                mark(world, id, false);
            }
        }
    }

    // The animals that eat here now, nearest first: of this block's kind and an enabled species, past nursing,
    // familiar, within reach, and able to walk here, so a fence keeps the next pen's animals out. When the search says
    // nothing (see Walk), a member stays, and a newcomer joins only if it's close to the block already: a fence between
    // pens stops a search partway, which says no.
    static List<UUID> find(World world, BlockPos pos, FeederKind kind, Set<UUID> members) {
        int range = BarnyardConfig.current().tuning().feederRange();
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.5;
        double z = pos.getZ() + 0.5;
        List<EntityAnimal> near = new ArrayList<>(world.getEntitiesWithinAABB(EntityAnimal.class, new AxisAlignedBB(pos).grow(range),
                animal -> animal != null && eats(animal, kind)));
        near.sort(Comparator.comparingDouble(animal -> animal.getDistanceSq(x, y, z)));
        List<UUID> found = new ArrayList<>();
        for (EntityAnimal animal : near) {
            Walk walk = Reach.walkTo(animal, pos, range);
            if (walk == Walk.YES || walk == Walk.UNKNOWN
                    && (members.contains(animal.getUniqueID()) || EatAtFeederTask.within(animal, pos, FeederRules.CLOSE_ENOUGH))) {
                found.add(animal.getUniqueID());
            }
        }
        return found;
    }

    // Everything but the walk, which takes a path search and so is asked last.
    static boolean eats(EntityAnimal animal, FeederKind kind) {
        if (!animal.isEntityAlive() || animal.isChild() || FeederKind.of(animal).orElse(null) != kind) {
            return false;
        }
        return Tracked.traits(animal).map(traits -> Familiarity.ready(traits.get(CARE).familiarity())).orElse(false);
    }

    private static void mark(World world, UUID id, boolean inHerd) {
        Entity entity = world instanceof WorldServer ? ((WorldServer) world).getEntityFromUuid(id) : null;
        if (!(entity instanceof EntityAnimal)) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) entity;
        AnimalStore.get(animal).ifPresent(traits -> {
            if (traits.get(CARE).upkeep().inHerd() != inHerd) {
                AnimalStore.set(animal, FamiliarityCare.withInHerd(traits, inHerd));
            }
        });
    }
}
