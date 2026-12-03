package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class PailFluidsChoiceTest {
    // PailFluids reads vanilla's registries as it loads, which 1.20.1 only allows once the game is bootstrapped. Without
    // this the test passed only when an earlier test in the run had bootstrapped it.
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void thePreferredFluidComesFirstWhenSeveralShareABucket() {
        assertEquals(Optional.of("b"), PailFluids.choose(List.of("a", "b"), "b"::equals));
    }

    @Test
    void withoutAPreferenceTheFirstMatchWins() {
        assertEquals(Optional.of("a"), PailFluids.choose(List.of("a", "b"), fluid -> false));
        assertEquals(Optional.empty(), PailFluids.choose(List.<String>of(), fluid -> true));
    }
}
