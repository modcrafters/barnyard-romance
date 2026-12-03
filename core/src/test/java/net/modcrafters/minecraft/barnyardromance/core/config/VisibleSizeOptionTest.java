package net.modcrafters.minecraft.barnyardromance.core.config;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// 1.20.1 draws sizes with its own hooks, which another mod could clash with, so only its config has the visibleSize
// switch: BarnyardRomance.init offers it there, before the config loads. Newer versions never write it and read it as
// on.
class VisibleSizeOptionTest {
    @AfterEach
    void withdraw() {
        BarnyardConfig.offerVisibleSize(false);
    }

    @Test
    void offeredItIsOnByDefaultAndWritten() {
        BarnyardConfig.offerVisibleSize(true);

        assertTrue(BarnyardConfig.parse("{}").visibleSize());
        assertTrue(BarnyardConfig.defaults().visibleSize());
        assertTrue(BarnyardConfig.defaults().toJson().contains("\"visibleSize\": true"));
    }

    @Test
    void offeredItRoundTrips() {
        BarnyardConfig.offerVisibleSize(true);
        BarnyardConfig config = BarnyardConfig.parse("{\"visibleSize\": false}");

        assertFalse(config.visibleSize());
        assertFalse(BarnyardConfig.parse(config.toJson()).visibleSize());
    }

    @Test
    void notOfferedItIsNeitherWrittenNorRead() {
        assertFalse(BarnyardConfig.defaults().toJson().contains("visibleSize"));
        assertTrue(BarnyardConfig.parse("{\"visibleSize\": false}").visibleSize());
    }
}
