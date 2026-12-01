package net.modcrafters.minecraft.barnyardromance.breeding;

import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalSex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodyScale;
import net.modcrafters.minecraft.barnyardromance.core.animal.Constitution;
import net.modcrafters.minecraft.barnyardromance.core.animal.Modifiers;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.mixin.LlamaAccessor;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.equine.Llama;
import net.minecraft.world.entity.animal.wolf.Wolf;

import java.util.Optional;

// An animal's traits on the server: rolled the first time it joins a level, and its size put on its body when it joins
// and when it grows up (see BreedingFeature).
public final class TraitSetup {
    // Fixed IDs, so applying again replaces a wolf's modifiers instead of adding more.
    private static final Identifier WOLF_ATTACK = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "wolf_size_attack");
    private static final Identifier WOLF_HEALTH = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "wolf_size_health");
    private static final Identifier CONSTITUTION_HEALTH = Identifier.fromNamespaceAndPath(Constants.MOD_ID, "constitution_health");

    private TraitSetup() {
    }

    public static void rememberAndApply(Animal animal, boolean createIfMissing) {
        BarnyardConfig config = BarnyardConfig.current();
        String speciesId = AnimalSex.speciesId(animal);
        Optional<AnimalTraits> existing = Services.DATA.get(animal);
        if (!config.speciesEnabled(speciesId)) {
            existing.ifPresent(traits -> leaveVanilla(animal, traits));
            return;
        }
        Optional<AnimalTraits> resolved = createIfMissing
                ? TraitAssignment.ensure(existing, true, () -> roll(animal, config, speciesId))
                : existing;
        if (resolved.isEmpty()) {
            return;
        }
        SizeSettings size = config.sizeFor(speciesId);
        // An animal sized in another range moves to the same spot in this one (see SizeRanges.settled). A fresh roll has
        // no range yet, so it is stamped and saved here too.
        AnimalTraits settled = SizeRanges.settled(resolved.get(), size);
        if (settled != resolved.get()) {
            Services.DATA.set(animal, settled);
        }
        TraitAssignment.scaleToApply(settled, animal.isBaby())
                .ifPresent(scale -> applyScale(animal, scale));
        if (animal instanceof Wolf) {
            applyWolfStrength(animal, settled, size);
        }
        applyConstitution(animal, settled);
    }

    // A Frail or Hardy animal's maximum health, by its constitution (see Constitution). Most animals have none, and get no
    // modifier at all; one whose constitution went back to 1 loses it. A new maximum keeps the same share of health.
    private static void applyConstitution(Animal animal, AnimalTraits traits) {
        double factor = traits.get(Constitution.SLICE).factor();
        if (factor == 1.0 && !Modifiers.has(animal, Attributes.MAX_HEALTH, CONSTITUTION_HEALTH)) {
            return;
        }
        float maxBefore = animal.getMaxHealth();
        float share = animal.getHealth() / maxBefore;
        if (factor == 1.0) {
            Modifiers.remove(animal, Attributes.MAX_HEALTH, CONSTITUTION_HEALTH);
        } else {
            Modifiers.multiplyPermanent(animal, Attributes.MAX_HEALTH, CONSTITUTION_HEALTH, factor);
        }
        if (animal.getMaxHealth() != maxBefore) {
            animal.setHealth(share * animal.getMaxHealth());
        }
    }

    // An animal whose species was switched off keeps its traits, so switching it back on sizes it again, but its body goes
    // back to vanilla's: the scale the mod gave it is undone, unless something else has changed it since, and a wolf
    // loses the strength its size gave it.
    private static void leaveVanilla(Animal animal, AnimalTraits traits) {
        //? if >=1.20.5 {
        AttributeInstance scale = animal.getAttribute(Attributes.SCALE);
        if (scale != null && scale.getBaseValue() != 1.0 && Math.abs(scale.getBaseValue() - traits.scale()) < 1.0e-6) {
            scale.setBaseValue(1.0);
        }
        //?} else {
        /*// 1.20.1's size is the mod's own (BodyScale): nothing else can have changed it.
        BodyScale.set(animal, 1.0);
        *///?}
        if (animal instanceof Wolf) {
            float maxBefore = animal.getMaxHealth();
            float share = animal.getHealth() / maxBefore;
            Modifiers.remove(animal, Attributes.ATTACK_DAMAGE, WOLF_ATTACK);
            Modifiers.remove(animal, Attributes.MAX_HEALTH, WOLF_HEALTH);
            if (animal.getMaxHealth() != maxBefore) {
                animal.setHealth(share * animal.getMaxHealth());
            }
        }
        // Its constitution's health goes too, and comes back with the species (applyConstitution).
        applyConstitution(animal, traits.with(Constitution.SLICE, Constitution.ONE));
    }

    // A grown wolf bites and lasts by its size (see WolfStrength); a pup is a vanilla pup until it grows up. The modifiers
    // are saved with the wolf, so a big one's health is not cut down to vanilla's maximum while it loads.
    private static void applyWolfStrength(Animal animal, AnimalTraits traits, SizeSettings size) {
        boolean baby = animal.isBaby();
        Modifiers.multiplyPermanent(animal, Attributes.ATTACK_DAMAGE, WOLF_ATTACK, baby ? 1.0 : WolfStrength.attack(traits.scale(), size));
        float maxBefore = animal.getMaxHealth();
        float share = animal.getHealth() / maxBefore;
        Modifiers.multiplyPermanent(animal, Attributes.MAX_HEALTH, WOLF_HEALTH, baby ? 1.0 : WolfStrength.health(traits.scale(), size));
        // A new maximum keeps the same share of health: a wolf at full health stays full.
        if (animal.getMaxHealth() != maxBefore) {
            animal.setHealth(share * animal.getMaxHealth());
        }
    }

    private static AnimalTraits roll(Animal animal, BarnyardConfig config, String speciesId) {
        Sex sex = SexRoll.roll(animal.getRandom().nextDouble(), config.femaleRatio());
        SizeSettings size = config.sizeFor(speciesId);
        boolean trader = TraderLlamas.SPECIES.equals(speciesId) && animal instanceof Llama;
        double scale = trader
                ? ScaleRoll.rollWildTop(sex, size, animal.getRandom().nextDouble())
                : ScaleRoll.rollWild(sex, size, animal.getRandom().nextDouble());
        // Only a trader llama getting its first traits as an adult: a baby, or one that already has traits, is left alone.
        if (trader && !animal.isBaby()) {
            ((LlamaAccessor) animal).barnyardromance$setStrength(TraderLlamas.strength(animal.getRandom().nextDouble()));
        }
        // A baby met for the first time was just born (vanilla breeding, spawn eggs); a wild adult's age is unknown.
        long bornTick = animal.isBaby() ? animal.level().getGameTime() : -1L;
        return AnimalTraits.of(sex, scale).withBornTick(bornTick);
    }

    private static void applyScale(Animal animal, double scale) {
        BodyScale.set(animal, scale);
    }
}
