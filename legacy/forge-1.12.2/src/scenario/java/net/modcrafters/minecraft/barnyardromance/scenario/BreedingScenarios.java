package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityXPOrb;
import net.minecraft.entity.passive.AbstractHorse;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityMule;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.pregnancy.MateTask;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyController;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyTime;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.SkippedTime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices.BREEDING;

// Breeding on 1.12.2: the newer versions' BreedingGameTests, where they apply, under the same names. Where they call
// vanilla's spawnChildFromBreeding, these call the mod's mating task's breed, which 1.12.2's animals breed by. Love and
// rest reach the synced traits on the animal's next tick here, so those checks wait a tick.
public final class BreedingScenarios {
    // Vanilla's rest after breeding. With no Vigour on 1.12.2 yet, fathers take it too.
    static final int VANILLA_REST = 6000;

    private BreedingScenarios() {
    }

    @Scenario
    public static void pigsConceiveALitterAndRest(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        long now = helper.world().getTotalWorldTime();
        mother.setInLove(null);
        father.setInLove(null);

        MateTask.breed(mother, father);

        Pregnancy pregnancy = pregnancy(helper, mother);
        helper.check(pregnancy.litterSize() >= 2 && pregnancy.litterSize() <= 4, "pig litter " + pregnancy.litterSize() + " is outside 2-4");
        helper.check(pregnancy.durationTicks() >= 30_000 && pregnancy.durationTicks() <= 36_000,
                "pig pregnancy " + pregnancy.durationTicks() + " is outside 30000-36000");
        helper.checkEquals(pregnancy.litterSize(), pregnancy.litter().size(), "the stored litter's size");
        helper.check(!AnimalStore.pregnancy(father).isPresent(), "the father became pregnant");
        assertResting(helper, mother, now);
        assertResting(helper, father, now);
        helper.check(!helper.entities(EntityXPOrb.class).isEmpty(), "breeding gave no XP");

        int litterSize = pregnancy.litterSize();
        AnimalStore.setPregnancy(mother, pregnancy.withConceivedAt(now - pregnancy.durationTicks()));
        helper.succeedWhen(() -> {
            helper.check(!AnimalStore.pregnancy(mother).isPresent(), "the mother is still pregnant");
            List<EntityPig> babies = babies(helper, EntityPig.class);
            helper.checkEquals(litterSize, babies.size(), "piglets born");
            for (EntityPig baby : babies) {
                helper.check(AnimalStore.get(baby).isPresent(), "a piglet was born without traits");
            }
        });
    }

    @Scenario
    public static void cowsCarryOneCalfForAboutThreeDays(ScenarioHelper helper) {
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);

        MateTask.breed(mother, father);

