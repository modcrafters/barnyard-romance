package net.modcrafters.minecraft.barnyardromance.core.config;

import net.modcrafters.minecraft.barnyardromance.core.Constants;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import net.modcrafters.minecraft.hearthlib.util.Json;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

// What this player sees. The server's settings are in BarnyardConfig; these only change how animals are drawn.
public final class ClientConfig {
    public static final ClientConfig DEFAULTS = new ClientConfig(true, true);

    private static ClientConfig current = DEFAULTS;

    private final boolean belly;
    private final boolean horns;

    public ClientConfig(boolean belly, boolean horns) {
        this.belly = belly;
        this.horns = horns;
    }

    public static ClientConfig current() {
        return current;
    }

    // For the client game test, which switches a feature off and back on.
    public static void set(ClientConfig config) {
        current = config;
    }

    public static void load(Path path) {
        try {
            if (Files.notExists(path)) {
                Files.createDirectories(path.getParent());
                Files.write(path, DEFAULTS.toJson().getBytes(StandardCharsets.UTF_8));
                current = DEFAULTS;
                return;
            }
            current = parse(new String(Files.readAllBytes(path), StandardCharsets.UTF_8));
        } catch (IOException | IllegalArgumentException exception) {
            Constants.LOG.error("Failed to load {}, using defaults", path, exception);
            current = DEFAULTS;
        }
    }

    public static ClientConfig parse(String json) {
        JsonElement element;
        try {
            element = Json.parse(json);
        } catch (JsonSyntaxException exception) {
            throw new IllegalArgumentException("Invalid barnyard client config", exception);
        }
        if (!element.isJsonObject()) {
            throw new IllegalArgumentException("Barnyard client config must be a JSON object");
        }
        JsonObject object = element.getAsJsonObject();
        return new ClientConfig(bool(object, "belly"), bool(object, "horns"));
    }

    public String toJson() {
        JsonObject object = new JsonObject();
        object.addProperty("belly", belly);
        object.addProperty("horns", horns);
        return new GsonBuilder().setPrettyPrinting().create().toJson(object);
    }

    private static boolean bool(JsonObject object, String name) {
        if (!object.has(name) || object.get(name).isJsonNull()) {
            return true;
        }
        if (!object.get(name).isJsonPrimitive() || !object.get(name).getAsJsonPrimitive().isBoolean()) {
            throw new IllegalArgumentException(name + " must be a boolean");
        }
        return object.get(name).getAsBoolean();
    }

    public boolean belly() {
        return belly;
    }

    public boolean horns() {
        return horns;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof ClientConfig)) {
            return false;
        }
        ClientConfig other = (ClientConfig) o;
        return belly == other.belly && horns == other.horns;
    }

    @Override
    public int hashCode() {
        return Objects.hash(belly, horns);
    }

    @Override
    public String toString() {
        return "ClientConfig[belly=" + belly + ", horns=" + horns + "]";
    }
}
