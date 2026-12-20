package net.modcrafters.minecraft.hearthlib.compat;

import net.modcrafters.minecraft.hearthlib.compat.sereneseasons.SereneSeasonsProvider;
import net.modcrafters.minecraft.hearthlib.platform.IPlatformHelper;
import net.modcrafters.minecraft.hearthlib.season.ISeasonsProvider;
import net.modcrafters.minecraft.hearthlib.season.Seasons;

import java.util.List;
import java.util.function.Supplier;

// Every supported seasons mod, in order of preference: the first one loaded answers Seasons. Adding a mod is a new
// compat.<modname> provider and a line here. A provider class is only loaded once its mod is: each is made in a lambda,
// not a constructor reference, which would load the class (and fail on the mod's missing classes) when the list is built.
public final class SeasonMods {
    private record Entry(String modId, Supplier<ISeasonsProvider> provider) {
    }

    private static final List<Entry> ALL = List.of(
            new Entry(SereneSeasonsProvider.MOD_ID, () -> new SereneSeasonsProvider())
    );

    private SeasonMods() {
    }

    public static void install(IPlatformHelper platform) {
        for (Entry entry : ALL) {
            if (platform.isModLoaded(entry.modId())) {
                Seasons.install(entry.provider().get());
            }
        }
    }
}
