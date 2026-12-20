package net.modcrafters.minecraft.barnyardromance.food;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

// 1.12.2 has no item tags, so the tags the diets and food files name are looked up here (tags.json): each tag holds
// items ("ns:path", or "ns:path@meta" for one metadata value), other tags ("#ns:path") and ore dictionary names, where
// a trailing * matches every ore name starting with the rest. A tag the table doesn't know matches nothing. A tag may
// also hold fluids by their Forge names ("fluids"), as barnyard_romance:pail_fluids does, for 1.12.2 has no fluid tags
// either.
public final class TagTable {
    public static final TagTable EMPTY = new TagTable(Collections.<String, Entry>emptyMap());

    private final Map<String, Entry> tags;

    private TagTable(Map<String, Entry> tags) {
        this.tags = tags;
    }

    public static TagTable parse(String json) {
        JsonElement root = new JsonParser().parse(json);
        if (!root.isJsonObject()) {
            throw new IllegalArgumentException("The tag table isn't a JSON object");
        }
        Map<String, Entry> tags = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> tag : root.getAsJsonObject().entrySet()) {
            String name = ItemMatch.id(strip(tag.getKey()));
            if (!tag.getValue().isJsonObject()) {
                throw new IllegalArgumentException("Tag " + name + " isn't a JSON object");
            }
            JsonObject body = tag.getValue().getAsJsonObject();
            List<String> items = new ArrayList<>();
            List<String> nested = new ArrayList<>();
            for (String item : strings(body, "items", name)) {
                if (item.startsWith("#")) {
                    nested.add(ItemMatch.id(item.substring(1)));
                } else {
                    items.add(item);
                }
            }
            List<ItemKey> keys = new ArrayList<>();
            for (String item : items) {
                keys.add(ItemKey.parse(item));
            }
            tags.put(name, new Entry(keys, nested, strings(body, "ore", name), strings(body, "fluids", name)));
        }
        return new TagTable(Collections.unmodifiableMap(tags));
    }

    // This table, with each tag the other names replacing this one's.
    public TagTable overriddenBy(TagTable other) {
        Map<String, Entry> merged = new LinkedHashMap<>(tags);
        merged.putAll(other.tags);
        return new TagTable(Collections.unmodifiableMap(merged));
    }

    public boolean knows(String tag) {
        return tags.containsKey(tag);
    }

    public Set<String> names() {
        return tags.keySet();
    }

    // itemId is the item's registry name, meta its metadata, oreNames the ore dictionary names the stack has.
    public boolean matches(String tag, String itemId, int meta, Collection<String> oreNames) {
        return matches(tag, itemId, meta, oreNames, new HashSet<String>());
    }

    private boolean matches(String tag, String itemId, int meta, Collection<String> oreNames, Set<String> seen) {
        Entry entry = tags.get(tag);
        // A tag naming itself, directly or not, is only read once.
        if (entry == null || !seen.add(tag)) {
            return false;
        }
        for (ItemKey key : entry.items) {
            if (key.matches(itemId, meta)) {
                return true;
            }
        }
        for (String pattern : entry.ore) {
            for (String ore : oreNames) {
                if (pattern.endsWith("*") ? ore.startsWith(pattern.substring(0, pattern.length() - 1)) : ore.equals(pattern)) {
                    return true;
                }
            }
        }
        for (String other : entry.tags) {
            if (matches(other, itemId, meta, oreNames, seen)) {
                return true;
            }
        }
        return false;
    }

    // What a tag holds, its nested tags' contents included: items as written ("ns:path" or "ns:path@meta"), then
    // ore names or patterns, then fluids. For showing a tag's items, as a recipe does; matches says whether a stack is
    // in it.
    public Listing list(String tag) {
        Listing listing = new Listing();
        list(tag, listing, new HashSet<String>());
        return listing;
    }

    private void list(String tag, Listing listing, Set<String> seen) {
        Entry entry = tags.get(tag);
        if (entry == null || !seen.add(tag)) {
            return;
        }
        for (ItemKey key : entry.items) {
            String item = key.meta < 0 ? key.id : key.id + "@" + key.meta;
            if (!listing.items.contains(item)) {
                listing.items.add(item);
            }
        }
        for (String ore : entry.ore) {
            if (!listing.ore.contains(ore)) {
                listing.ore.add(ore);
            }
        }
        for (String fluid : entry.fluids) {
            if (!listing.fluids.contains(fluid)) {
                listing.fluids.add(fluid);
            }
        }
        for (String other : entry.tags) {
            list(other, listing, seen);
        }
    }

    public static final class Listing {
        private final List<String> items = new ArrayList<>();
        private final List<String> ore = new ArrayList<>();
        private final List<String> fluids = new ArrayList<>();

        public List<String> items() {
            return Collections.unmodifiableList(items);
        }

        public List<String> ore() {
            return Collections.unmodifiableList(ore);
        }

        public List<String> fluids() {
            return Collections.unmodifiableList(fluids);
        }
    }

    // Tags this table's tags name that it doesn't hold.
    public Set<String> missingNested() {
        Set<String> missing = new HashSet<>();
        for (Entry entry : tags.values()) {
            for (String other : entry.tags) {
                if (!tags.containsKey(other)) {
                    missing.add(other);
                }
            }
        }
        return missing;
    }

    private static String strip(String name) {
        return name.startsWith("#") ? name.substring(1) : name;
    }

    private static List<String> strings(JsonObject body, String key, String tag) {
        List<String> values = new ArrayList<>();
        JsonElement element = body.get(key);
        if (element == null) {
            return values;
        }
        if (!element.isJsonArray()) {
            throw new IllegalArgumentException("Tag " + tag + "'s " + key + " isn't a list");
        }
        JsonArray array = element.getAsJsonArray();
        for (JsonElement value : array) {
            if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
                throw new IllegalArgumentException("Tag " + tag + "'s " + key + " holds " + value + ", not a string");
            }
            values.add(value.getAsString());
        }
        return values;
    }

    private static final class Entry {
        final List<ItemKey> items;
        final List<String> tags;
        final List<String> ore;
        final List<String> fluids;

        Entry(List<ItemKey> items, List<String> tags, List<String> ore, List<String> fluids) {
            this.items = items;
            this.tags = tags;
            this.ore = ore;
            this.fluids = fluids;
        }
    }

    // An item, with one metadata value or any (-1).
    static final class ItemKey {
        final String id;
        final int meta;

        ItemKey(String id, int meta) {
            this.id = id;
            this.meta = meta;
        }

        static ItemKey parse(String text) {
            int at = text.indexOf('@');
            if (at < 0) {
                return new ItemKey(ItemMatch.id(text), -1);
            }
            try {
                int meta = Integer.parseInt(text.substring(at + 1));
                if (meta < 0) {
                    throw new NumberFormatException();
                }
                return new ItemKey(ItemMatch.id(text.substring(0, at)), meta);
            } catch (NumberFormatException exception) {
                throw new IllegalArgumentException("Not a valid metadata value: " + text);
            }
        }

        boolean matches(String itemId, int itemMeta) {
            return id.equals(itemId) && (meta < 0 || meta == itemMeta);
        }
    }
}
