package net.modcrafters.minecraft.hearthlib.season;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeasonsTest {
    @AfterEach
    void clear() {
        Seasons.clearTestSeason();
    }

    @Test
    void noProvider_isInactiveAndEmpty() {
        assertFalse(Seasons.active());
        assertEquals(Optional.empty(), Seasons.at(null, BlockPos.ZERO));
    }

    @Test
    void testSeason_isReturnedEverywhere() {
        Seasons.setTestSeason(Optional.of(SubSeason.MID_WINTER));

        assertTrue(Seasons.active());
        assertEquals(Optional.of(SubSeason.MID_WINTER), Seasons.at(null, BlockPos.ZERO));
        assertEquals(Optional.of(SubSeason.MID_WINTER), Seasons.at(null, new BlockPos(100, 64, -40)));

        Seasons.clearTestSeason();
        assertFalse(Seasons.active());
        assertEquals(Optional.empty(), Seasons.at(null, BlockPos.ZERO));
    }

    @Test
    void testSeason_canSayThereIsNoSeason() {
        Seasons.setTestSeason(Optional.empty());

        assertTrue(Seasons.active());
        assertEquals(Optional.empty(), Seasons.at(null, BlockPos.ZERO));
    }

    @Test
    void subSeason_knowsItsSeasonAndEarly() {
        assertEquals(Season.SUMMER, SubSeason.EARLY_SUMMER.season());
        assertTrue(SubSeason.EARLY_SUMMER.early());
        assertEquals(Season.WINTER, SubSeason.MID_WINTER.season());
        assertFalse(SubSeason.MID_WINTER.early());
        assertEquals(Season.SPRING, SubSeason.LATE_SPRING.season());
        assertEquals(Season.AUTUMN, SubSeason.EARLY_AUTUMN.season());
        assertEquals(12, SubSeason.values().length);
    }

    @Test
    void secondProvider_keepsTheFirst() {
        ISeasonsProvider first = provider("first");
        ISeasonsProvider second = provider("second");

        assertSame(first, Seasons.choose(null, first));
        assertSame(first, Seasons.choose(first, second));
    }

    private static ISeasonsProvider provider(String name) {
        return new ISeasonsProvider() {
            @Override
            public String name() {
                return name;
            }

            @Override
            public Optional<SubSeason> subSeasonAt(Level level, BlockPos pos) {
                return Optional.of(SubSeason.EARLY_SPRING);
            }
        };
    }
}
