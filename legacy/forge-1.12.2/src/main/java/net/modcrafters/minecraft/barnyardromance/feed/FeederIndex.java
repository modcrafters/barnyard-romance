package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

// The feeding blocks loaded now and the herds they hold, so an animal can tell whether a block is about to settle its
// missed days for it (see FamiliarityCare.settle), as the newer versions' FeederIndex. It's kept in memory only: blocks
// add themselves as they load and take themselves out as they unload or break.
public final class FeederIndex {
    private static final Map<Place, FeederTile> LOADED = new HashMap<>();
    // The herd each block was indexed with, so it can be taken out again exactly.
    private static final Map<Place, List<UUID>> INDEXED = new HashMap<>();
    private static final Map<UUID, Set<Place>> FEEDERS = new HashMap<>();

    // When the server stops: its blocks are never taken out one by one, and would hold on to the whole world.
    static {
        ServerScoped.onStop(FeederIndex::clear);
    }

    private FeederIndex() {
    }

    // Adds the block with its herd as it is now, in place of what was there before.
    static synchronized void add(FeederTile feeder) {
        Place place = Place.of(feeder);
        drop(place);
        List<UUID> herd = Collections.unmodifiableList(new ArrayList<>(feeder.herd()));
        LOADED.put(place, feeder);
        INDEXED.put(place, herd);
        for (UUID id : herd) {
            FEEDERS.computeIfAbsent(id, key -> new HashSet<>()).add(place);
        }
    }

    // Only this block: a block that has since taken its place stays.
    static synchronized void remove(FeederTile feeder) {
        if (feeder.getWorld() == null) {
            return;
        }
        Place place = Place.of(feeder);
        if (LOADED.get(place) == feeder) {
            drop(place);
        }
    }

    private static synchronized void clear() {
        LOADED.clear();
        INDEXED.clear();
        FEEDERS.clear();
    }

    // Whether any loaded block holds this animal in its herd.
    public static synchronized boolean held(UUID id) {
        Set<Place> feeders = FEEDERS.get(id);
        return feeders != null && !feeders.isEmpty();
    }

    // A block that holds this animal, is running and hasn't settled the days before today yet is about to do it.
    public static synchronized boolean waiting(EntityAnimal animal, long today) {
        Set<Place> feeders = FEEDERS.get(animal.getUniqueID());
        if (feeders == null) {
            return false;
        }
        for (Place place : feeders) {
            FeederTile feeder = LOADED.get(place);
            if (feeder != null && feeder.running(animal) && feeder.settledDay() < today) {
                return true;
            }
        }
        return false;
    }

    // Whether a running block holds this animal. One that is loaded but not running (at the edge of the loaded area, or
    // waiting for the chunks around it to load) may never get to the animal, so it doesn't count.
    public static synchronized boolean heldByRunning(EntityAnimal animal) {
        Set<Place> feeders = FEEDERS.get(animal.getUniqueID());
        if (feeders == null) {
            return false;
        }
        for (Place place : feeders) {
            FeederTile feeder = LOADED.get(place);
            if (feeder != null && feeder.running(animal)) {
                return true;
            }
        }
        return false;
    }

    private static void drop(Place place) {
        LOADED.remove(place);
        List<UUID> herd = INDEXED.remove(place);
        if (herd == null) {
            return;
        }
        for (UUID id : herd) {
            Set<Place> feeders = FEEDERS.get(id);
            if (feeders != null) {
                feeders.remove(place);
                if (feeders.isEmpty()) {
                    FEEDERS.remove(id);
                }
            }
        }
    }

    // A block's place: its dimension and position.
    private static final class Place {
        final int dimension;
        final BlockPos pos;

        Place(int dimension, BlockPos pos) {
            this.dimension = dimension;
            this.pos = pos.toImmutable();
        }

        static Place of(FeederTile feeder) {
            return new Place(feeder.getWorld().provider.getDimension(), feeder.getPos());
        }

        @Override
        public boolean equals(Object o) {
            if (!(o instanceof Place)) {
                return false;
            }
            Place other = (Place) o;
            return dimension == other.dimension && pos.equals(other.pos);
        }

        @Override
        public int hashCode() {
            return Objects.hash(dimension, pos);
        }
    }
}
