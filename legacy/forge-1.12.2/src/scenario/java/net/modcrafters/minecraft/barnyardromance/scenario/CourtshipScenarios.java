package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.MatingGate;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.rivalry.Courtship;

import java.util.Locale;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.tamed;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.withSex;

// Courtship on 1.12.2: the newer versions' CourtshipGameTests that don't need fights or Vigour, under the same names.
// Only females fall in love, and the closest male who can walk to her is chosen and quietly put in love for her.
public final class CourtshipScenarios {
    private CourtshipScenarios() {
    }

    @Scenario
    public static void aFedMaleDoesNotFallInLove(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        helper.rightClick(helper.player(), bull, new ItemStack(Items.WHEAT));

        helper.check(traits(helper, bull).get(CARE).lastFedTick() >= 0L, "the bull didn't eat");
        helper.check(!bull.isInLove(), "a fed bull fell in love");
        helper.succeed();
    }

    @Scenario(timeoutTicks = 400)
    public static void aFemaleInLoveIsMatchedWithOneMale(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityCow bull = male(helper, EntityCow.class);
        cow.setInLove(null);

        helper.succeedWhen(() -> assertFather(helper, cow, bull));
    }

    // A female fed into love is courted at once.
    @Scenario(timeoutTicks = 400)
    public static void aFemaleFedIntoLoveIsCourted(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityCow bull = male(helper, EntityCow.class);
        helper.once(() -> cow.onGround && bull.onGround, () -> {
            helper.rightClick(helper.player(), cow, new ItemStack(Items.WHEAT));
            helper.check(cow.isInLove(), "the fed cow isn't in love");
            helper.check(Courtship.chosen(cow, bull), "the bull wasn't chosen the moment she fell in love");
        });

        helper.succeedWhen(() -> assertFather(helper, cow, bull));
    }

    @Scenario(timeoutTicks = 300)
    public static void aFenceKeepsAMaleOut(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityCow bull = male(helper, EntityCow.class);
        helper.once(() -> bull.onGround, () -> {
            fenceAround(helper, bull);
            cow.setInLove(null);
            helper.runAfter(200, () -> {
                helper.check(!AnimalStore.pregnancy(cow).isPresent(), "a bull behind a fence made the cow pregnant: the bull at "
                        + new BlockPos(bull) + ", the cow at " + new BlockPos(cow));
                helper.check(!Courtship.chosen(cow, bull), "a bull behind a fence was chosen");
                helper.succeed();
            });
        });
    }

    // He rests after his first mating (1.12.2 has no Vigour yet), so only the cow he was chosen for gets his calf; while
    // he's hers, the other can't mate with him.
    @Scenario(timeoutTicks = 400)
    public static void aMaleOnlyMatesTheFemaleHeWasChosenFor(ScenarioHelper helper) {
        EntityCow first = female(helper, EntityCow.class);
        EntityCow second = withSex(helper, helper.spawn(EntityCow.class, 3.5, 6.5), Sex.FEMALE);
        EntityCow bull = male(helper, EntityCow.class);
        first.setInLove(null);
        second.setInLove(null);

        everyTick(helper, () -> {
            if (Courtship.chosen(first, bull)) {
                helper.check(!MatingGate.allows(second, bull) && !MatingGate.allows(bull, second), "the second cow can mate a bull chosen for the first");
            }
            if (Courtship.chosen(second, bull)) {
                helper.check(!MatingGate.allows(first, bull), "the first cow can mate a bull chosen for the second");
            }
        });
        helper.succeedWhen(() -> {
            boolean firstHas = AnimalStore.pregnancy(first).isPresent();
            boolean secondHas = AnimalStore.pregnancy(second).isPresent();
            helper.check(firstHas || secondHas, "neither cow is pregnant");
            helper.check(!(firstHas && secondHas), "a resting bull mated both cows");
            assertFather(helper, firstHas ? first : second, bull);
        });
    }

    @Scenario(timeoutTicks = 400)
    public static void horsesBreedByCourtship(ScenarioHelper helper) {
        EntityHorse mare = tamed(female(helper, EntityHorse.class));
        EntityHorse stallion = tamed(male(helper, EntityHorse.class));
        mare.setInLove(null);

        helper.succeedWhen(() -> assertFather(helper, mare, stallion));
    }

