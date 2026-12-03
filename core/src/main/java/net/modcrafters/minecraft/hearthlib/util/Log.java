package net.modcrafters.minecraft.hearthlib.util;

import java.util.logging.Level;
import java.util.logging.Logger;

// A named logger for the plain-Java core, which can't depend on one game's logging. It writes through SLF4J where the
// game has it (1.20.1 and later), through Log4j 2 where it doesn't (1.12.2), and through java.util.logging when neither
// is there, as in core's own unit tests. Messages use SLF4J's {} placeholders, which Log4j 2 reads the same way, and a
// Throwable as the last argument is logged with its stack trace.
public final class Log {
    private static final Backend BACKEND = Backend.find();

    private final String name;
    private volatile Sink sink;

    private Log(String name) {
        this.name = name;
    }

    public static Log named(String name) {
        return new Log(name);
    }

    public void debug(String message, Object... args) {
        sink().debug(message, args);
    }

    public void info(String message, Object... args) {
        sink().info(message, args);
    }

    public void warn(String message, Object... args) {
        sink().warn(message, args);
    }

    public void error(String message, Object... args) {
        sink().error(message, args);
    }

    // Made on first use rather than in the constructor, so a class's static logger never touches the game's logging
    // before the game has set it up.
    private Sink sink() {
        Sink current = sink;
        if (current == null) {
            current = BACKEND.sink(name);
            sink = current;
        }
        return current;
    }

    interface Sink {
        void debug(String message, Object[] args);

        void info(String message, Object[] args);

        void warn(String message, Object[] args);

        void error(String message, Object[] args);
    }

    // Which logging the game has. Each sink class names its library only inside itself, so one that isn't there is
    // never loaded.
    enum Backend {
        SLF4J, LOG4J, JUL;

        static Backend find() {
            if (present("org.slf4j.LoggerFactory")) {
                return SLF4J;
            }
            if (present("org.apache.logging.log4j.LogManager")) {
                return LOG4J;
            }
            return JUL;
        }

        Sink sink(String name) {
            switch (this) {
                case SLF4J:
                    return new Slf4jSink(name);
                case LOG4J:
                    return new Log4jSink(name);
                default:
                    return new JulSink(name);
            }
        }

        private static boolean present(String className) {
            try {
                Class.forName(className, false, Log.class.getClassLoader());
                return true;
            } catch (ClassNotFoundException | LinkageError e) {
                return false;
            }
        }
    }

    static final class Slf4jSink implements Sink {
        private final org.slf4j.Logger logger;

        Slf4jSink(String name) {
            logger = org.slf4j.LoggerFactory.getLogger(name);
        }

        @Override
        public void debug(String message, Object[] args) {
            logger.debug(message, args);
        }

        @Override
        public void info(String message, Object[] args) {
            logger.info(message, args);
        }

        @Override
        public void warn(String message, Object[] args) {
            logger.warn(message, args);
        }

        @Override
        public void error(String message, Object[] args) {
            logger.error(message, args);
        }
    }

    static final class Log4jSink implements Sink {
        private final org.apache.logging.log4j.Logger logger;

        Log4jSink(String name) {
            logger = org.apache.logging.log4j.LogManager.getLogger(name);
        }

        @Override
        public void debug(String message, Object[] args) {
            logger.debug(message, args);
        }

        @Override
        public void info(String message, Object[] args) {
            logger.info(message, args);
        }

        @Override
        public void warn(String message, Object[] args) {
            logger.warn(message, args);
        }

        @Override
        public void error(String message, Object[] args) {
            logger.error(message, args);
        }
    }

    static final class JulSink implements Sink {
        private final Logger logger;

        JulSink(String name) {
            logger = Logger.getLogger(name);
        }

        @Override
        public void debug(String message, Object[] args) {
            log(Level.FINE, message, args);
        }

        @Override
        public void info(String message, Object[] args) {
            log(Level.INFO, message, args);
        }

        @Override
        public void warn(String message, Object[] args) {
            log(Level.WARNING, message, args);
        }

        @Override
        public void error(String message, Object[] args) {
            log(Level.SEVERE, message, args);
        }

        private void log(Level level, String message, Object[] args) {
            if (!logger.isLoggable(level)) {
                return;
            }
            Throwable thrown = args.length > 0 && args[args.length - 1] instanceof Throwable
                    ? (Throwable) args[args.length - 1] : null;
            logger.log(level, format(message, args, thrown == null ? args.length : args.length - 1), thrown);
        }
    }

    // SLF4J's formatting: each {} takes the next argument, and \{} is a literal {}.
    static String format(String message, Object[] args, int count) {
        StringBuilder out = new StringBuilder(message.length() + 16 * count);
        int next = 0;
        int i = 0;
        while (i < message.length()) {
            char c = message.charAt(i);
            if (c == '\\' && message.startsWith("{}", i + 1)) {
                out.append("{}");
                i += 3;
            } else if (c == '{' && message.startsWith("}", i + 1) && next < count) {
                out.append(args[next++]);
                i += 2;
            } else {
                out.append(c);
                i++;
            }
        }
        return out.toString();
    }
}
