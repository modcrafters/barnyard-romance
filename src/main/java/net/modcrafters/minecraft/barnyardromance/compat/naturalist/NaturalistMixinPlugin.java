package net.modcrafters.minecraft.barnyardromance.compat.naturalist;

import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;

import java.util.Map;

// Naturalist's mixins, listed only when its classes are there.
public final class NaturalistMixinPlugin extends ProbedMixinPlugin {
    private static final String DUCK = "com/crispytwig/naturalist/world/entity/animal/duck/Duck.class";

    @Override
    protected Map<String, String> probes() {
        return Map.ofEntries(
                Map.entry("DuckEggTimerMixin", DUCK),
                Map.entry("OstrichHatchMixin", DUCK),
                Map.entry("ThrownEggMixin", "com/crispytwig/naturalist/world/entity/projectile/throwableitemprojectile/ThrownDuckEgg.class")
                // Only the 1.20.1 build has it.
                //? if <1.20.5 {
                /*, Map.entry("OstrichSeatMixin", "com/crispytwig/naturalist/world/entity/animal/ostrich/Ostrich.class")
                *///?}
        );
    }
}
