package net.modcrafters.minecraft.barnyardromance.core.data;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayerMP;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.network.AnimalSyncMessage;
import net.modcrafters.minecraft.barnyardromance.network.Channel;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// Reading and changing an animal's data on the server. Every change goes to the players tracking the animal, as the
// newer versions' synced attachments do; a player who starts tracking it later gets it then (see TraitEvents).
public final class AnimalStore {
    private AnimalStore() {
    }

    public static Optional<AnimalTraits> get(EntityAnimal animal) {
        return AnimalDataCapability.get(animal).traits();
    }

    public static void set(EntityAnimal animal, AnimalTraits traits) {
        AnimalData data = AnimalDataCapability.get(animal);
        if (traits.equals(data.traits().orElse(null))) {
            return;
        }
        data.setTraits(traits);
        sync(animal);
    }

    public static Optional<Pregnancy> pregnancy(EntityAnimal animal) {
        return AnimalDataCapability.get(animal).pregnancy();
    }

    // Null ends it.
    public static void setPregnancy(EntityAnimal animal, @Nullable Pregnancy pregnancy) {
        AnimalData data = AnimalDataCapability.get(animal);
        if (data.pregnancy().orElse(null) == pregnancy) {
            return;
        }
        data.setPregnancy(pregnancy);
        sync(animal);
    }

    public static void setAppliedScale(EntityAnimal animal, double scale) {
        AnimalData data = AnimalDataCapability.get(animal);
        if (data.appliedScale() != scale) {
            data.setAppliedScale(scale);
            sync(animal);
        }
    }

    // Both at once, in one message.
    public static void set(EntityAnimal animal, AnimalTraits traits, double appliedScale) {
        AnimalData data = AnimalDataCapability.get(animal);
        if (traits.equals(data.traits().orElse(null)) && data.appliedScale() == appliedScale) {
            return;
        }
        data.setTraits(traits);
        data.setAppliedScale(appliedScale);
        sync(animal);
    }

    public static void sync(EntityAnimal animal) {
        if (!animal.world.isRemote) {
            Channel.INSTANCE.sendToAllTracking(AnimalSyncMessage.of(animal), animal);
        }
    }

    public static void syncTo(EntityAnimal animal, EntityPlayerMP player) {
        Channel.INSTANCE.sendTo(AnimalSyncMessage.of(animal), player);
    }
}
