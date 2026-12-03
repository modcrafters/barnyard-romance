package net.modcrafters.minecraft.hearthlib.util;

import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configurator;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

// Every version's game has SLF4J backed by Log4j, as these tests do: core's Log writes through it, and the game's
// Log4j fills the {} and keeps a Throwable's stack trace. Core's own LogTest covers the java.util.logging fallback.
class LogThroughGameLoggingTest {
    private static final String NAME = "hearthlib LogThroughGameLoggingTest";

    private final List<LogEvent> events = new ArrayList<>();
    private final AbstractAppender appender = new AbstractAppender("LogThroughGameLoggingTest", null, null, true,
            Property.EMPTY_ARRAY) {
        @Override
        public void append(LogEvent event) {
            events.add(event.toImmutable());
        }
    };
    private final List<org.apache.logging.log4j.core.Logger> listened = new ArrayList<>();

    @BeforeEach
    void listen() {
        appender.start();
        for (String name : List.of(NAME, Constants.MOD_NAME)) {
            Configurator.setLevel(name, org.apache.logging.log4j.Level.ALL);
            org.apache.logging.log4j.core.Logger logger = (org.apache.logging.log4j.core.Logger) LogManager.getLogger(name);
            logger.addAppender(appender);
            listened.add(logger);
        }
    }

    @AfterEach
    void stopListening() {
        for (org.apache.logging.log4j.core.Logger logger : listened) {
            logger.removeAppender(appender);
        }
        appender.stop();
    }

    @Test
    void theGameHasSlf4j() {
        assertEquals(Log.Backend.SLF4J, Log.Backend.find());
    }

    @Test
    void theModsLogLinesComeFromTheBarnyardRomanceLogger() {
        Constants.LOG.info("Barnyard Romance common init on {} ({})", "Fabric", "development");

        assertEquals(1, events.size());
        assertEquals("Barnyard Romance", events.get(0).getLoggerName());
        assertEquals("Barnyard Romance common init on Fabric (development)", events.get(0).getMessage().getFormattedMessage());
    }

    @Test
    void placeholdersAreFilledInOrder() {
        Log.named(NAME).info("Barnyard Romance common init on {} ({})", "NeoForge", "development");

        assertEquals(1, events.size());
        assertEquals(org.apache.logging.log4j.Level.INFO, events.get(0).getLevel());
        assertEquals(NAME, events.get(0).getLoggerName());
        assertEquals("Barnyard Romance common init on NeoForge (development)",
                events.get(0).getMessage().getFormattedMessage());
        assertNull(events.get(0).getThrown());
    }

    @Test
    void aThrowableLastIsTheStackTraceNotAnArgument() {
        IllegalStateException problem = new IllegalStateException("broken");

        Log.named(NAME).error("Failed to load {}, using defaults", "barnyard_romance.json", problem);

        assertEquals(org.apache.logging.log4j.Level.ERROR, events.get(0).getLevel());
        assertEquals("Failed to load barnyard_romance.json, using defaults",
                events.get(0).getMessage().getFormattedMessage());
        assertSame(problem, events.get(0).getThrown());
    }

    @Test
    void eachLevelGoesToItsLog4jLevel() {
        Log log = Log.named(NAME);
        log.debug("d");
        log.info("i");
        log.warn("w");
        log.error("e");

        List<org.apache.logging.log4j.Level> levels = new ArrayList<>();
        for (LogEvent event : events) {
            levels.add(event.getLevel());
        }
        assertEquals(List.of(org.apache.logging.log4j.Level.DEBUG, org.apache.logging.log4j.Level.INFO,
                org.apache.logging.log4j.Level.WARN, org.apache.logging.log4j.Level.ERROR), levels);
    }
}
