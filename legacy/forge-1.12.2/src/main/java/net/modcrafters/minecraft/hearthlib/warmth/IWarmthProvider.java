package net.modcrafters.minecraft.hearthlib.warmth;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

// Whether a spot is warm enough to shelter an animal from the cold.
public interface IWarmthProvider {
    boolean isWarm(World world, BlockPos pos);
}
