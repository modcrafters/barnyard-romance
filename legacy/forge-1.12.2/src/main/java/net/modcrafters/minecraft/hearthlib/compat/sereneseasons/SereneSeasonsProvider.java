package net.modcrafters.minecraft.hearthlib.compat.sereneseasons;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.modcrafters.minecraft.hearthlib.season.ISeasonsProvider;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.config.BiomeConfig;
import sereneseasons.config.SeasonsConfig;

import java.util.Optional;

// Serene Seasons' year on 1.12.2 (1.2.18), as on the newer versions. A dimension it isn't set to (its Whitelisted
// Dimensions) and a tropical biome, which has wet and dry seasons instead, have no season.
public final class SereneSeasonsProvider implements ISeasonsProvider {
    @Override
    public String name() {
        return "Serene Seasons";
    }

    @Override
    public Optional<SubSeason> subSeasonAt(World world, BlockPos pos) {
        if (!SeasonsConfig.isDimensionWhitelisted(world.provider.getDimension()) || BiomeConfig.usesTropicalSeasons(world.getBiome(pos))) {
            return Optional.empty();
        }
        // The two enums name the same twelve sub-seasons.
        return Optional.of(SubSeason.valueOf(SeasonHelper.getSeasonState(world).getSubSeason().name()));
    }
}
