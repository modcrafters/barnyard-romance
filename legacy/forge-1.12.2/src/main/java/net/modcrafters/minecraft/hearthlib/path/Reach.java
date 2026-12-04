package net.modcrafters.minecraft.hearthlib.path;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLiving;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.pathfinding.WalkNodeProcessor;
import net.minecraft.util.math.BlockPos;

import java.util.Comparator;
import java.util.PriorityQueue;

// Whether one mob can walk to another: within range, and with a way that really gets there, so a fence or a wall
// between pens keeps them apart. It's a search, so it's only asked now and then, never every tick.
//
// 1.12.2's own path search gives up after 200 steps, so a path to anything ten or so blocks off stops short of it, and
// a mob gets there by searching again as it goes. Here the search walks by the same rules (vanilla's ground node
// processor, as a mob's ground navigation sets it up) but keeps going for longer, heading for her first; boxed in, it
// runs out of places to go long before that.
public final class Reach {
    private static final int MAX_NODES = 2_048;
    private static final int MAX_OPTIONS = 32;

    private Reach() {
    }

    public static boolean canWalk(EntityLiving from, Entity to, int range) {
        if (from.getDistanceSq(to) > (double) range * range) {
            return false;
        }
        WalkNodeProcessor nodes = new WalkNodeProcessor();
        nodes.setCanEnterDoors(true);
        nodes.init(from.world, from);
        try {
            PathPoint start = nodes.getStart();
            PathPoint target = nodes.getPathPointToCoords(to.posX, to.getEntityBoundingBox().minY, to.posZ);
            BlockPos goal = new BlockPos(to);
            PriorityQueue<PathPoint> open = new PriorityQueue<>(Comparator.comparingDouble(point -> point.distanceManhattan(target)));
            PathPoint[] options = new PathPoint[MAX_OPTIONS];
            start.visited = true;
            open.add(start);
            for (int searched = 0; !open.isEmpty() && searched < MAX_NODES; searched++) {
                PathPoint point = open.poll();
                if (beside(point, goal)) {
                    return true;
                }
                int count = nodes.findPathOptions(options, point, target, range);
                for (int i = 0; i < count; i++) {
                    options[i].visited = true;
                    open.add(options[i]);
                }
            }
            return false;
        } finally {
            nodes.postProcess();
        }
    }

    // At her or right beside her. A fence keeps the male at least two blocks off, so it still keeps him out.
    private static boolean beside(PathPoint point, BlockPos target) {
        return Math.abs(point.x - target.getX()) <= 1 && Math.abs(point.z - target.getZ()) <= 1 && Math.abs(point.y - target.getY()) <= 1;
    }
}
