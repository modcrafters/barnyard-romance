package net.modcrafters.minecraft.hearthlib.util;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;

// Gson as old as 1.12.2's (2.8.0) has no JsonParser.parseString, only the parser instance newer Gson deprecates.
public final class Json {
    private Json() {
    }

    // As JsonParser.parseString: lenient, and a JsonSyntaxException for text that isn't JSON.
    @SuppressWarnings("deprecation")
    public static JsonElement parse(String json) {
        return new JsonParser().parse(json);
    }
}
