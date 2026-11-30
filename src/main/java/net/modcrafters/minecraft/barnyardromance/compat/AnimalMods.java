package net.modcrafters.minecraft.barnyardromance.compat;

import net.modcrafters.minecraft.barnyardromance.compat.autumnity.AutumnityCompat;
import net.modcrafters.minecraft.barnyardromance.compat.environmental.EnvironmentalCompat;
import net.modcrafters.minecraft.barnyardromance.compat.friendsandfoes.FriendsAndFoesCompat;
import net.modcrafters.minecraft.barnyardromance.compat.meadow.MeadowCompat;
import net.modcrafters.minecraft.barnyardromance.compat.naturalist.NaturalistCompat;
import net.modcrafters.minecraft.barnyardromance.compat.untitledduckmod.UntitledDuckModCompat;

import java.util.List;

// Every supported animal mod, in the order they register. Adding a mod is a new compat.<modname> provider and a line here.
public final class AnimalMods {
    private AnimalMods() {
    }

    public static List<AnimalModCompat> all() {
        return List.of(
                new NaturalistCompat(),
                new UntitledDuckModCompat(),
                new FriendsAndFoesCompat(),
                new MeadowCompat(),
                new AutumnityCompat(),
                new EnvironmentalCompat()
        );
    }
}
