package net.modcrafters.minecraft.barnyardromance.compat.autumnity;

import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;

import java.util.Map;

// Autumnity's mixins, listed only when its classes are there.
public final class AutumnityMixinPlugin extends ProbedMixinPlugin {
    @Override
    protected Map<String, String> probes() {
        return Map.of(
                "TurkeyEggTimerMixin", "com/teamabnormals/autumnity/common/entity/animal/Turkey.class",
                "ThrownEggMixin", "com/teamabnormals/autumnity/common/entity/projectile/ThrownTurkeyEgg.class");
    }
}
