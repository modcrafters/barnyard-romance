package net.modcrafters.minecraft.hearthlib.season;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

import java.util.Optional;

// One seasons mod's answer to "which part of the year is it here?". Empty where that mod says there's no season: a
// tropical biome, or a dimension it leaves alone.
public interface ISeasonsProvider {
    String name();

    Optional<SubSeason> subSeasonAt(Level level, BlockPos pos);
}
