package net.modcrafters.minecraft.barnyardromance.advancement;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AdvancementRulesTest {
    @Test
    void livestockHasItsOwnLadder() {
        assertEquals(Optional.of("cow"), AdvancementRules.vanillaLadder("minecraft:cow"));
        assertEquals(Optional.of("chicken"), AdvancementRules.vanillaLadder("minecraft:chicken"));
    }

    @Test
    void theHorseFamilyAndLlamasShareALadder() {
        assertEquals(Optional.of("horse"), AdvancementRules.vanillaLadder("minecraft:donkey"));
        assertEquals(Optional.of("horse"), AdvancementRules.vanillaLadder("minecraft:mule"));
        assertEquals(Optional.of("llama"), AdvancementRules.vanillaLadder("minecraft:trader_llama"));
    }

    @Test
    void petsAndOtherModsAnimalsHaveNone() {
        assertEquals(Optional.empty(), AdvancementRules.vanillaLadder("minecraft:wolf"));
        assertEquals(Optional.empty(), AdvancementRules.vanillaLadder("naturalist:deer"));
        assertEquals(Optional.empty(), AdvancementRules.vanillaLadder("somemod:cow"));
    }

    @Test
    void aStepIsCrossedOnce() {
        assertEquals(List.of(), AdvancementRules.crossed(0, 9));
        assertEquals(List.of(10), AdvancementRules.crossed(8, 11));
        assertEquals(List.of(), AdvancementRules.crossed(10, 12));
        assertEquals(List.of(10, 100), AdvancementRules.crossed(9, 100));
    }

    @Test
    void pathsFollowTheDataFiles() {
        assertEquals("barnyard/root", AdvancementRules.path("root"));
        assertEquals("barnyard/ladder/cow_10", AdvancementRules.ladderPath("cow", 10));
    }
}
