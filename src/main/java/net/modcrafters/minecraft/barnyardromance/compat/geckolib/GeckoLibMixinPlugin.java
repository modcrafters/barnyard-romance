package net.modcrafters.minecraft.barnyardromance.compat.geckolib;

import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;

import java.util.Map;
import java.util.Set;

// GeckoLib's mixins, which only the 1.20.1 build has: there GeckoLib animals' leads and upside-down flip match their
// drawn size. Its renderer is client code, so they're listed only on a client with GeckoLib.
public final class GeckoLibMixinPlugin extends ProbedMixinPlugin {
    @Override
    protected Map<String, String> probes() {
        //? if <1.20.5 {
        /*String renderer = "software/bernie/geckolib/renderer/GeoEntityRenderer.class";
        return Map.of("LeashMixin", renderer, "UpsideDownMixin", renderer);
        *///?} else
        return Map.of();
    }

    @Override
    protected Set<String> clientOnly() {
        return Set.of("LeashMixin", "UpsideDownMixin");
    }
}
