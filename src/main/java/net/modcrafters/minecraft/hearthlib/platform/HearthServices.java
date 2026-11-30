package net.modcrafters.minecraft.hearthlib.platform;

import net.modcrafters.minecraft.hearthlib.HearthLib;

import java.util.ServiceLoader;

// The loader's own implementations, found through META-INF/services in each loader's jar.
public final class HearthServices {
    public static final IPlatformHelper PLATFORM = load(IPlatformHelper.class);
    public static final NetworkService NETWORK = load(NetworkService.class);

    private HearthServices() {
    }

    public static <T> T load(Class<T> clazz) {
        T loadedService = ServiceLoader.load(clazz, HearthServices.class.getClassLoader())
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Failed to load service for " + clazz.getName()));
        HearthLib.LOG.debug("Loaded {} for service {}", loadedService, clazz);
        return loadedService;
    }
}
