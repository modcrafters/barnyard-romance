package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.core.Holder;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.animal.Animal;
//? if <1.20.5 {
/*import java.nio.charset.StandardCharsets;
import java.util.UUID;
*///?}

// The mod's attribute modifiers on an animal, each under a fixed id so applying again replaces it instead of adding
// another. A multiplier of 1 still leaves a modifier of 0 in place; remove takes it away. 1.20.1 keys modifiers by UUID,
// made from the same id every time.
public final class Modifiers {
    private Modifiers() {
    }

    //? if >=1.20.5 {
    // Saved with the animal, so the attribute isn't back at vanilla's value while it loads.
    public static void multiplyPermanent(Animal animal, Holder<Attribute> attribute, Identifier id, double multiplier) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance != null) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(id, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    // Not saved: the feature that adds it puts it back on every tick it applies.
    public static void multiplyTransient(Animal animal, Holder<Attribute> attribute, Identifier id, double multiplier) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance != null) {
            AttributeModifier current = instance.getModifier(id);
            if (current == null || current.amount() != multiplier - 1.0) {
                instance.addOrUpdateTransientModifier(new AttributeModifier(id, multiplier - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
            }
        }
    }

    public static boolean has(Animal animal, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = animal.getAttribute(attribute);
        return instance != null && instance.getModifier(id) != null;
    }

    public static void remove(Animal animal, Holder<Attribute> attribute, Identifier id) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }
    //?} else {
    /*public static void multiplyPermanent(Animal animal, Attribute attribute, Identifier id, double multiplier) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(uuid(id));
            instance.addPermanentModifier(new AttributeModifier(uuid(id), id.toString(), multiplier - 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    public static void multiplyTransient(Animal animal, Attribute attribute, Identifier id, double multiplier) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance != null) {
            AttributeModifier current = instance.getModifier(uuid(id));
            if (current == null || current.getAmount() != multiplier - 1.0) {
                instance.removeModifier(uuid(id));
                instance.addTransientModifier(new AttributeModifier(uuid(id), id.toString(), multiplier - 1.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
            }
        }
    }

    public static boolean has(Animal animal, Attribute attribute, Identifier id) {
        AttributeInstance instance = animal.getAttribute(attribute);
        return instance != null && instance.getModifier(uuid(id)) != null;
    }

    public static void remove(Animal animal, Attribute attribute, Identifier id) {
        AttributeInstance instance = animal.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(uuid(id));
        }
    }

    private static UUID uuid(Identifier id) {
        return UUID.nameUUIDFromBytes(id.toString().getBytes(StandardCharsets.UTF_8));
    }
    *///?}
}
