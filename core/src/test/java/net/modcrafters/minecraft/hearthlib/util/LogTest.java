package net.modcrafters.minecraft.hearthlib.util;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.logging.Handler;
import java.util.logging.Level;
import java.util.logging.LogRecord;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

// Core's own tests have neither SLF4J nor Log4j, so Log writes through java.util.logging and fills the {} itself, the
// way SLF4J would. The version projects' LogThroughGameLoggingTest follows a message through SLF4J and Log4j.
class LogTest {
    private static final String NAME = "hearthlib LogTest";

    private final List<LogRecord> records = new ArrayList<>();
    private final Handler handler = new Handler() {
        @Override
        public void publish(LogRecord record) {
            records.add(record);
        }

        @Override
        public void flush() {
        }

        @Override
        public void close() {
        }
    };
    private Level oldLevel;

    @BeforeEach
    void listen() {
        Logger logger = Logger.getLogger(NAME);
        oldLevel = logger.getLevel();
        logger.setLevel(Level.ALL);
        logger.addHandler(handler);
    }

    @AfterEach
    void stopListening() {
        Logger logger = Logger.getLogger(NAME);
        logger.removeHandler(handler);
        logger.setLevel(oldLevel);
    }

    @Test
    void withoutSlf4jOrLog4jItUsesJavaLogging() {
        assertEquals(Log.Backend.JUL, Log.Backend.find());
    }

    @Test
    void placeholdersAreFilledInOrder() {
        Log.named(NAME).info("Barnyard Romance common init on {} ({})", "NeoForge", "development");

        assertEquals(1, records.size());
        assertEquals(Level.INFO, records.get(0).getLevel());
        assertEquals("Barnyard Romance common init on NeoForge (development)", records.get(0).getMessage());
        assertNull(records.get(0).getThrown());
    }

    @Test
    void aThrowableLastIsTheStackTraceNotAnArgument() {
        IllegalStateException problem = new IllegalStateException("broken");

        Log.named(NAME).error("Failed to load {}, using defaults", "barnyard_romance.json", problem);

        assertEquals(Level.SEVERE, records.get(0).getLevel());
        assertEquals("Failed to load barnyard_romance.json, using defaults", records.get(0).getMessage());
        assertSame(problem, records.get(0).getThrown());
    }

    @Test
    void aThrowableThatFillsAPlaceholderIsStillAttached() {
        IllegalStateException problem = new IllegalStateException("broken");

        Log.named(NAME).warn("Gave up: {}", problem);

        assertEquals("Gave up: {}", records.get(0).getMessage());
        assertSame(problem, records.get(0).getThrown());
    }

    @Test
    void eachLevelGoesToItsJavaLevel() {
        Log log = Log.named(NAME);
        log.debug("d");
        log.info("i");
        log.warn("w");
        log.error("e");

        List<Level> levels = new ArrayList<>();
        for (LogRecord record : records) {
            levels.add(record.getLevel());
        }
        assertEquals(Jdk.listOf(Level.FINE, Level.INFO, Level.WARNING, Level.SEVERE), levels);
    }

    @Test
    void formatMatchesSlf4j() {
        assertEquals("a 1 b 2", Log.format("a {} b {}", new Object[]{1, 2}, 2));
        assertEquals("a 1 b {}", Log.format("a {} b {}", new Object[]{1}, 1));
        assertEquals("a 1", Log.format("a {}", new Object[]{1, 2}, 2));
        assertEquals("a {} b 1", Log.format("a \\{} b {}", new Object[]{1}, 1));
        assertEquals("null and {x}", Log.format("{} and {x}", new Object[]{null}, 1));
        assertEquals("no placeholders", Log.format("no placeholders", new Object[0], 0));
    }
}