        Pregnancy pregnancy = pregnancy(helper, mother);
        helper.checkEquals(1, pregnancy.litterSize(), "the cow's litter");
        helper.check(pregnancy.durationTicks() >= 60_000 && pregnancy.durationTicks() <= 72_000,
                "cow pregnancy " + pregnancy.durationTicks() + " is outside 60000-72000");
        helper.succeed();
    }

    @Scenario
    public static void sameSexPairsMakeNothing(ScenarioHelper helper) {
        EntityCow first = male(helper, EntityCow.class);
        EntityCow second = male(helper, EntityCow.class);
        first.setInLove(null);
        second.setInLove(null);

        MateTask.breed(first, second);

        helper.check(!AnimalStore.pregnancy(first).isPresent() && !AnimalStore.pregnancy(second).isPresent(), "a same-sex pair conceived");
        helper.check(!first.isInLove() && !second.isInLove(), "a same-sex pair stayed in love");
        helper.check(helper.entities(EntityXPOrb.class).isEmpty(), "a same-sex pair gave XP");
        helper.runAfter(1, () -> {
            helper.check(traits(helper, first).get(BREEDING).loveUntil() < 0L && traits(helper, second).get(BREEDING).loveUntil() < 0L,
                    "love was not cleared on a same-sex pair");
            helper.succeed();
        });
    }

    @Scenario
    public static void unfamiliarAnimalsDoNotFallInLove(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        AnimalStore.set(cow, AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.fed(0.0, -1L)));

        cow.setInLove(null);

        helper.runAfter(1, () -> {
            helper.check(!cow.isInLove(), "an unfamiliar cow fell in love");
            helper.check(traits(helper, cow).get(BREEDING).loveUntil() < 0L, "love was recorded on an unfamiliar cow");
            helper.succeed();
        });
    }

    @Scenario
    public static void hurtingAnAnimalEndsItsLove(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        cow.setInLove(null);
        helper.runAfter(1, () -> {
            helper.check(traits(helper, cow).get(BREEDING).loveUntil() > helper.world().getTotalWorldTime(), "love mode was not recorded");
            cow.attackEntityFrom(DamageSource.GENERIC, 1.0F);
            helper.runAfter(1, () -> {
                helper.check(traits(helper, cow).get(BREEDING).loveUntil() < 0L, "love was not cleared after the cow was hurt");
                helper.succeed();
            });
        });
    }

    @Scenario(timeoutTicks = 400)
    public static void pigsInLoveBreedOnTheirOwn(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        male(helper, EntityPig.class);
        mother.setInLove(null);
        helper.succeedWhen(() -> {
            helper.check(AnimalStore.pregnancy(mother).isPresent(), "the pigs have not bred yet");
            helper.check(traits(helper, mother).get(BREEDING).cooldownUntil() > helper.world().getTotalWorldTime(), "the mother is not resting");
        });
    }

    // The father starts the mating, so the worn-out check has to find the mother on the other side.
    @Scenario
    public static void wornOutMothersRestWithoutConceiving(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        long now = helper.world().getTotalWorldTime();
        AnimalStore.set(mother, traits(helper, mother).with(BREEDING, traits(helper, mother).get(BREEDING).withFertility(0.1, now)));
        mother.setInLove(null);

        MateTask.breed(father, mother);

        helper.check(!AnimalStore.pregnancy(mother).isPresent(), "a worn-out mother conceived");
        helper.check(helper.entities(EntityXPOrb.class).isEmpty(), "a worn-out mating gave XP");
        assertResting(helper, mother, now);
        assertResting(helper, father, now);
        helper.succeed();
    }

    @Scenario
    public static void aBirthCostsTheMotherFertility(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        long now = helper.world().getTotalWorldTime();
        MateTask.breed(mother, father);
        Pregnancy pregnancy = pregnancy(helper, mother);

        AnimalStore.setPregnancy(mother, pregnancy.withConceivedAt(now - pregnancy.durationTicks()));
        helper.succeedWhen(() -> {
            helper.check(!AnimalStore.pregnancy(mother).isPresent(), "the mother is still pregnant");
            AnimalTraits traits = traits(helper, mother);
            helper.check(Math.abs(traits.get(BREEDING).fertility() - 0.75) < 1.0e-6, "the mother's fertility is " + traits.get(BREEDING).fertility() + ", not 0.75");
            helper.check(traits.get(BREEDING).fertilityTick() >= now, "the birth was not dated");
            helper.checkEquals("minecraft:pig", traits.get(BREEDING).lastBirthSpecies(), "what she last gave birth to");
            List<EntityPig> babies = babies(helper, EntityPig.class);
            helper.check(!babies.isEmpty(), "no piglets were born");
            for (EntityPig baby : babies) {
                AnimalTraits child = traits(helper, baby);
                helper.check(child.get(BREEDING).fertility() == 1.0, "a piglet was born with fertility " + child.get(BREEDING).fertility());
                helper.check(child.weight() >= 0.0 && child.weight() <= 1.0, "a piglet was born with weight " + child.weight());
                helper.check(child.bornTick() >= now, "a piglet was born with birth tick " + child.bornTick());
            }
        });
    }

    // Born this tick and already grown (spawned as an adult), so it is young for its growth time plus a day.
    @Scenario
    public static void youngAnimalsDoNotFallInLove(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        AnimalStore.set(cow, traits(helper, cow).withBornTick(helper.world().getTotalWorldTime()));
        helper.checkEquals(AgeStage.YOUNG, AgeController.stage(cow), "the cow's age");

        cow.setInLove(null);

        helper.runAfter(1, () -> {
            helper.check(!cow.isInLove(), "a young cow fell in love");
            helper.check(traits(helper, cow).get(BREEDING).loveUntil() < 0L, "love was recorded on a young cow");
            helper.succeed();
        });
    }

    @Scenario
    public static void calvesRememberBothParents(ScenarioHelper helper) {
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        MateTask.breed(mother, father);

        EntityAnimal calf = forceBirth(helper, mother).get(0);

        Lineage lineage = traits(helper, calf).lineage();
        helper.checkEquals(mother.getUniqueID(), lineage.mother(), "the calf's mother");
        helper.checkEquals(father.getUniqueID(), lineage.father(), "the calf's father");
        helper.checkEquals(-traits(helper, calf).growthTicks(), calf.getGrowingAge(), "the calf's growing age, by its own growth time");
        helper.succeed();
    }

    // /time add and sleeping move the overworld clock without the game time; a pregnancy counts that time too, and
    // putting the clock back doesn't take it away again.
    @Scenario
    public static void timeSkipMovesPregnanciesOn(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        long now = helper.world().getTotalWorldTime();
        AnimalStore.setPregnancy(cow, new Pregnancy(now, 66_000L, "minecraft:cow", 1.0, 1, 0.5, Growth.wild(), 0.5,
                Collections.emptyList(), PregnancyCare.NONE, null, SkippedTime.UNSEEN, null, null));
        PregnancyController.catchUp(cow);
        long before = helper.world().getWorldTime();
        helper.setClock(before + 24_000L);
        PregnancyController.catchUp(cow);
        helper.world().setWorldTime(before);
        PregnancyController.catchUp(cow);

        Pregnancy pregnancy = pregnancy(helper, cow);
        helper.checkEquals(66_000L - 24_000L, PregnancyTime.remainingTicks(now, pregnancy.conceivedAt(), pregnancy.durationTicks(), pregnancy.care()),
                "ticks left of 66000 once a day went by");
        helper.succeed();
    }

    @Scenario
    public static void aMuleIsSavedInItsOwnRange(ScenarioHelper helper) {
        EntityHorse mare = tamed(female(helper, EntityHorse.class));
        EntityDonkey jack = tamed(male(helper, EntityDonkey.class));
        MateTask.breed(mare, jack);

        EntityAnimal young = forceBirth(helper, mare).get(0);

        helper.check(young instanceof EntityMule, "a horse and a donkey had a " + young.getName());
        helper.checkEquals(BarnyardConfig.current().sizeFor("minecraft:mule"), traits(helper, young).sizeRange().orElse(null), "the mule's size range");
        helper.succeed();
    }

    // The litter is saved with her, and born from the save.
    @Scenario
    public static void aPregnancySurvivesSaveAndLoad(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        MateTask.breed(mother, father);
        Pregnancy before = pregnancy(helper, mother);
        NBTTagCompound saved = new NBTTagCompound();
        helper.check(mother.writeToNBTAtomically(saved), "the pig saves");
        mother.setDead();

        Entity loaded = EntityList.createEntityFromNBT(saved, helper.world());
        helper.check(loaded instanceof EntityPig, "the save loads as a pig");
        helper.world().spawnEntity(loaded);
        Pregnancy after = pregnancy(helper, (EntityPig) loaded);
        helper.checkEquals(before.litter(), after.litter(), "the saved litter");
        helper.checkEquals(father.getUniqueID(), after.fatherId(), "the father");
        helper.checkEquals(before.litterSize(), forceBirth(helper, (EntityPig) loaded).size(), "piglets born from the save");
        helper.succeed();
    }

    // With pregnancy off, a pair breeds the vanilla way: a baby at once, which still knows its parents.
    @Scenario
    public static void withPregnancyOffACalfIsBornAtOnce(ScenarioHelper helper) {
        helper.useConfig("{\"pregnancyEnabled\": false}");
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);

        MateTask.breed(mother, father);

        helper.check(!AnimalStore.pregnancy(mother).isPresent(), "the cow became pregnant");
        List<EntityCow> calves = babies(helper, EntityCow.class);
        helper.checkEquals(1, calves.size(), "calves born");
        Lineage lineage = traits(helper, calves.get(0)).lineage();
        helper.checkEquals(mother.getUniqueID(), lineage.mother(), "the calf's mother");
        helper.checkEquals(father.getUniqueID(), lineage.father(), "the calf's father");
        helper.succeed();
    }

    // Ends the mother's pregnancy now and returns the young that were born.
    static List<EntityAnimal> forceBirth(ScenarioHelper helper, EntityAnimal mother) {
        Pregnancy pregnancy = pregnancy(helper, mother);
        AnimalStore.setPregnancy(mother, pregnancy.withConceivedAt(helper.world().getTotalWorldTime() - pregnancy.durationTicks()));
        List<EntityAnimal> before = helper.entities(EntityAnimal.class);
        PregnancyController.catchUp(mother);
        List<EntityAnimal> young = new ArrayList<>(helper.entities(EntityAnimal.class));
        young.removeAll(before);
        helper.check(!young.isEmpty(), "no young were born");
        return young;
    }

    static <T extends EntityAnimal> List<T> babies(ScenarioHelper helper, Class<T> type) {
        List<T> babies = new ArrayList<>();
        for (T animal : helper.entities(type)) {
            if (animal.isChild()) {
                babies.add(animal);
            }
        }
        return babies;
    }

    static <T extends EntityAnimal> T female(ScenarioHelper helper, Class<T> type) {
        return withSex(helper, helper.spawn(type, 3.5, 4.5), Sex.FEMALE);
    }

    static <T extends EntityAnimal> T male(ScenarioHelper helper, Class<T> type) {
        return withSex(helper, helper.spawn(type, 5.5, 4.5), Sex.MALE);
    }

    // A fresh record of the sex, fully familiar, as the newer versions' tests give their animals.
    static <T extends EntityAnimal> T withSex(ScenarioHelper helper, T animal, Sex sex) {
        AnimalStore.set(animal, AnimalTraits.of(sex, 1.0).with(CARE, FamiliarityState.NONE.fed(1.0, -1L)));
        return animal;
    }

    static <T extends AbstractHorse> T tamed(T horse) {
        horse.setHorseTamed(true);
        return horse;
    }

    static AnimalTraits traits(ScenarioHelper helper, EntityAnimal animal) {
        return TraitScenarios.traits(helper, animal);
    }

    static Pregnancy pregnancy(ScenarioHelper helper, EntityAnimal mother) {
        if (!AnimalStore.pregnancy(mother).isPresent()) {
            helper.fail("the " + mother.getName() + " did not become pregnant");
        }
        return AnimalStore.pregnancy(mother).get();
    }

    // The rest after breeding: vanilla's age cooldown for the mother and none for the father, whose limit is his Vigour;
    // love cleared, and both mirrored into the synced traits.
    static void assertResting(ScenarioHelper helper, EntityAnimal parent, long now) {
        int rest = traits(helper, parent).sex() == Sex.MALE ? 0 : VANILLA_REST;
        helper.checkEquals(rest, parent.getGrowingAge(), "a parent's breeding rest");
        helper.check(!parent.isInLove(), "a parent is still in love");
        helper.check(traits(helper, parent).get(BREEDING).loveUntil() < 0L, "a parent still shows love");
        helper.checkEquals(now + rest, traits(helper, parent).get(BREEDING).cooldownUntil(), "the tick a parent rests until");
    }
}
