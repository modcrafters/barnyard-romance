package net.modcrafters.minecraft.barnyardromance.compat.untitledduckmod;

import net.modcrafters.minecraft.hearthlib.compat.ProbedMixinPlugin;

import java.util.Map;

// Untitled Duck Mod's mixins, listed only when its classes are there.
public final class UntitledDuckModMixinPlugin extends ProbedMixinPlugin {
    private static final String WATERFOWL = "net/untitledduckmod/common/entity/WaterfowlEntity.class";

    @Override
    protected Map<String, String> probes() {
        return Map.of("EggTimerMixin", WATERFOWL, "ThrownEggMixin", WATERFOWL);
    }
}
