package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.ai.attributes.AttributeModifier;
import net.minecraft.entity.monster.EntityPolarBear;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.TraitSetup;
import net.modcrafters.minecraft.barnyardromance.breeding.WolfStrength;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;

import java.util.Optional;
import java.util.UUID;

// Sex, size and the hitbox on 1.12.2: the newer versions' BodySizeGameTests and BreedingGameTests, where they apply.
public final class TraitScenarios {
    private TraitScenarios() {
    }

    @Scenario
    public static void anAnimalGetsTraitsWhenItJoins(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        AnimalTraits traits = traits(helper, cow);
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        double base = traits.sex() == Sex.FEMALE ? size.femaleScale() : size.maleScale();
        helper.check(Math.abs(traits.scale() - base) <= size.variation() + 1.0e-9,
                "the cow's scale " + traits.scale() + " is within its range " + size);
        helper.checkEquals(Optional.of(size), traits.sizeRange(), "the range the cow was sized in");
        helper.checkEquals(-1L, traits.bornTick(), "a wild adult's birth tick");
        helper.succeed();
    }

    @Scenario
    public static void aBigCowHasABigHitbox(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        // A cow's own width: it was already sized by its rolled scale when it joined.
        float vanillaWidth = cow.ageWidth;
        setScale(cow, 1.3);
        helper.runAfter(1, () -> {
            helper.checkEquals(1.3, AnimalDataCapability.get(cow).appliedScale(), "the cow's applied scale");
            helper.check(Math.abs(cow.width - vanillaWidth * 1.3F) < 1.0e-4F, "the cow is " + cow.width + " wide, not " + vanillaWidth * 1.3F);
            helper.succeed();
        });
    }

    @Scenario
    public static void aCalfKeepsVanillasBabySize(ScenarioHelper helper) {
        EntityCow calf = helper.spawn(EntityCow.class, 4.5, 4.5);
        calf.setGrowingAge(-24000);
        setScale(calf, 1.3);
        helper.runAfter(1, () -> {
            helper.checkEquals(1.0, AnimalDataCapability.get(calf).appliedScale(), "a calf's applied scale");
            helper.check(Math.abs(calf.width - calf.ageWidth * 0.5F) < 1.0e-4F, "the calf is " + calf.width + " wide, vanilla's half width");
            helper.succeed();
        });
    }

    @Scenario
    public static void aCalfGrowsIntoItsSize(ScenarioHelper helper) {
        EntityCow calf = helper.spawn(EntityCow.class, 4.5, 4.5);
        calf.setGrowingAge(-24000);
        setScale(calf, 1.3);
        helper.runAfter(2, () -> calf.setGrowingAge(0));
        helper.succeedWhen(() -> {
            helper.check(!calf.isChild(), "the calf has grown up");
            helper.check(calf.isEntityAlive(), "the calf is dead");
            helper.checkEquals(1.3, AnimalDataCapability.get(calf).appliedScale(), "the grown cow's applied scale (age "
                    + calf.getGrowingAge() + ", traits " + AnimalStore.get(calf) + ")");
            helper.check(Math.abs(calf.width - calf.ageWidth * 1.3F) < 1.0e-4F, "the grown cow is " + calf.width + " wide");
        });
    }

    @Scenario
    public static void traitsSurviveSaveAndLoad(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        AnimalTraits before = traits(helper, cow).withLineage(new net.modcrafters.minecraft.barnyardromance.core.animal.Lineage(
                UUID.randomUUID(), UUID.randomUUID())).withGrowthTicks(12345).withWeight(0.8).withBornTick(77L);
        AnimalStore.set(cow, before);
        NBTTagCompound saved = new NBTTagCompound();
        helper.check(cow.writeToNBTAtomically(saved), "the cow saves");
        Entity loaded = EntityList.createEntityFromNBT(saved, helper.world());
        helper.check(loaded instanceof EntityCow, "the save loads as a cow");
        helper.checkEquals(Optional.of(before), AnimalStore.get((EntityAnimal) loaded), "the loaded cow's traits");
        helper.succeed();
    }

    @Scenario
    public static void anAnimalSavedWithoutDataGetsTraitsOnLoad(ScenarioHelper helper) {
        EntityCow cow = new EntityCow(helper.world());
        cow.setLocationAndAngles(helper.pos(4, 0, 4).getX() + 0.5, helper.pos(4, 0, 4).getY(), helper.pos(4, 0, 4).getZ() + 0.5, 0.0F, 0.0F);
        NBTTagCompound saved = new NBTTagCompound();
        helper.check(cow.writeToNBTAtomically(saved), "the cow saves");
        saved.removeTag("ForgeCaps");
        Entity loaded = EntityList.createEntityFromNBT(saved, helper.world());
        helper.check(loaded instanceof EntityCow, "the save loads as a cow");
        helper.checkEquals(Optional.empty(), AnimalStore.get((EntityAnimal) loaded), "the traits before it joins");
        helper.world().spawnEntity(loaded);
        helper.check(AnimalStore.get((EntityAnimal) loaded).isPresent(), "the cow has traits once it joins");
        helper.succeed();
    }

