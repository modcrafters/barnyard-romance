package net.modcrafters.minecraft.barnyardromance.breeding;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.ai.attributes.IAttribute;
import net.minecraft.entity.ai.attributes.IAttributeInstance;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityWolf;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodySize;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;

import java.nio.charset.StandardCharsets;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;

// An animal's traits on the server, as on the newer versions (TraitSetup there): rolled the first time it joins a
// world, settled into the config's current size range, and put on its body: its hitbox and drawn size by its applied
// scale, and a grown wolf's bite and health by its size.
public final class TraitSetup {
    private static final UUID WOLF_ATTACK = uuid("wolf_size_attack");
    private static final UUID WOLF_HEALTH = uuid("wolf_size_health");
    private static final UUID CONSTITUTION_HEALTH = uuid("constitution_health");

    private TraitSetup() {
    }

    public static void rememberAndApply(EntityAnimal animal, boolean createIfMissing) {
        BarnyardConfig config = BarnyardConfig.current();
        String speciesId = Species.id(animal);
        Optional<AnimalTraits> existing = AnimalStore.get(animal);
        if (!config.speciesEnabled(speciesId)) {
            if (existing.isPresent()) {
                leaveVanilla(animal);
            }
            return;
        }
        Optional<AnimalTraits> resolved = createIfMissing
                ? TraitAssignment.ensure(existing, true, () -> roll(animal, config, speciesId))
                : existing;
        if (!resolved.isPresent()) {
            return;
        }
        SizeSettings size = config.sizeFor(speciesId);
        AnimalTraits settled = SizeRanges.settled(resolved.get(), size);
        double applied = appliedScale(config, settled, animal.isChild());
        AnimalStore.set(animal, settled, applied);
        BodySize.keep(animal, applied);
        if (animal instanceof EntityWolf) {
            applyWolfStrength(animal, settled, size);
        }
        applyConstitution(animal, settled);
    }

    // A Frail or Hardy animal's maximum health, by its constitution. Most animals have none, and get no modifier at all.
    // A new maximum keeps the same share of health.
    private static void applyConstitution(EntityAnimal animal, AnimalTraits traits) {
        double factor = traits.get(CONSTITUTION);
        keepHealthShare(animal, () -> {
            if (factor == 1.0) {
                remove(animal, SharedMonsterAttributes.MAX_HEALTH, CONSTITUTION_HEALTH);
            } else {
                multiply(animal, SharedMonsterAttributes.MAX_HEALTH, CONSTITUTION_HEALTH, "constitution_health", factor);
            }
        });
    }

    // What the body is sized and drawn at: the animal's scale once grown, vanilla's for a baby, and vanilla's for all
    // when the server's config turns visible size off.
    public static double appliedScale(BarnyardConfig config, AnimalTraits traits, boolean baby) {
        return config.visibleSize() ? TraitAssignment.scaleToApply(traits, baby).orElse(1.0) : 1.0;
    }

    // A species switched off keeps its traits, so switching it back on sizes it again, but its body goes back to
    // vanilla's, and a wolf loses the strength its size gave it.
    private static void leaveVanilla(EntityAnimal animal) {
        AnimalStore.setAppliedScale(animal, 1.0);
        BodySize.keep(animal, 1.0);
        // Its constitution's health goes too, and comes back with the species.
        keepHealthShare(animal, () -> remove(animal, SharedMonsterAttributes.MAX_HEALTH, CONSTITUTION_HEALTH));
        if (animal instanceof EntityWolf) {
            keepHealthShare(animal, () -> {
                remove(animal, SharedMonsterAttributes.ATTACK_DAMAGE, WOLF_ATTACK);
                remove(animal, SharedMonsterAttributes.MAX_HEALTH, WOLF_HEALTH);
            });
        }
    }

    // A grown wolf bites and lasts by its size (WolfStrength); a pup is a vanilla pup until it grows up. A new maximum
    // health keeps the same share of health, so a wolf at full health stays full.
    public static void applyWolfStrength(EntityAnimal animal, AnimalTraits traits, SizeSettings size) {
        boolean baby = animal.isChild();
        multiply(animal, SharedMonsterAttributes.ATTACK_DAMAGE, WOLF_ATTACK, "wolf_size_attack",
                baby ? 1.0 : WolfStrength.attack(traits.scale(), size));
        keepHealthShare(animal, () -> multiply(animal, SharedMonsterAttributes.MAX_HEALTH, WOLF_HEALTH, "wolf_size_health",
                baby ? 1.0 : WolfStrength.health(traits.scale(), size)));
    }

    private static AnimalTraits roll(EntityAnimal animal, BarnyardConfig config, String speciesId) {
        Sex sex = SexRoll.roll(animal.getRNG().nextDouble(), config.femaleRatio());
        double scale = ScaleRoll.rollWild(sex, config.sizeFor(speciesId), animal.getRNG().nextDouble());
        // A baby met for the first time was just born (vanilla breeding, spawn eggs); a wild adult's age is unknown.
        long bornTick = animal.isChild() ? animal.world.getTotalWorldTime() : -1L;
        return AnimalTraits.of(sex, scale).withBornTick(bornTick);
    }

    private static void multiply(EntityAnimal animal, IAttribute attribute, UUID id, String name, double multiplier) {
        IAttributeInstance instance = animal.getEntityAttribute(attribute);
        if (instance == null) {
            return;
        }
        AttributeModifier current = instance.getModifier(id);
        if (current != null && current.getAmount() == multiplier - 1.0) {
            return;
        }
        instance.removeModifier(id);
        // Operation 2 multiplies the total, as ADD_MULTIPLIED_TOTAL does on the newer versions.
        instance.applyModifier(new AttributeModifier(id, "barnyard_romance:" + name, multiplier - 1.0, 2));
    }

    private static void remove(EntityAnimal animal, IAttribute attribute, UUID id) {
        IAttributeInstance instance = animal.getEntityAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    private static void keepHealthShare(EntityAnimal animal, Runnable change) {
        float maxBefore = animal.getMaxHealth();
        float share = animal.getHealth() / maxBefore;
        change.run();
        if (animal.getMaxHealth() != maxBefore) {
            animal.setHealth(share * animal.getMaxHealth());
        }
    }

    private static UUID uuid(String name) {
        return UUID.nameUUIDFromBytes(("barnyard_romance:" + name).getBytes(StandardCharsets.UTF_8));
    }
}
