package net.modcrafters.minecraft.barnyardromance.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

// The mod's log as an SLF4J logger, for the game's own APIs that take one (ProblemReporter). It is the same named log
// Constants.LOG writes to; everything else logs through that.
public final class GameLogger {
    public static final Logger LOG = LoggerFactory.getLogger(Constants.MOD_NAME);

    private GameLogger() {
    }
}
