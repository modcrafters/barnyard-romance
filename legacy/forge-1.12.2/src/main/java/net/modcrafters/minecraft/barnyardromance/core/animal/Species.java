package net.modcrafters.minecraft.barnyardromance.core.animal;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.util.ResourceLocation;

// The species id the config and the rules know an animal by: its entity id, except that 1.12.2's ocelot, which is
// also its cat once tamed, follows the newer versions' cat (minecraft:cat), tamed or not.
public final class Species {
    public static final String CAT = "minecraft:cat";

    private Species() {
    }

    public static String id(EntityAnimal animal) {
        if (animal instanceof EntityOcelot) {
            return CAT;
        }
        ResourceLocation key = EntityList.getKey(animal);
        return key == null ? "unknown" : key.toString();
    }
}
