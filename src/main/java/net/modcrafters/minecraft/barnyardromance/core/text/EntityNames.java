package net.modcrafters.minecraft.barnyardromance.core.text;

import net.modcrafters.minecraft.hearthlib.text.Text;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// Entity types' shown names, from the game's registry. The plain naming rules are in Names.
public final class EntityNames {
    private EntityNames() {
    }

    // An entity type's translatable name by its id; empty when it isn't registered, so a line can be left out.
    public static Text entity(String entityId) {
        Identifier id = Identifier.tryParse(entityId);
        return id == null ? Text.EMPTY : BuiltInRegistries.ENTITY_TYPE.getOptional(id)
                .map(type -> Text.of(type.getDescriptionId()))
                .orElse(Text.EMPTY);
    }

    // The animal's mod id when another loaded entity type has the same name, as ducks from two mods do; else empty.
    public static Optional<String> sharedNameMod(String entityId) {
        Map<String, String> names = new HashMap<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            names.put(BuiltInRegistries.ENTITY_TYPE.getKey(type).toString(), type.getDescription().getString());
        }
        return Names.sharedNameMod(entityId, names);
    }
}
