package net.modcrafters.minecraft.barnyardromance.core.registry;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTab;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.FeaturesRepository;

import java.util.function.Consumer;
import java.util.function.Supplier;

// Everything the mod adds to Minecraft's registries, for both loaders: Fabric walks it once at start-up, NeoForge
// from each RegisterEvent, keeping the entries for the registry being filled. The values are suppliers, so nothing
// is built before its registry is open. Each feature's own content follows, in feature registration order.
public final class BarnyardRegistrations {
    // Where each loader puts an entry.
    public interface Sink {
        <T> void register(ResourceKey<? extends Registry<T>> registry, Identifier id, Supplier<? extends T> value);
    }

    private BarnyardRegistrations() {
    }

    // The tab comes from the loader, which has the builder and can fill it (see BarnyardTab).
    public static void registerAll(Sink sink, Supplier<CreativeModeTab> tab) {
        sink.register(Registries.CREATIVE_MODE_TAB, BarnyardTab.ID.identifier(), tab);
        sink.register(Registries.PARTICLE_TYPE, id("pregnancy_heart"), () -> BarnyardParticles.PREGNANCY_HEART);
        sink.register(Registries.PARTICLE_TYPE, id("old_heart"), () -> BarnyardParticles.OLD_HEART);
        sink.register(Registries.PARTICLE_TYPE, id("frozen_heart"), () -> BarnyardParticles.FROZEN_HEART);
        sink.register(Registries.PARTICLE_TYPE, id("golden_heart"), () -> BarnyardParticles.GOLDEN_HEART);
        for (Consumer<Sink> content : FeaturesRepository.features().content()) {
            content.accept(sink);
        }
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Constants.MOD_ID, path);
    }
}
