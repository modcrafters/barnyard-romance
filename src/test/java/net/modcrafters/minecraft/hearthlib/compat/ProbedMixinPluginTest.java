package net.modcrafters.minecraft.hearthlib.compat;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProbedMixinPluginTest {
    private static final String ANIMAL = "com/example/Animal.class";
    private static final String RENDERER = "com/example/Renderer.class";
    private static final String CLIENT = "net/minecraft/client/Minecraft.class";

    private static final class Plugin extends ProbedMixinPlugin {
        @Override
        protected Map<String, String> probes() {
            return Map.of("EggTimerMixin", ANIMAL, "ThrownEggMixin", ANIMAL, "LeashMixin", RENDERER);
        }

        @Override
        protected Set<String> clientOnly() {
            return Set.of("LeashMixin");
        }
    }

    @Test
    void withoutItsModNothingIsListed() {
        assertEquals(List.of(), new Plugin().mixinsFor(probe -> false));
    }

    @Test
    void aProbeClassListsEveryMixinThatNamesIt() {
        assertEquals(Set.of("EggTimerMixin", "ThrownEggMixin"), Set.copyOf(new Plugin().mixinsFor(ANIMAL::equals)));
    }

    @Test
    void aClientOnlyMixinNeedsMinecraftsClientToo() {
        assertEquals(List.of(), new Plugin().mixinsFor(RENDERER::equals));
        assertEquals(List.of("LeashMixin"), new Plugin().mixinsFor(probe -> probe.equals(RENDERER) || probe.equals(CLIENT)));
    }

    @Test
    void theTestClassLoaderHasNoModClassesSoNothingIsListed() {
        assertTrue(new Plugin().getMixins().isEmpty());
    }
}
