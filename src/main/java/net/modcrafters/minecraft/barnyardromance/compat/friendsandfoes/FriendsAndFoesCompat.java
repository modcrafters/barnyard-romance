package net.modcrafters.minecraft.barnyardromance.compat.friendsandfoes;

import net.modcrafters.minecraft.barnyardromance.compat.AnimalModCompat;
import net.modcrafters.minecraft.barnyardromance.core.config.MilkEntry;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults.Birth;

import java.util.List;

// Friends&Foes' moobloom is matched by id, so this does nothing without the mod. It is cattle: it gives milk and, with a
// bowl, suspicious stew by the barnyard's rules, and shearing it into a cow keeps its record (MoobloomConversionMixin).
// The mod's crab and penguin stay out.
public final class FriendsAndFoesCompat implements AnimalModCompat {
    public static final String MOOBLOOM = "friendsandfoes:moobloom";

    @Override
    public String name() {
        return "friends_and_foes";
    }

    @Override
    public String modId() {
        return "friendsandfoes";
    }

    @Override
    public List<SpeciesDefaults> species() {
        return List.of(SpeciesDefaults.of(MOOBLOOM).born(Birth.CATTLE).shearedInto("minecraft:cow").fighter()
                .milked(new MilkEntry("minecraft:bucket", "minecraft:milk_bucket", null)).givesStew().onLadder("moobloom"));
    }
}
