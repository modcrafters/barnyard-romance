package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Finding nesting boxes near a hen, and remembering which hens are sitting in one, as on the newer versions. Boxes are
// found by looking through the loaded chunks in range when an egg is due, so nothing has to be kept in step with boxes
// being placed, broken, loaded or unloaded.
public final class NestingBoxes {
    // Hens that left the world to sit in a box: they haven't died, whatever their removal says.
    private static final Set<UUID> IN_NEST = ServerScoped.track(new HashSet<>());

    private NestingBoxes() {
    }

    // Loaded boxes within range of the centre, nearest first.
    public static List<NestingBoxTile> nearby(World world, BlockPos center, int range) {
        List<NestingBoxTile> found = new ArrayList<>();
        long rangeSqr = (long) range * range;
        for (int chunkX = (center.getX() - range) >> 4; chunkX <= (center.getX() + range) >> 4; chunkX++) {
            for (int chunkZ = (center.getZ() - range) >> 4; chunkZ <= (center.getZ() + range) >> 4; chunkZ++) {
                Chunk chunk = world.getChunkProvider().getLoadedChunk(chunkX, chunkZ);
                if (chunk == null) {
                    continue;
                }
                for (TileEntity entity : chunk.getTileEntityMap().values()) {
                    if (entity instanceof NestingBoxTile && !entity.isInvalid() && entity.getPos().distanceSq(center) <= rangeSqr) {
                        found.add((NestingBoxTile) entity);
                    }
                }
            }
        }
        found.sort(Comparator.comparingDouble(box -> box.getPos().distanceSq(center)));
        return found;
    }

    public static boolean inNest(UUID hen) {
        return IN_NEST.contains(hen);
    }

    static void entered(UUID hen) {
        IN_NEST.add(hen);
    }

    static void left(UUID hen) {
        IN_NEST.remove(hen);
    }
}
