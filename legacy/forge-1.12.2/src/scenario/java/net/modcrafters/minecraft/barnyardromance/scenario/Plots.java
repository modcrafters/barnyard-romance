package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;

// Fenced plots around the world spawn, in the spawn chunks a dedicated server keeps loaded, one per scenario. A plot is
// built fresh before its scenario and emptied after, so the 64 plots are reused as the run goes on.
final class Plots {
    private static final int GRID = 8;
    private static final int CELL = 24;
    private static final int HEADROOM = 12;

    private final WorldServer world;
    private final BlockPos spawn;
    private final int ground;

    Plots(WorldServer world) {
        this.world = world;
        this.spawn = world.getSpawnPoint();
        // The first air block above the superflat ground.
        this.ground = world.getHeight(spawn.getX(), spawn.getZ());
    }

    // The plot's floor corner inside the fence: (0, 0, 0) for its scenario.
    BlockPos origin(int index) {
        int cell = index % (GRID * GRID);
        int half = GRID * CELL / 2;
        return new BlockPos(spawn.getX() - half + (cell % GRID) * CELL, ground, spawn.getZ() - half + (cell / GRID) * CELL);
    }

    void build(BlockPos origin, int size) {
        IBlockState grass = Blocks.GRASS.getDefaultState();
        IBlockState air = Blocks.AIR.getDefaultState();
        IBlockState fence = Blocks.OAK_FENCE.getDefaultState();
        for (int x = -1; x <= size; x++) {
            for (int z = -1; z <= size; z++) {
                world.setBlockState(origin.add(x, -1, z), grass);
                boolean edge = x == -1 || z == -1 || x == size || z == size;
                for (int y = 0; y < HEADROOM; y++) {
                    world.setBlockState(origin.add(x, y, z), edge && y == 0 ? fence : air);
                }
            }
        }
    }

    // Removes anything the world made before the run, across every plot.
    void clearAll() {
        int half = GRID * CELL / 2 + CELL;
        AxisAlignedBB box = new AxisAlignedBB(spawn.add(-half, -ground, -half), spawn.add(half, 256 - spawn.getY(), half));
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class, box)) {
            if (!(entity instanceof EntityPlayer)) {
                entity.setDead();
            }
        }
    }

    // Block entities go first, quietly, so a nesting box left from the last scenario neither drops its eggs nor lets its
    // hen out into the next one.
    void clear(BlockPos origin, int size) {
        for (BlockPos at : BlockPos.getAllInBox(origin.add(-1, -1, -1), origin.add(size, HEADROOM, size))) {
            if (world.getTileEntity(at) != null) {
                world.removeTileEntity(at);
                world.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
            }
        }
        AxisAlignedBB box = new AxisAlignedBB(origin.add(-2, -1, -2), origin.add(size + 2, HEADROOM, size + 2));
        for (Entity entity : world.getEntitiesWithinAABB(Entity.class, box)) {
            if (entity instanceof EntityPlayer) {
                // Its scenario is over and real ones have logged out, so this is a fake one left in the world's chunks, as
                // riding something leaves it. The world never ticks it, so only this takes it out.
                world.removeEntityDangerously(entity);
            } else {
                entity.setDead();
            }
        }
    }
}
