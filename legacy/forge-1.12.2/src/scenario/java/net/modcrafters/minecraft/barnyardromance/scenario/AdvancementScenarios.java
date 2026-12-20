package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.CriterionProgress;
import net.minecraft.advancements.PlayerAdvancements;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityDonkey;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.ObfuscationReflectionHelper;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.advancement.CreditData;
import net.modcrafters.minecraft.barnyardromance.advancement.CreditLedger;
import net.modcrafters.minecraft.barnyardromance.advancement.Grants;
import net.modcrafters.minecraft.barnyardromance.advancement.SpeciesTrackedCondition;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.Hatching;
import net.modcrafters.minecraft.barnyardromance.eggs.ThrownFertilizedEgg;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEgg;
import net.modcrafters.minecraft.barnyardromance.familiarity.Familiarity;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.pregnancy.MateTask;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.rivalry.Fights;

import org.jspecify.annotations.Nullable;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.forceBirth;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.pregnancy;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.clock;

// The advancement tab on 1.12.2: the newer versions' AdvancementGameTests, under the same names, and 1.12.2's own files.
// Forge never gives a fake player an advancement, so these use players who are really logged in.
public final class AdvancementScenarios {
    private AdvancementScenarios() {
    }

    // A wrong item, trigger or recipe name in a file only logs an error, and so does a missing parent.
    @Scenario
    public static void everyAdvancementFileLoads(ScenarioHelper helper) {
        List<String> names = files(helper);
        helper.check(names.size() > 30, "only " + names.size() + " advancement files were found");
        List<String> missing = names.stream()
                .filter(name -> advancement(helper, new ResourceLocation("barnyard_romance", name)) == null).collect(Collectors.toList());
        helper.check(missing.isEmpty(), "these advancements didn't load: " + missing);
        helper.succeed();
    }

    // The advancements in the mod's resources, by name; a file starting with _ is Forge's own business.
    private static List<String> files(ScenarioHelper helper) {
        URL url = BarnyardAdvancements.class.getResource("/assets/barnyard_romance/advancements");
        helper.check(url != null, "there are no advancement files");
        try {
            Path root = Paths.get(url.toURI());
            try (Stream<Path> files = Files.walk(root)) {
                return files.map(file -> root.relativize(file).toString().replace('\\', '/'))
                        .filter(name -> name.endsWith(".json") && !name.startsWith("_"))
                        .map(name -> name.substring(0, name.length() - ".json".length())).collect(Collectors.toList());
            }
        } catch (IOException | URISyntaxException exception) {
            throw new IllegalStateException(exception);
        }
    }

    // Any one of the items a recipe's advancement names puts the recipe in the recipe book.
    @Scenario
    public static void anIngredientUnlocksItsRecipe(ScenarioHelper helper) {
        EntityPlayerMP player = helper.onlinePlayer(4.5, 4.5);
        assertUnlocks(helper, player, new ItemStack(Items.SPECKLED_MELON), "golden_bran");
        assertUnlocks(helper, player, new ItemStack(Blocks.PLANKS, 1, 2), "wooden_pail");
        helper.succeed();
    }

