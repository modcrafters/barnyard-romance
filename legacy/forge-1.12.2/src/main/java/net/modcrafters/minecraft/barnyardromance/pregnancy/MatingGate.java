package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.entity.passive.EntityAnimal;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;

import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Whether two animals may mate, on top of vanilla's canMateWith. Vanilla's rules unless both are tracked: an animal
// whose species was switched off keeps what the mod saved on it, sex and pregnancy included, but none of it stops it
// mating.
public final class MatingGate {
    private MatingGate() {
    }

    public static boolean allows(EntityAnimal self, EntityAnimal partner) {
        try {
            Optional<AnimalTraits> selfTraits = Tracked.traits(self);
            Optional<AnimalTraits> partnerTraits = Tracked.traits(partner);
            if (!selfTraits.isPresent() || !partnerTraits.isPresent()) {
                return true;
            }
            Sex selfSex = selfTraits.get().sex();
            Sex partnerSex = partnerTraits.get().sex();
            // A tracked couple mates only as Courtship paired them.
            if (selfSex != partnerSex && !(selfSex == Sex.FEMALE ? Courtship.chosen(self, partner) : Courtship.chosen(partner, self))) {
                return false;
            }
            return MatingRules.canMate(
                    Optional.of(selfSex),
                    Optional.of(partnerSex),
                    AnimalStore.pregnancy(self).isPresent(),
                    AnimalStore.pregnancy(partner).isPresent(),
                    Familiarity.ready(selfTraits.get().get(CARE).familiarity()),
                    Familiarity.ready(partnerTraits.get().get(CARE).familiarity()));
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to check mating for {}, leaving vanilla rules in place", Species.id(self), exception);
            return true;
        }
    }
}
