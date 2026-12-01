package net.modcrafters.minecraft.hearthlib.compat.sereneseasons;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.modcrafters.minecraft.hearthlib.season.ISeasonsProvider;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import sereneseasons.api.season.Season;
import sereneseasons.api.season.SeasonHelper;
import sereneseasons.init.ModConfig;

import java.util.Optional;

// Serene Seasons' year. A dimension it isn't set to (its whitelistedDimensions) and a tropical biome, which has wet and
// dry seasons instead, have no season. Loaded only once SeasonMods has seen the mod.
public final class SereneSeasonsProvider implements ISeasonsProvider {
    public static final String MOD_ID = "sereneseasons";

    @Override
    public String name() {
        return "Serene Seasons";
    }

    @Override
    public Optional<SubSeason> subSeasonAt(Level level, BlockPos pos) {
        if (!ModConfig.seasons.isDimensionWhitelisted(level.dimension()) || SeasonHelper.usesTropicalSeasons(level.getBiome(pos))) {
            return Optional.empty();
        }
        return Optional.of(map(SeasonHelper.getSeasonState(level).getSubSeason()));
    }

    // The two enums name the same twelve sub-seasons.
    public static SubSeason map(Season.SubSeason season) {
        return SubSeason.valueOf(season.name());
    }
}
