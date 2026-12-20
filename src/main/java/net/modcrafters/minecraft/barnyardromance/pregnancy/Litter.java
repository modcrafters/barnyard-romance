package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.GameLogger;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
//? if >=1.21.6 {
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
//?}

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class Litter {
    // Set while the breeding event for a litter the mod conceives is posted, so listeners can tell it from a vanilla
    // breeding.
    private static final ThreadLocal<Boolean> CONCEIVING = new ThreadLocal<>();

    private Litter() {
    }

    // Whether the breeding event being posted now is for a litter the mod is conceiving, and so the mod sets its size.
    public static boolean conceiving() {
        return Boolean.TRUE.equals(CONCEIVING.get());
    }

    // Empty means the loader cancelled the breeding (NeoForge BabyEntitySpawnEvent), so there is no pregnancy.
    public static Optional<List<CompoundTag>> conceive(Animal mother, Animal father, ServerLevel level, int size) {
        List<CompoundTag> litter = new ArrayList<>();
        for (int i = 0; i < size; i++) {
            AgeableMob baby;
            try {
                baby = mother.getBreedOffspring(level, father);
            } catch (RuntimeException exception) {
                Constants.LOG.warn("Failed to conceive a {} offspring, it will take after its mother", AnimalSex.speciesId(mother), exception);
                baby = null;
            }
            if (i == 0) {
                AgeableMob proposed = baby;
                CONCEIVING.set(Boolean.TRUE);
                try {
                    baby = Services.BARNYARD.onBabySpawn(mother, father, proposed);
                } finally {
                    CONCEIVING.remove();
                }
                // A listener that cancels, or swaps a real baby for nothing, stops the pregnancy.
                if (baby == null && proposed != null) {
                    return Optional.empty();
                }
            }
            try {
                if (baby == null) {
                    continue;
                }
                baby.setBaby(true);
                //? if >=1.21.6 {
                try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(baby.problemPath(), GameLogger.LOG)) {
                    TagValueOutput output = TagValueOutput.createWithContext(reporter, level.registryAccess());
                    if (baby.save(output)) {
                        CompoundTag tag = output.buildResult();
                        tag.remove(Entity.TAG_UUID);
                        litter.add(tag);
                    }
                }
                //?} else {
                /*CompoundTag tag = new CompoundTag();
                if (baby.save(tag)) {
                    tag.remove(Entity.UUID_TAG);
                    litter.add(tag);
                }
                *///?}
            } catch (RuntimeException exception) {
                Constants.LOG.warn("Failed to conceive a {} offspring, it will take after its mother", AnimalSex.speciesId(mother), exception);
            }
        }
        return Optional.of(litter);
    }

    public static Optional<AgeableMob> deliver(Animal mother, ServerLevel level, List<CompoundTag> litter, int index) {
        if (index < litter.size()) {
            Optional<AgeableMob> stored = load(level, litter.get(index));
            if (stored.isPresent()) {
                return stored;
            }
            Constants.LOG.warn("Could not load a stored {} offspring, it will take after its mother", AnimalSex.speciesId(mother));
        }
        return Optional.ofNullable(mother.getBreedOffspring(level, mother));
    }

    private static Optional<AgeableMob> load(ServerLevel level, CompoundTag tag) {
        //? if >=1.21.6 {
        try (ProblemReporter.ScopedCollector reporter = new ProblemReporter.ScopedCollector(GameLogger.LOG)) {
            return EntityType.create(
                            TagValueInput.create(reporter, level.registryAccess(), tag),
                            level,
                            new EntitySpawnRequest(EntitySpawnReason.BREEDING, false)
                    )
        //?} else {
        /*try {
            return EntityType.create(tag, level)
        *///?}
                    .filter(AgeableMob.class::isInstance)
                    .map(AgeableMob.class::cast);
        } catch (RuntimeException exception) {
            Constants.LOG.warn("Failed to load a stored offspring", exception);
            return Optional.empty();
        }
    }
}