    // Wolves don't fight: the closer male gets her and the other is left alone. She falls in love only once all three
    // have landed, so the choice is made there and then, with every path open.
    @Scenario(timeoutTicks = 400)
    public static void petsTakeTheClosestMale(ScenarioHelper helper) {
        // Close by, or the wolves' follow-owner task keeps them from mating.
        EntityPlayer owner = helper.playerInWorld();
        owner.setPosition(helper.pos(4, 0, 6).getX() + 0.5, helper.pos(0, 0, 0).getY(), helper.pos(4, 0, 6).getZ() + 0.5);
        EntityWolf female = tame(female(helper, EntityWolf.class), owner);
        EntityWolf near = tame(male(helper, EntityWolf.class), owner);
        EntityWolf far = tame(withSex(helper, helper.spawn(EntityWolf.class, 7.5, 4.5), Sex.MALE), owner);
        boolean[] inLove = {false};

        helper.once(() -> female.onGround && near.onGround && far.onGround, () -> {
            female.setInLove(null);
            Courtship.start(female);
            inLove[0] = true;
            helper.check(Courtship.chosen(female, near), "the near wolf wasn't chosen the moment she fell in love: near "
                    + blocks(near, female) + " blocks off, far " + blocks(far, female) + ", far chosen " + Courtship.chosen(female, far));
        });
        everyTick(helper, () -> helper.check(!(inLove[0] && Courtship.chosen(female, far)), "the far wolf was chosen instead: near "
                + blocks(near, female) + " blocks off, alive " + near.isEntityAlive() + ", in love " + near.isInLove() + "; far "
                + blocks(far, female) + " blocks off"));

        helper.succeedWhen(() -> {
            helper.check(inLove[0], "the wolves haven't landed");
            assertFather(helper, female, near);
        });
    }

    // The mating task only looks 8 blocks for a partner, but a male up to matingRange (16) away can be chosen, so he
    // has to come to her. She stands still here, and he starts across the pen, more than 8 blocks off.
    @Scenario(timeoutTicks = 400, plotSize = 11)
    public static void aChosenMaleWalksToAFarFemale(ScenarioHelper helper) {
        EntityCow cow = withSex(helper, helper.spawn(EntityCow.class, 1.5, 1.5), Sex.FEMALE);
        EntityCow bull = withSex(helper, helper.spawn(EntityCow.class, 9.5, 9.5), Sex.MALE);
        helper.once(() -> bull.onGround && cow.onGround, () -> {
            cow.setNoAI(true);
            helper.check(bull.getDistance(cow) > 8.0, "the bull starts only " + bull.getDistance(cow) + " blocks off");
            cow.setInLove(null);
        });

        helper.succeedWhen(() -> {
            helper.check(AnimalStore.pregnancy(cow).isPresent(), "the cow isn't pregnant: the bull " + blocks(bull, cow) + " blocks off, chosen "
                    + Courtship.chosen(cow, bull) + ", in love " + bull.isInLove() + ", path " + bull.getNavigator().getPath()
                    + "; the cow in love " + cow.isInLove() + ", on ground " + cow.onGround);
            assertFather(helper, cow, bull);
        });
    }

    static void assertFather(ScenarioHelper helper, EntityAnimal mother, EntityAnimal father) {
        Pregnancy pregnancy = AnimalStore.pregnancy(mother).orElse(null);
        helper.check(pregnancy != null, "the " + mother.getName() + " isn't pregnant");
        UUID fatherId = pregnancy.fatherId();
        helper.check(father.getUniqueID().equals(fatherId), "the father is " + fatherId + ", not the expected " + father.getUniqueID());
    }

    // A check run every tick until the scenario ends; a failure fails it.
    static void everyTick(ScenarioHelper helper, Runnable check) {
        helper.runAfter(1, () -> {
            check.run();
            everyTick(helper, check);
        });
    }

    // Owned and standing: vanilla never lets a sitting wolf mate.
    private static EntityWolf tame(EntityWolf wolf, EntityPlayer owner) {
        wolf.setTamedBy(owner);
        wolf.getAISit().setSitting(false);
        wolf.setSitting(false);
        return wolf;
    }

    private static String blocks(EntityAnimal male, EntityAnimal female) {
        return String.format(Locale.ROOT, "%.1f", male.getDistance(female));
    }

    // A fence cell two high around the block the animal stands in, so it can't walk out.
    static void fenceAround(ScenarioHelper helper, EntityAnimal animal) {
        BlockPos at = new BlockPos(animal);
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                if (dx != 0 || dz != 0) {
                    helper.world().setBlockState(at.add(dx, 0, dz), Blocks.OAK_FENCE.getDefaultState());
                    helper.world().setBlockState(at.add(dx, 1, dz), Blocks.OAK_FENCE.getDefaultState());
                }
            }
        }
    }
}