    @Scenario
    public static void anUntrackedAnimalIsLeftAlone(ScenarioHelper helper) {
        EntityPolarBear bear = helper.spawn(EntityPolarBear.class, 4.5, 4.5);
        helper.runAfter(1, () -> {
            helper.checkEquals(Optional.empty(), AnimalStore.get(bear), "an untracked polar bear's traits");
            helper.checkEquals(1.0, AnimalDataCapability.get(bear).appliedScale(), "its applied scale");
            helper.check(Math.abs(bear.width - bear.ageWidth) < 1.0e-4F, "it is vanilla's width");
            helper.succeed();
        });
    }

    @Scenario
    public static void excludedSpeciesKeepTheirTraits(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        setScale(cow, 1.3);
        AnimalTraits before = traits(helper, cow);
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"exclude\": [\"minecraft:cow\"]}"));
            TraitSetup.rememberAndApply(cow, true);
            helper.checkEquals(1.0, AnimalDataCapability.get(cow).appliedScale(), "an excluded cow's applied scale");
        } finally {
            BarnyardConfig.set(config);
        }
        helper.checkEquals(Optional.of(before), AnimalStore.get(cow), "the excluded cow's traits");
        TraitSetup.rememberAndApply(cow, true);
        helper.checkEquals(1.3, AnimalDataCapability.get(cow).appliedScale(), "the cow's applied scale once it's back");
        helper.succeed();
    }

    @Scenario
    public static void animalsFollowASizeRangeChange(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        AnimalStore.set(cow, AnimalTraits.of(Sex.MALE, 1.16).withSizeRange(new SizeSettings(0.8, 1.2, 0.1)));
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"femaleScale\": 0.87, \"maleScale\": 1.13, \"scaleVariation\": 0.1}"));
            TraitSetup.rememberAndApply(cow, false);
        } finally {
            BarnyardConfig.set(config);
        }
        AnimalTraits traits = traits(helper, cow);
        helper.check(Math.abs(traits.scale() - 1.09) < 1.0e-9, "the bull's scale is " + traits.scale() + ", not 1.09");
        helper.checkEquals(Optional.of(new SizeSettings(0.87, 1.13, 0.1)), traits.sizeRange(), "the bull's range");
        helper.check(Math.abs(cow.width - cow.ageWidth * 1.09F) < 1.0e-4F, "the bull is " + cow.width + " wide");
        helper.succeed();
    }

    @Scenario
    public static void aBigWolfBitesHarder(ScenarioHelper helper) {
        EntityWolf wolf = helper.spawn(EntityWolf.class, 4.5, 4.5);
        AnimalTraits traits = traits(helper, wolf).withScale(1.3);
        AnimalStore.set(wolf, traits);
        TraitSetup.rememberAndApply(wolf, false);
        SizeSettings size = traits.sizeRange().get();
        AttributeModifier attack = wolf.getEntityAttribute(SharedMonsterAttributes.ATTACK_DAMAGE).getModifier(
                UUID.nameUUIDFromBytes("barnyard_romance:wolf_size_attack".getBytes(java.nio.charset.StandardCharsets.UTF_8)));
        helper.check(attack != null, "the wolf has a size modifier on its bite");
        helper.check(Math.abs(attack.getAmount() - (WolfStrength.attack(1.3, size) - 1.0)) < 1.0e-9,
                "the bite modifier is " + attack.getAmount());
        helper.check(WolfStrength.attack(1.3, size) > 1.0, "a big wolf's bite is stronger than vanilla's");
        helper.checkEquals(wolf.getMaxHealth(), wolf.getHealth(), "the wolf is still at full health");
        helper.succeed();
    }

    @Scenario
    public static void visibleSizeOffKeepsVanillaBodies(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        setScale(cow, 1.3);
        BarnyardConfig config = BarnyardConfig.current();
        try {
            BarnyardConfig.set(BarnyardConfig.parse("{\"visibleSize\": false}"));
            TraitSetup.rememberAndApply(cow, false);
            helper.checkEquals(1.0, AnimalDataCapability.get(cow).appliedScale(), "the applied scale with visible size off");
            helper.check(Math.abs(cow.width - cow.ageWidth) < 1.0e-4F, "the cow is vanilla's width");
            helper.checkEquals(1.3, traits(helper, cow).scale(), "the cow keeps its own scale");
        } finally {
            BarnyardConfig.set(config);
        }
        helper.succeed();
    }

    static AnimalTraits traits(ScenarioHelper helper, EntityAnimal animal) {
        Optional<AnimalTraits> traits = AnimalStore.get(animal);
        helper.check(traits.isPresent(), animal.getName() + " has no traits");
        return traits.get();
    }

    // The animal at a given scale, in the config's current range, applied to its body.
    static void setScale(EntityAnimal animal, double scale) {
        AnimalTraits traits = AnimalStore.get(animal).get();
        AnimalStore.set(animal, traits.withScale(scale));
        TraitSetup.rememberAndApply(animal, false);
    }
}
