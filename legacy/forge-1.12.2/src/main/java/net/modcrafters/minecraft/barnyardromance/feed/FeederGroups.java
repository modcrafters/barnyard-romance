package net.modcrafters.minecraft.barnyardromance.feed;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.jspecify.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The species each feeding block serves. 1.12.2 has no entity tags, so the newer versions' tag files,
// data/barnyard_romance/tags/entity_type/feeds_from/<kind>.json, ship in the jar and are read here; a pack puts its own
// in config/barnyard_romance/feeds_from/<kind>.json. Entries are species ids, as the config knows them: 1.12.2's ocelot
// is minecraft:cat (see Species). Ids 1.12.2 doesn't have, such as the goat or another mod's duck, never match anything.
public final class FeederGroups {
    private static final String JAR_ROOT = "/data/barnyard_romance/tags/entity_type/feeds_from/";
    private static volatile Map<FeederKind, Set<String>> groups = Collections.emptyMap();

    private FeederGroups() {
    }

    public static void load(Path configFolder) {
        Map<FeederKind, Set<String>> loaded = new EnumMap<>(FeederKind.class);
        for (FeederKind kind : FeederKind.values()) {
            Path override = configFolder.resolve("feeds_from").resolve(kind.id() + ".json");
            String text = null;
            if (Files.isRegularFile(override)) {
                try {
                    text = new String(Files.readAllBytes(override), StandardCharsets.UTF_8);
                } catch (IOException exception) {
                    Constants.LOG.error("Failed to read {}, so the shipped one is used", override, exception);
                }
            }
            if (text == null) {
                text = jar(kind.id() + ".json");
            }
            List<String> species;
            try {
                species = text == null ? Collections.<String>emptyList() : parse(text);
            } catch (RuntimeException exception) {
                Constants.LOG.error("The {} group won't load, so it serves nothing: {}", kind.id(), exception.getMessage());
                species = Collections.emptyList();
            }
            if (text == null) {
                Constants.LOG.error("The jar has no group for the {}, so it serves nothing", kind.id());
            }
            loaded.put(kind, Collections.unmodifiableSet(new LinkedHashSet<>(species)));
        }
        groups = loaded;
    }

    // In the file's order, which is the order the tooltip names them in.
    public static Set<String> species(FeederKind kind) {
        Set<String> species = groups.get(kind);
        return species == null ? Collections.<String>emptySet() : species;
    }

    // A tag file's values: an id, or an object with one ("required": false only says the id may be missing, which
    // matters nowhere here).
    static List<String> parse(String json) {
        JsonObject file = new JsonParser().parse(json).getAsJsonObject();
        JsonArray values = file.getAsJsonArray("values");
        List<String> ids = new ArrayList<>();
        if (values == null) {
            return ids;
        }
        for (JsonElement value : values) {
            String id = value.isJsonObject() ? value.getAsJsonObject().get("id").getAsString() : value.getAsString();
            if (!ids.contains(id)) {
                ids.add(id);
            }
        }
        return Collections.unmodifiableList(ids);
    }

    private static @Nullable String jar(String name) {
        try (InputStream in = FeederGroups.class.getResourceAsStream(JAR_ROOT + name)) {
            if (in == null) {
                return null;
            }
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] buffer = new byte[4096];
            for (int read = in.read(buffer); read >= 0; read = in.read(buffer)) {
                bytes.write(buffer, 0, read);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            Constants.LOG.error("Failed to read {} from the jar", name, exception);
            return null;
        }
    }
}
