package net.modcrafters.minecraft.hearthlib.warmth;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

// Whether a spot is warm enough to shelter an animal from the cold.
public interface IWarmthProvider {
    boolean isWarm(Level level, BlockPos pos);
}
