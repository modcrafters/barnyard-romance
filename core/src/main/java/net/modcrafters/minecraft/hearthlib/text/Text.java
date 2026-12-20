package net.modcrafters.minecraft.hearthlib.text;

import net.modcrafters.minecraft.hearthlib.util.Jdk;

import java.util.List;
import java.util.Objects;

// Text for players, kept free of Minecraft classes so pure helpers can build it and unit tests can read it.
// TextComponents turns it into a Component. Arguments are Text, String or Number.
// A Key, a Plain or a Join.
public interface Text {
    Text EMPTY = new Plain("");

    // A line from the lang file, with its %s filled in order.
    static final class Key implements Text {
        private final String key;
        private final List<Object> args;

        public Key(String key, List<Object> args) {
            args = Jdk.copyOf(args);
            this.key = key;
            this.args = args;
        }

        public String key() {
            return key;
        }

        public List<Object> args() {
            return args;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Key)) {
                return false;
            }
            Key other = (Key) o;
            return Objects.equals(key, other.key) && Objects.equals(args, other.args);
        }

        @Override
        public int hashCode() {
            return Objects.hash(key, args);
        }

        @Override
        public String toString() {
            return "Key[key=" + key + ", args=" + args + "]";
        }
    }

    // Shown as it is: names, numbers, file paths.
    static final class Plain implements Text {
        private final String value;

        public Plain(String value) {
            this.value = value;
        }

        public String value() {
            return value;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Plain)) {
                return false;
            }
            Plain other = (Plain) o;
            return Objects.equals(value, other.value);
        }

        @Override
        public int hashCode() {
            return Objects.hash(value);
        }

        @Override
        public String toString() {
            return "Plain[value=" + value + "]";
        }
    }

    static final class Join implements Text {
        private final String separator;
        private final List<Text> parts;

        public Join(String separator, List<Text> parts) {
            parts = Jdk.copyOf(parts);
            this.separator = separator;
            this.parts = parts;
        }

        public String separator() {
            return separator;
        }

        public List<Text> parts() {
            return parts;
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) {
                return true;
            }
            if (!(o instanceof Join)) {
                return false;
            }
            Join other = (Join) o;
            return Objects.equals(separator, other.separator) && Objects.equals(parts, other.parts);
        }

        @Override
        public int hashCode() {
            return Objects.hash(separator, parts);
        }

        @Override
        public String toString() {
            return "Join[separator=" + separator + ", parts=" + parts + "]";
        }
    }

    static Text of(String key, Object... args) {
        return new Key(key, Jdk.listOf(args));
    }

    static Text plain(String value) {
        return new Plain(value);
    }

    static Text join(String separator, List<Text> parts) {
        return new Join(separator, parts);
    }

    default boolean isEmpty() {
        return this instanceof Plain && ((Plain) this).value().isEmpty();
    }
}
