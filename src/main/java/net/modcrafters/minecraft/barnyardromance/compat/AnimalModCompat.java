package net.modcrafters.minecraft.barnyardromance.compat;

import net.modcrafters.minecraft.barnyardromance.core.Feature;
import net.modcrafters.minecraft.barnyardromance.core.FeatureRegistrar;
import net.modcrafters.minecraft.barnyardromance.core.config.SpeciesDefaults;

import java.util.List;

// One supported animal mod: its species and what each gets without a config entry. It does nothing without the mod,
// since everything is matched by id. Each one lives in compat.<modname>, with any mixins it needs beside it, and
// AnimalMods lists them all.
public interface AnimalModCompat extends Feature {
    // The mod's id, which is also its species' namespace.
    String modId();

    List<SpeciesDefaults> species();

    // The species tracked without a config entry or the included tag. All of them, unless the mod says otherwise.
    default List<String> trackedByDefault() {
        return species().stream().map(SpeciesDefaults::speciesId).toList();
    }

    // Anything else the mod registers, such as milk entries for another mod's species.
    default void extras(FeatureRegistrar registrar) {
    }

    @Override
    default void register(FeatureRegistrar registrar) {
        registrar.trackedByDefault(trackedByDefault().toArray(String[]::new));
        registrar.species(species().toArray(SpeciesDefaults[]::new));
        extras(registrar);
    }
}
