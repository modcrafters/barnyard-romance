package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.passive.EntityCow;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.config.AgeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;

// Age stages and old age on 1.12.2: the newer versions' BreedingGameTests on age.
public final class AgeScenarios {
    private AgeScenarios() {
    }

    @Scenario
    public static void oldAnimalsDieOfOldAge(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        long now = helper.world().getTotalWorldTime();
        AnimalStore.set(cow, TraitScenarios.traits(helper, cow).withBornTick(now));
        long deathAfter = AgeSettings.DEFAULTS.deathAfterTicks();

        helper.check(!AgeController.checkDeath(cow, now + deathAfter / 2), "a middle-aged cow died");
        helper.check(cow.isEntityAlive(), "a middle-aged cow is dead");
        helper.check(AgeController.checkDeath(cow, now + deathAfter * 2), "an ancient cow did not die");
        helper.check(!cow.isEntityAlive(), "an ancient cow is still alive");
        helper.checkEquals(AgeController.OLD_AGE, cow.getLastDamageSource(), "what the cow died of");
        helper.succeed();
    }

    @Scenario
    public static void animalsOfUnknownAgeNeverDie(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        helper.check(TraitScenarios.traits(helper, cow).bornTick() < 0L, "a wild cow has a birth tick");
        helper.check(!AgeController.checkDeath(cow, Long.MAX_VALUE / 2), "a cow of unknown age died");
        helper.check(cow.isEntityAlive(), "a cow of unknown age is dead");
        helper.succeed();
    }

    // The old stage needs a world older than old age; core's AgingTest covers it.
    @Scenario
    public static void aNewbornIsABabyThenYoung(ScenarioHelper helper) {
        EntityCow calf = helper.spawn(EntityCow.class, 4.5, 4.5);
        calf.setGrowingAge(-24000);
        long now = helper.world().getTotalWorldTime();
        AnimalStore.set(calf, TraitScenarios.traits(helper, calf).withBornTick(now));
        helper.checkEquals(AgeStage.BABY, AgeController.stage(calf), "a calf's stage");
        calf.setGrowingAge(0);
        helper.checkEquals(AgeStage.YOUNG, AgeController.stage(calf), "a cow just grown up");
        helper.check(!AgeController.allowsLove(calf), "a young cow can fall in love");
        helper.succeed();
    }
}
