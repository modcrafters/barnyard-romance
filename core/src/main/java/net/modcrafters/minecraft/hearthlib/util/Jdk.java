package net.modcrafters.minecraft.hearthlib.util;

import com.google.common.collect.Lists;

import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// The newer JDK methods the mod uses, written out for Java 8 so core builds for every Minecraft version down to 1.12.2.
// Each behaves as the JDK's own does, down to the exceptions and their messages (JdkTest).
public final class Jdk {
    private Jdk() {
    }

    public static int clamp(long value, int min, int max) {
        if (min > max) {
            throw new IllegalArgumentException(min + " > " + max);
        }
        return (int) Math.min(max, Math.max(value, min));
    }

    public static long clamp(long value, long min, long max) {
        if (min > max) {
            throw new IllegalArgumentException(min + " > " + max);
        }
        return Math.min(max, Math.max(value, min));
    }

    public static double clamp(double value, double min, double max) {
        if (!(min < max)) {
            if (Double.isNaN(min)) {
                throw new IllegalArgumentException("min is NaN");
            }
            if (Double.isNaN(max)) {
                throw new IllegalArgumentException("max is NaN");
            }
            if (Double.compare(min, max) > 0) {
                throw new IllegalArgumentException(min + " > " + max);
            }
        }
        return Math.min(max, Math.max(value, min));
    }

    public static float clamp(float value, float min, float max) {
        if (!(min < max)) {
            if (Float.isNaN(min)) {
                throw new IllegalArgumentException("min is NaN");
            }
            if (Float.isNaN(max)) {
                throw new IllegalArgumentException("max is NaN");
            }
            if (Float.compare(min, max) > 0) {
                throw new IllegalArgumentException(min + " > " + max);
            }
        }
        return Math.min(max, Math.max(value, min));
    }

    public static <T> T first(List<T> list) {
        if (list.isEmpty()) {
            throw new NoSuchElementException();
        }
        return list.get(0);
    }

    public static <T> T last(List<T> list) {
        if (list.isEmpty()) {
            throw new NoSuchElementException();
        }
        return list.get(list.size() - 1);
    }

    public static <T> T removeFirst(List<T> list) {
        if (list.isEmpty()) {
            throw new NoSuchElementException();
        }
        return list.remove(0);
    }

    public static <T> T removeLast(List<T> list) {
        if (list.isEmpty()) {
            throw new NoSuchElementException();
        }
        return list.remove(list.size() - 1);
    }

    // A live view in the opposite order, as List.reversed is.
    public static <T> List<T> reversed(List<T> list) {
        // Guava's reverse view: live, and writes through, as List.reversed's does.
        return Lists.reverse(list);
    }

    public static StringBuilder repeat(StringBuilder builder, CharSequence text, int count) {
        if (count < 0) {
            throw new IllegalArgumentException("count is negative: " + count);
        }
        for (int i = 0; i < count; i++) {
            builder.append(text);
        }
        return builder;
    }

    // List.of: unmodifiable, with no nulls.
    @SafeVarargs
    public static <T> List<T> listOf(T... items) {
        return copyOf(Arrays.asList(items));
    }

    // List.copyOf: an unmodifiable copy, with no nulls.
    public static <T> List<T> copyOf(Collection<? extends T> items) {
        List<T> copy = new ArrayList<>(items.size());
        for (T item : items) {
            copy.add(Objects.requireNonNull(item));
        }
        return Collections.unmodifiableList(copy);
    }

    // Set.of: unmodifiable, with no nulls and no repeats. Unlike Set.of it keeps the given order.
    @SafeVarargs
    public static <T> Set<T> setOf(T... items) {
        Set<T> set = new LinkedHashSet<>();
        for (T item : items) {
            if (!set.add(Objects.requireNonNull(item))) {
                throw new IllegalArgumentException("duplicate element: " + item);
            }
        }
        return Collections.unmodifiableSet(set);
    }

    // Set.copyOf: an unmodifiable copy, with no nulls; repeats count once.
    public static <T> Set<T> copyOfSet(Collection<? extends T> items) {
        Set<T> set = new LinkedHashSet<>();
        for (T item : items) {
            set.add(Objects.requireNonNull(item));
        }
        return Collections.unmodifiableSet(set);
    }

    // Map.copyOf: an unmodifiable copy, with no null keys or values.
    public static <K, V> Map<K, V> copyOfMap(Map<? extends K, ? extends V> map) {
        Map<K, V> copy = new LinkedHashMap<>();
        for (Map.Entry<? extends K, ? extends V> entry : map.entrySet()) {
            copy.put(Objects.requireNonNull(entry.getKey()), Objects.requireNonNull(entry.getValue()));
        }
        return Collections.unmodifiableMap(copy);
    }

    // Map.entry: an unmodifiable entry, with no null key or value.
    public static <K, V> Map.Entry<K, V> entry(K key, V value) {
        return new AbstractMap.SimpleImmutableEntry<>(Objects.requireNonNull(key), Objects.requireNonNull(value));
    }

    // Map.ofEntries: unmodifiable, with no nulls and no repeated keys. Unlike Map.ofEntries it keeps the given order.
    @SafeVarargs
    public static <K, V> Map<K, V> mapOfEntries(Map.Entry<? extends K, ? extends V>... entries) {
        Map<K, V> map = new LinkedHashMap<>();
        for (Map.Entry<? extends K, ? extends V> entry : entries) {
            if (map.put(Objects.requireNonNull(entry.getKey()), Objects.requireNonNull(entry.getValue())) != null) {
                throw new IllegalArgumentException("duplicate key: " + entry.getKey());
            }
        }
        return Collections.unmodifiableMap(map);
    }

    // Stream.toList: an unmodifiable list of the stream's elements, nulls and all.
    public static <T> List<T> toList(Stream<? extends T> stream) {
        return Collections.unmodifiableList(stream.collect(Collectors.<T>toList()));
    }

    // String.stripTrailing: without the whitespace at its end.
    public static String stripTrailing(String text) {
        int end = text.length();
        while (end > 0) {
            int c = text.codePointBefore(end);
            if (!Character.isWhitespace(c)) {
                break;
            }
            end -= Character.charCount(c);
        }
        return text.substring(0, end);
    }
}
