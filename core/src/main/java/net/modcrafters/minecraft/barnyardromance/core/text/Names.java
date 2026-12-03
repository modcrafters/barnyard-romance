package net.modcrafters.minecraft.barnyardromance.core.text;

import net.modcrafters.minecraft.hearthlib.util.Jdk;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;

import java.util.Map;
import java.util.Optional;

// The shown names of the public API's values; the API itself carries no text, so its language keys stay here. Entity
// types' names come from the game's registry, in EntityNames.
public final class Names {
    private Names() {
    }

    // A value from 0 to 1 as a whole percent, in the mod's own words.
    public static Text percent(double value) {
        long points = Math.round(Jdk.clamp(value, 0.0, 1.0) * 100.0);
        return Text.of("gui.barnyard_romance.percent", points);
    }

    public static Text of(Sex sex) {
        return sex == Sex.FEMALE ? Text.of("gui.barnyard_romance.sex.female") : Text.of("gui.barnyard_romance.sex.male");
    }

    public static Text of(AgeStage stage) {
        switch (stage) {
            case BABY:
                return Text.of("gui.barnyard_romance.age.baby");
            case YOUNG:
                return Text.of("gui.barnyard_romance.age.young");
            case ADULT:
                return Text.of("gui.barnyard_romance.age.adult");
            case OLD:
                return Text.of("gui.barnyard_romance.age.old");
            default:
                throw new IllegalStateException("Unexpected value: " + stage);
        }
    }

    // The animal's mod id when another entity type has the same name, as ducks from two mods do, given every entity
    // type's shown name by its id (EntityNames reads them from the game); else empty.
    public static Optional<String> sharedNameMod(String entityId, Map<String, String> namesById) {
        String name = namesById.get(entityId);
        boolean shared = name != null && namesById.entrySet().stream()
                .anyMatch(other -> !other.getKey().equals(entityId) && other.getValue().equals(name));
        return shared ? Optional.of(modId(entityId)) : Optional.empty();
    }

    // The namespace of an id such as "examplemod:duck"; an id without one is Minecraft's.
    public static String modId(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "minecraft" : id.substring(0, colon);
    }
}
