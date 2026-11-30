package net.modcrafters.minecraft.barnyardromance.core.platform;

import net.minecraft.core.Holder;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import org.jspecify.annotations.Nullable;

import java.util.Optional;
import java.util.function.Supplier;

// The mod's own loader hooks: its milks and the loader's breeding event. Hearth Lib's IPlatformHelper has the rest.
public interface BarnyardPlatform {
    // Lets the loader veto or swap the first baby at conception. Null means the breeding was cancelled.
    default @Nullable AgeableMob onBabySpawn(Animal parentA, Animal parentB, @Nullable AgeableMob proposed) {
        return proposed;
    }

    // A milk that can't be placed, for barnyard_romance:<path>, with the name fluid.barnyard_romance.<path>. The caller
    // registers it. NeoForge gives it a fluid type of its own, which it registers itself.
    Fluid milkFluid(String path, Supplier<Item> bucket, int colour);

    // The loader's own cow milk, if it has one. NeoForge's needs switching on in the mod's constructor.
    default Optional<Holder<Fluid>> loaderMilk() {
        return Optional.empty();
    }
}
