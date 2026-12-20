package net.modcrafters.minecraft.hearthlib.season;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import java.util.Optional;

// One seasons mod's answer to "which part of the year is it here?", as on the newer versions. Empty where that mod says
// there's no season: a tropical biome, or a dimension it leaves alone.
public interface ISeasonsProvider {
    String name();

    Optional<SubSeason> subSeasonAt(World world, BlockPos pos);
}
