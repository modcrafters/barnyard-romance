package net.modcrafters.minecraft.barnyardromance.compat.environmental;

import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;

import java.util.Map;

// Environmental's mixins, listed only when its classes are there.
public final class EnvironmentalMixinPlugin extends ProbedMixinPlugin {
    @Override
    protected Map<String, String> probes() {
        return Map.of(
                "DuckEggTimerMixin", "com/teamabnormals/environmental/common/entity/animal/Duck.class",
                "ThrownEggMixin", "com/teamabnormals/environmental/common/entity/projectile/ThrownDuckEgg.class",
                "LitterMixin", "com/teamabnormals/environmental/core/other/EnvironmentalEvents.class");
    }
}
