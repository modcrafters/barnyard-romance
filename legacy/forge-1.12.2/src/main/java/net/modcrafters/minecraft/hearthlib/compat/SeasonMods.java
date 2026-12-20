package net.modcrafters.minecraft.hearthlib.compat;

import net.minecraftforge.fml.common.Loader;
import net.modcrafters.minecraft.hearthlib.compat.sereneseasons.SereneSeasonsProvider;
import net.modcrafters.minecraft.hearthlib.season.Seasons;

// The supported seasons mods, as on the newer versions: on 1.12.2, Serene Seasons. Its provider's class is loaded only
// once the mod is.
public final class SeasonMods {
    public static final String SERENE_SEASONS = "sereneseasons";

    private SeasonMods() {
    }

    public static void install() {
        if (Loader.isModLoaded(SERENE_SEASONS)) {
            Seasons.install(new SereneSeasonsProvider());
        }
    }
}