    private static void assertUnlocks(ScenarioHelper helper, EntityPlayerMP player, ItemStack item, String name) {
        IRecipe recipe = CraftingManager.getRecipe(new ResourceLocation("barnyard_romance", name));
        helper.check(recipe != null, "there is no recipe " + name);
        helper.check(!player.getRecipeBook().isUnlocked(recipe), name + " was unlocked before the item was picked up");
        player.inventory.addItemStackToInventory(item.copy());
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.inventory);
        helper.check(player.getRecipeBook().isUnlocked(recipe), item + " didn't unlock " + name);
    }

    @Scenario
    public static void befriendingAWildAnimalEarnsTheRoot(ScenarioHelper helper) {
        EntityPlayerMP player = feeding(helper, Familiarity.threshold() - 0.01);
        helper.check(earned(helper, player, BarnyardAdvancements.ROOT), "befriending a cow didn't earn the root");
        helper.succeed();
    }

    @Scenario
    public static void feedingAnAlreadyFamiliarAnimalDoesNotEarnTheRoot(ScenarioHelper helper) {
        EntityPlayerMP player = feeding(helper, 0.8);
        helper.check(!earned(helper, player, BarnyardAdvancements.ROOT), "feeding a familiar cow earned the root");
        helper.succeed();
    }

    // Held while they were away, and given as they log in again.
    @Scenario
    public static void heldGrantsAreGivenAtLogin(ScenarioHelper helper) {
        EntityPlayerMP before = helper.onlinePlayer(4.5, 4.5);
        UUID id = before.getUniqueID();
        helper.logOut(before);
        Grants.grant(helper.server(), id, BarnyardAdvancements.ROOT);
        helper.check(!ledger(helper).held(id).isEmpty(), "a grant to a player who logged off isn't held");

        EntityPlayerMP back = helper.logIn(before.getGameProfile(), 4.5, 4.5);

        helper.check(earned(helper, back, BarnyardAdvancements.ROOT), "a held grant wasn't given at login");
        helper.check(ledger(helper).held(id).isEmpty(), "a grant given at login is still held");
        // The client shows no toast for anything in the first advancement packet, which resets its list.
        helper.check(!firstPacketPending(back), "a held grant went out in the login reset, with no toast");
        helper.succeed();
    }

    // Whether the next update the player gets is the reset one sent at login.
    private static boolean firstPacketPending(EntityPlayerMP player) {
        Boolean pending = ObfuscationReflectionHelper.getPrivateValue(PlayerAdvancements.class, player.getAdvancements(), "isFirstPacket");
        return pending;
    }

    @Scenario
    public static void grantingToAnOfflinePlayerHoldsIt(ScenarioHelper helper) {
        UUID offline = UUID.randomUUID();

        Grants.grant(helper.server(), offline, BarnyardAdvancements.ROOT);

        helper.checkEquals(Collections.singletonList(new CreditLedger.Held("barnyard_romance:barnyard/root", "done")),
                ledger(helper).held(offline), "what's held for an offline player");
        helper.succeed();
    }

    // The births and the grants held for players who are away come back from the world's save.
    @Scenario
    public static void theCreditSurvivesSaving(ScenarioHelper helper) {
        UUID breeder = UUID.randomUUID();
        UUID away = UUID.randomUUID();
        CreditData data = new CreditData("test");
        data.ledger().addBirths(breeder, "cow", 7);
        data.ledger().addBirths(breeder, "pig", 12);
        CreditLedger.Held held = new CreditLedger.Held("barnyard_romance:barnyard/root", "done");
        data.ledger().hold(away, held);

        CreditData loaded = new CreditData("test");
        loaded.readFromNBT(data.writeToNBT(new NBTTagCompound()));

        helper.checkEquals(7, loaded.ledger().births(breeder, "cow"), "cow births after saving and loading");
        helper.checkEquals(12, loaded.ledger().births(breeder, "pig"), "pig births after saving and loading");
        helper.checkEquals(Collections.singletonList(held), loaded.ledger().held(away), "the held grants after saving and loading");
        helper.succeed();
    }

    // Vanilla counts the pair at mating here. The birth counts too, so this takes the mating's away first.
    @Scenario
    public static void twoByTwoCountsACalfBornFromAPregnancy(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        EntityAnimal mother = bred(helper, EntityCow.class, breeder);
        breeder.getAdvancements().revokeCriterion(advancement(helper, BarnyardAdvancements.TWO_BY_TWO), "bred_cow");
        helper.check(!criterionDone(helper, breeder, BarnyardAdvancements.TWO_BY_TWO, "bred_cow"), "the mating still counts for Two by Two");

        forceBirth(helper, mother);

        helper.check(criterionDone(helper, breeder, BarnyardAdvancements.TWO_BY_TWO, "bred_cow"), "Two by Two didn't count the calf");
        helper.succeed();
    }

    @Scenario
    public static void matingEarnsABunInTheOven(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);

        bred(helper, EntityCow.class, breeder);

        helper.check(earned(helper, breeder, BarnyardAdvancements.BUN_IN_THE_OVEN), "mating didn't earn A Bun in the Oven");
        helper.check(!earned(helper, breeder, BarnyardAdvancements.SPECIAL_DELIVERY), "mating earned Special Delivery before the birth");
        helper.succeed();
    }

    @Scenario
    public static void aBirthEarnsSpecialDeliveryForTheBreeder(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        EntityPlayerMP bystander = helper.onlinePlayer(4.5, 7.5);

        forceBirth(helper, bred(helper, EntityCow.class, breeder));

        helper.check(earned(helper, breeder, BarnyardAdvancements.SPECIAL_DELIVERY), "the breeder didn't earn Special Delivery");
        helper.check(!earned(helper, bystander, BarnyardAdvancements.SPECIAL_DELIVERY), "a bystander earned Special Delivery");
        helper.succeed();
    }

    // The breeder fed her, logged off before the birth, and finds it all at the next login.
    @Scenario
    public static void offlineBreederIsCreditedAtLogin(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        UUID id = breeder.getUniqueID();
        EntityAnimal mother = bred(helper, EntityCow.class, breeder);
        helper.logOut(breeder);

        forceBirth(helper, mother);

        helper.checkEquals(1, ledger(helper).births(id, "cow"), "an offline breeder's cow births");
        List<CreditLedger.Held> held = ledger(helper).held(id);
        helper.check(held.contains(new CreditLedger.Held("barnyard_romance:barnyard/special_delivery", "done")),
                "Special Delivery isn't held for an offline breeder: " + held);
        helper.check(held.contains(new CreditLedger.Held("minecraft:husbandry/bred_all_animals", "bred_cow")),
                "Two by Two isn't held for an offline breeder: " + held);

        EntityPlayerMP back = helper.logIn(breeder.getGameProfile(), 4.5, 1.5);
        helper.check(earned(helper, back, BarnyardAdvancements.SPECIAL_DELIVERY), "Special Delivery wasn't given at login");
        helper.succeed();
    }

    // A player who feeds a cow into love and logs off before the bull reaches her is still her breeder; vanilla's
    // getLoveCause only finds players in the cow's world.
    @Scenario
    public static void aBreederWhoLeftBeforeMatingIsRemembered(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        mother.setInLove(breeder);
        helper.logOut(breeder);
        helper.check(mother.getLoveCause() == null, "vanilla still finds a breeder who left");

        MateTask.breed(mother, father);

        helper.checkEquals(breeder.getUniqueID(), pregnancy(helper, mother).breederId(), "the pregnancy's breeder");
        helper.succeed();
    }

    @Scenario
    public static void aPregnancyWithoutABreederCreditsNobody(ScenarioHelper helper) {
        EntityPlayerMP bystander = helper.onlinePlayer(4.5, 7.5);
        EntityAnimal mother = bred(helper, EntityCow.class, null);

        forceBirth(helper, mother);

        helper.check(!earned(helper, bystander, BarnyardAdvancements.SPECIAL_DELIVERY), "a bystander earned Special Delivery");
        helper.succeed();
    }

    @Scenario
    public static void pregnancyOffStillEarnsBoth(ScenarioHelper helper) {
        helper.useConfig("{\"pregnancyEnabled\": false}");
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        mother.setInLove(breeder);

        MateTask.breed(mother, father);

        helper.check(earned(helper, breeder, BarnyardAdvancements.BUN_IN_THE_OVEN), "vanilla breeding didn't earn A Bun in the Oven");
        helper.check(earned(helper, breeder, BarnyardAdvancements.SPECIAL_DELIVERY), "vanilla breeding didn't earn Special Delivery");
        helper.checkEquals(1, births(helper, breeder, "cow"), "the breeder's cow births");
        helper.succeed();
    }

    @Scenario
    public static void aGrandchildEarnsFamilyTree(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        EntityAnimal mother = bred(helper, EntityCow.class, breeder);
        AnimalStore.set(mother, traits(helper, mother).withLineage(new Lineage(UUID.randomUUID(), null)));

        forceBirth(helper, mother);

        helper.check(earned(helper, breeder, BarnyardAdvancements.FAMILY_TREE), "a grandchild didn't earn Family Tree");
        helper.succeed();
    }

    @Scenario
    public static void aCalfOfWildParentsIsNoFamilyTree(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);

        forceBirth(helper, bred(helper, EntityCow.class, breeder));

        helper.check(earned(helper, breeder, BarnyardAdvancements.SPECIAL_DELIVERY), "the calf earned nothing");
        helper.check(!earned(helper, breeder, BarnyardAdvancements.FAMILY_TREE), "a calf of wild parents earned Family Tree");
        helper.succeed();
    }

    @Scenario
    public static void tenPigletsEarnTheFirstPigStep(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);
        EntityAnimal mother = bred(helper, EntityPig.class, breeder);
        int litter = pregnancy(helper, mother).litterSize();
        ledger(helper).addBirths(breeder.getUniqueID(), "pig", 10 - litter);

        forceBirth(helper, mother);

        helper.checkEquals(10, births(helper, breeder, "pig"), "the breeder's pig births");
        helper.check(earned(helper, breeder, BarnyardAdvancements.ladder("pig", 10)), "ten piglets didn't earn the first pig step");
        helper.check(!earned(helper, breeder, BarnyardAdvancements.ladder("pig", 100)), "ten piglets earned the second pig step");
        helper.succeed();
    }

    @Scenario
    public static void aDonkeyFoalCountsForTheHorseLadder(ScenarioHelper helper) {
        EntityPlayerMP breeder = helper.onlinePlayer(4.5, 1.5);

        forceBirth(helper, bred(helper, EntityDonkey.class, breeder));

        helper.checkEquals(1, births(helper, breeder, "horse"), "horse births from a donkey foal");
        helper.succeed();
    }

    // Only ladders for animals 1.12.2 has are in the jar, so there's none for goats.
    @Scenario
    public static void laddersLoadForTrackedSpecies(ScenarioHelper helper) {
        helper.check(advancement(helper, BarnyardAdvancements.ladder("cow", 10)) != null, "the cow ladder isn't loaded");
        helper.check(advancement(helper, BarnyardAdvancements.ladder("pig", 100)) != null, "the pig ladder's second step isn't loaded");
        helper.check(advancement(helper, BarnyardAdvancements.ladder("horse", 10)) != null, "the horse ladder isn't loaded");
        helper.check(advancement(helper, BarnyardAdvancements.ladder("goat", 10)) == null, "the goat ladder is loaded");
        helper.succeed();
    }

    // Asks the condition itself: reloading the advancements would reload them under every other scenario's players.
    @Scenario
    public static void theConditionFollowsTheConfig(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:pig\": {\"enabled\": false}}}");
        helper.check(!SpeciesTrackedCondition.test(Collections.singletonList("minecraft:pig")), "the pig ladder would load with pigs switched off");
        helper.check(SpeciesTrackedCondition.test(Arrays.asList("minecraft:pig", "minecraft:cow")), "a ladder with one tracked species wouldn't load");
        helper.check(!SpeciesTrackedCondition.test(Collections.singletonList("barnyard_romance:not_a_species")), "an unregistered species is tracked");
        helper.succeed();
    }

    @Scenario
    public static void aBredEggHatchingCreditsPlayersNearby(ScenarioHelper helper) {
        EntityPlayerMP near = helper.onlinePlayer(2.5, 2.5);
        EntityPlayerMP far = helper.onlinePlayer(34.5, 4.5);
        BlockPos at = helper.pos(4, 0, 4);

        Hatching.hatch(helper.world(), EggScenarios.eggData(UUID.randomUUID(), UUID.randomUUID(), 0L), at.getX() + 0.5, at.getY(),
                at.getZ() + 0.5, helper.world().getTotalWorldTime());

        assertCountedChick(helper, near);
        helper.check(!earned(helper, far, BarnyardAdvancements.WHICH_CAME_FIRST), "a player 30 blocks away earned Which Came First?");
        helper.checkEquals(0, births(helper, far, "chicken"), "a player 30 blocks away's chicken births");
        helper.succeed();
    }

    @Scenario
    public static void aWildEggEarnsWhichCameFirstButNoLadder(ScenarioHelper helper) {
        EntityPlayerMP near = helper.onlinePlayer(2.5, 2.5);
        BlockPos at = helper.pos(4, 0, 4);

        Hatching.hatchWild(helper.world(), WildEgg.of("minecraft:chicken", ""), at.getX() + 0.5, at.getY(), at.getZ() + 0.5,
                helper.world().getTotalWorldTime());

        helper.check(earned(helper, near, BarnyardAdvancements.WHICH_CAME_FIRST), "a wild egg's hatching didn't earn Which Came First?");
        helper.checkEquals(0, births(helper, near, "chicken"), "chicken births from a wild egg");
        helper.check(!criterionDone(helper, near, BarnyardAdvancements.TWO_BY_TWO, "bred_chicken"), "a wild egg's chick counted for Two by Two");
        helper.succeed();
    }

    @Scenario(timeoutTicks = 100)
    public static void aThrownBredEggCounts(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"thrownHatchChance\": 1.0}}}}");
        EntityPlayerMP near = helper.onlinePlayer(4.5, 4.5);
        EggScenarios.drop(helper, new ThrownFertilizedEgg(helper.world(), near, EggScenarios.fertilized(helper, 5_000L)), 0);
        helper.succeedWhen(() -> {
            helper.check(!helper.entities(EntityChicken.class).isEmpty(), "the thrown egg hasn't hatched");
            assertCountedChick(helper, near);
        });
    }

    @Scenario
    public static void milkingAFamiliarCowEarnsUdderTrust(ScenarioHelper helper) {
        EntityCow cow = MilkScenarios.mother(helper, EntityCow.class, 0.5);
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);

        helper.rightClick(player, cow, new ItemStack(Items.BUCKET));

        helper.checkEquals(Items.MILK_BUCKET, player.getHeldItemMainhand().getItem(), "the bucket after milking");
        helper.check(earned(helper, player, BarnyardAdvancements.UDDER_TRUST), "milking a familiar cow didn't earn Udder Trust");
        helper.succeed();
    }

    @Scenario
    public static void handShearingEarnsFleeceNavidad(ScenarioHelper helper) {
        EntitySheep sheep = female(helper, EntitySheep.class);
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);

        helper.rightClick(player, sheep, new ItemStack(Items.SHEARS));

        helper.check(sheep.getSheared(), "the sheep wasn't sheared");
        helper.check(earned(helper, player, BarnyardAdvancements.FLEECE_NAVIDAD), "shearing a familiar sheep didn't earn Fleece Navidad");
        helper.succeed();
    }

    @Scenario
    public static void dispenserShearingCreditsNobody(ScenarioHelper helper) {
        EntitySheep sheep = female(helper, EntitySheep.class);
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);

        MilkScenarios.dispenseShears(helper, sheep);

        helper.check(sheep.getSheared(), "the dispenser didn't shear the sheep");
        helper.check(!earned(helper, player, BarnyardAdvancements.FLEECE_NAVIDAD), "a dispenser's shearing earned Fleece Navidad");
        helper.succeed();
    }

    @Scenario
    public static void killingAFamiliarCowIsDinner(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);

        cow.onDeath(DamageSource.causePlayerDamage(player));

        helper.check(earned(helper, player, BarnyardAdvancements.NOT_YOU_ITS_DINNER), "killing a familiar cow didn't earn the dinner advancement");
        helper.succeed();
    }

    // Fire Aspect: the hit is the player's, but the burning that finishes the cow names no attacker.
    @Scenario
    public static void aCowBurningToDeathAfterAHitIsDinner(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);
        cow.attackEntityFrom(DamageSource.causePlayerDamage(player), 1.0F);

        cow.onDeath(DamageSource.ON_FIRE);

        helper.check(earned(helper, player, BarnyardAdvancements.NOT_YOU_ITS_DINNER), "a cow the player set burning didn't earn the dinner advancement");
        helper.succeed();
    }

    @Scenario
    public static void killingATamedPetIsNotDinner(ScenarioHelper helper) {
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);
        EntityWolf wolf = female(helper, EntityWolf.class);
        wolf.setTamedBy(player);
        EntityHorse horse = BreedingScenarios.tamed(female(helper, EntityHorse.class));

        wolf.onDeath(DamageSource.causePlayerDamage(player));
        horse.onDeath(DamageSource.causePlayerDamage(player));

        helper.check(!earned(helper, player, BarnyardAdvancements.NOT_YOU_ITS_DINNER), "killing a tamed pet earned the dinner advancement");
        helper.succeed();
    }

    @Scenario
    public static void writingAnAnimalIntoAHerdBookEarnsPaperTrail(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);

        helper.rightClick(player, cow, new ItemStack(HerdContent.HERD_BOOK));

        helper.check(earned(helper, player, BarnyardAdvancements.PAPER_TRAIL), "writing a cow into a herd book didn't earn Paper Trail");
        helper.succeed();
    }

    @Scenario
    public static void aFightStartingEarnsLockingHorns(ScenarioHelper helper) {
        EntityPlayerMP near = helper.onlinePlayer(2.5, 2.5);
        EntityPlayerMP far = helper.onlinePlayer(34.5, 4.5);

        Fights.start(male(helper, EntityCow.class), male(helper, EntityCow.class), null);

        helper.check(earned(helper, near, BarnyardAdvancements.LOCKING_HORNS), "a fight didn't earn Locking Horns nearby");
        helper.check(!earned(helper, far, BarnyardAdvancements.LOCKING_HORNS), "a player 30 blocks away earned Locking Horns");
        helper.succeed();
    }

    // The newer versions' CareGameTests has this one.
    @Scenario
    public static void aNeglectedPetEarnsItsOwnerTheSilentTreatment(ScenarioHelper helper) {
        EntityPlayerMP owner = helper.onlinePlayer(4.5, 1.5);
        EntityWolf wolf = female(helper, EntityWolf.class);
        wolf.setTamedBy(owner);
        // Already settled, so it doesn't get an old pet's taming grace.
        AnimalStore.set(wolf, traits(helper, wolf).with(CARE, traits(helper, wolf).get(CARE).fed(0.32, -1L).withHunger(new Hunger(9L, 9L, -1L))));
        FamiliarityCare.settle(wolf, clock(10L));
        helper.check(!earned(helper, owner, BarnyardAdvancements.SILENT_TREATMENT), "a fed wolf earned The Silent Treatment");

        FamiliarityCare.settle(wolf, clock(12L));

        helper.check(FamiliarityCare.grumpy(wolf), "a wolf at " + traits(helper, wolf).get(CARE).familiarity() + " is not grumpy");
        helper.check(earned(helper, owner, BarnyardAdvancements.SILENT_TREATMENT), "a wolf turning grumpy didn't earn its owner The Silent Treatment");
        helper.succeed();
    }

    // --- helpers ---

    private static void assertCountedChick(ScenarioHelper helper, EntityPlayerMP player) {
        helper.check(earned(helper, player, BarnyardAdvancements.WHICH_CAME_FIRST), "a hatching didn't earn Which Came First? nearby");
        helper.checkEquals(1, births(helper, player, "chicken"), "chicken births from a bred egg");
        helper.check(criterionDone(helper, player, BarnyardAdvancements.TWO_BY_TWO, "bred_chicken"), "a bred egg's chick didn't count for Two by Two");
    }

    private static CreditLedger ledger(ScenarioHelper helper) {
        return CreditData.get(helper.server()).ledger();
    }

    private static int births(ScenarioHelper helper, EntityPlayerMP player, String ladder) {
        return ledger(helper).births(player.getUniqueID(), ladder);
    }

    // A mated pair, with the mother put in love by the breeder (null for no player).
    private static <T extends EntityAnimal> T bred(ScenarioHelper helper, Class<T> type, @Nullable EntityPlayerMP breeder) {
        T mother = female(helper, type);
        T father = male(helper, type);
        mother.setInLove(breeder);
        MateTask.breed(mother, father);
        Pregnancy pregnancy = pregnancy(helper, mother);
        helper.checkEquals(breeder == null ? null : breeder.getUniqueID(), pregnancy.breederId(), "the pregnancy's breeder");
        return mother;
    }

    // A player sneaking up to a cow of this familiarity with wheat, as one wins over a wild animal.
    private static EntityPlayerMP feeding(ScenarioHelper helper, double familiarity) {
        EntityCow cow = female(helper, EntityCow.class);
        AnimalStore.set(cow, traits(helper, cow).with(CARE, traits(helper, cow).get(CARE).fed(familiarity, -1L)));
        EntityPlayerMP player = helper.onlinePlayer(4.5, 1.5);
        player.setSneaking(true);
        helper.rightClick(player, cow, new ItemStack(Items.WHEAT));
        helper.check(player.getHeldItemMainhand().isEmpty(), "the cow didn't eat");
        return player;
    }

    private static @Nullable Advancement advancement(ScenarioHelper helper, ResourceLocation id) {
        return helper.server().getAdvancementManager().getAdvancement(id);
    }

    static boolean earned(ScenarioHelper helper, EntityPlayerMP player, ResourceLocation id) {
        Advancement advancement = advancement(helper, id);
        helper.check(advancement != null, id + " isn't loaded");
        return player.getAdvancements().getProgress(advancement).isDone();
    }

    // Whether one criterion of an advancement is done, such as one animal of vanilla's Two by Two.
    private static boolean criterionDone(ScenarioHelper helper, EntityPlayerMP player, ResourceLocation id, String criterion) {
        Advancement advancement = advancement(helper, id);
        helper.check(advancement != null && advancement.getCriteria().containsKey(criterion), id + " has no criterion " + criterion);
        CriterionProgress progress = player.getAdvancements().getProgress(advancement).getCriterionProgress(criterion);
        return progress != null && progress.isObtained();
    }
}
