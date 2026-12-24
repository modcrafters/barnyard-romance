package net.modcrafters.minecraft.barnyardromance.scenario;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.modcrafters.minecraft.barnyardromance.shear.api.ShearState;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.DamageSource;
import net.minecraft.util.EnumHand;
import net.minecraft.util.NonNullList;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.EggData;
import net.modcrafters.minecraft.barnyardromance.eggs.Hatching;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookCopyRecipe;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookItem;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import net.modcrafters.minecraft.barnyardromance.herd.HerdLedger;
import net.modcrafters.minecraft.barnyardromance.herd.HerdRecord;
import net.modcrafters.minecraft.barnyardromance.herd.HerdStick;
import net.modcrafters.minecraft.barnyardromance.herd.HerdTool;
import net.modcrafters.minecraft.barnyardromance.herd.StickSteps;
import net.modcrafters.minecraft.barnyardromance.herd.api.Familiar;
import net.modcrafters.minecraft.barnyardromance.milk.MilkActions;
import net.modcrafters.minecraft.barnyardromance.network.ShowBookMessage;
import net.modcrafters.minecraft.barnyardromance.pregnancy.MateTask;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.forceBirth;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;

// Herd books, the copy recipe and the herd sticks on 1.12.2, named after the newer versions' HerdBookGameTests. The
// book's data lives with the overworld, so each scenario works with its own new book and animals.
public final class HerdScenarios {
    private HerdScenarios() {
    }

    // ---- Joining a book ---------------------------------------------------------------------------------------

    @Scenario
    public static void wildAnimalsCannotJoinABook(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 3.5, 4.5);
        AnimalStore.set(cow, traitsOf(Sex.FEMALE, 0.0));
        ItemStack book = book();
        helper.checkEquals(HerdBooks.RegisterResult.NOT_FAMILIAR, HerdBooks.register(book, cow), "a wild cow joining");
        helper.check(HerdBookItem.bookId(book) == null, "a book that took no one got an id");
        helper.succeed();
    }

    @Scenario
    public static void familiarAnimalsJoinOnce(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        helper.checkEquals(HerdBooks.RegisterResult.ADDED, HerdBooks.register(book, cow), "the first time");
        helper.checkEquals(HerdBooks.RegisterResult.ALREADY, HerdBooks.register(book, cow), "the second time");
        UUID id = HerdBookItem.bookId(book);
        helper.check(id != null, "the book has no id");
        helper.checkEquals(Collections.singletonList(cow.getUniqueID()), new ArrayList<>(ledger(helper).members(id)), "the book's members");
        helper.check(data(helper).record(cow.getUniqueID()) != null, "the cow has no record");
        helper.succeed();
    }

    @Scenario
    public static void untrackedAnimalsCannotJoin(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:cow\": {\"enabled\": false}}}");
        EntityCow cow = helper.spawn(EntityCow.class, 3.5, 4.5);
        helper.checkEquals(HerdBooks.RegisterResult.NOT_TRACKED, HerdBooks.register(book(), cow), "an untracked cow joining");
        helper.succeed();
    }

    // The click goes through Forge's interaction event, as a player's would, and takes the click from vanilla.
    @Scenario
    public static void usingTheBookOnAFamiliarAnimalAddsIt(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayer player = helper.playerInWorld();
        ItemStack book = book();
        helper.rightClick(player, cow, book);
        UUID id = HerdBookItem.bookId(player.getHeldItem(EnumHand.MAIN_HAND));
        helper.check(id != null, "the held book got no id");
        helper.check(ledger(helper).isMember(id, cow.getUniqueID()), "the cow isn't in the book");
        helper.succeed();
    }

    @Scenario
    public static void aMemberNoLongerFamiliarStillOpens(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        AnimalStore.set(cow, traitsOf(Sex.FEMALE, 0.1));
        helper.checkEquals(HerdBooks.RegisterResult.ALREADY, HerdBooks.register(book, cow), "a member gone shy");
        helper.succeed();
    }

    @Scenario
    public static void anAnimalInAnotherBookIsAddedToThisOne(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack first = book();
        ItemStack second = book();
        HerdBooks.register(first, cow);
        helper.checkEquals(HerdBooks.RegisterResult.ADDED, HerdBooks.register(second, cow), "joining a second book");
        helper.check(ledger(helper).isMember(HerdBookItem.bookId(first), cow.getUniqueID()), "the cow left the first book");
        helper.succeed();
    }

    // ---- Births and deaths ------------------------------------------------------------------------------------

    @Scenario
    public static void newbornsJoinTheirMothersBooks(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        ItemStack book = book();
        HerdBooks.register(book, mother);
        MateTask.breed(mother, father);
        List<EntityAnimal> young = forceBirth(helper, mother);
        UUID id = HerdBookItem.bookId(book);
        for (EntityAnimal piglet : young) {
            helper.check(ledger(helper).isMember(id, piglet.getUniqueID()), "a piglet isn't in its mother's book");
            HerdLedger.Node node = ledger(helper).node(piglet.getUniqueID());
            helper.checkEquals(mother.getUniqueID(), node.mother(), "a piglet's mother in the book");
            helper.checkEquals(father.getUniqueID(), node.father(), "a piglet's father in the book");
            helper.check(data(helper).record(piglet.getUniqueID()) != null, "a piglet has no record");
        }
        helper.succeed();
    }

    @Scenario
    public static void newbornsOfAMotherInNoBookStayOut(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        MateTask.breed(mother, father);
        for (EntityAnimal piglet : forceBirth(helper, mother)) {
            helper.check(ledger(helper).node(piglet.getUniqueID()) == null, "a piglet of a mother in no book was recorded");
        }
        helper.succeed();
    }

    // A chick hatches into the book of the hen who laid it, though she isn't by the box.
    @Scenario
    public static void chicksHatchIntoTheirMothersBooks(ScenarioHelper helper) {
        EntityChicken hen = EggScenarios.hen(helper, 3.5, 4.5);
        ItemStack book = book();
        HerdBooks.register(book, hen);
        EggData egg = EggScenarios.eggData(hen.getUniqueID(), UUID.randomUUID(), 1L);
        Optional<EntityAnimal> chick = Hatching.hatch(helper.world(), egg, helper.pos(6, 0, 6).getX() + 0.5, helper.pos(6, 0, 6).getY(),
                helper.pos(6, 0, 6).getZ() + 0.5, helper.world().getTotalWorldTime());
        helper.check(chick.isPresent(), "no chick hatched");
        helper.check(ledger(helper).isMember(HerdBookItem.bookId(book), chick.get().getUniqueID()), "the chick isn't in its mother's book");
        helper.succeed();
    }

    // A dead animal with no young in the book leaves it, record and all.
    @Scenario
    public static void aDeathMarksTheRecord(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        UUID id = HerdBookItem.bookId(book);
        cow.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1000.0F);
        helper.check(!cow.isEntityAlive(), "the cow survived");
        helper.check(!ledger(helper).isMember(id, cow.getUniqueID()), "a dead cow with no young is still in the book");
        helper.check(data(helper).record(cow.getUniqueID()) == null, "a dropped cow still has a record");
        helper.succeed();
    }

    // A dead mother stays for her young, with the time she died.
    @Scenario
    public static void aDeadMotherStaysForHerYoung(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        ItemStack book = book();
        HerdBooks.register(book, mother);
        UUID id = HerdBookItem.bookId(book);
        MateTask.breed(mother, father);
        forceBirth(helper, mother);
        mother.attackEntityFrom(DamageSource.OUT_OF_WORLD, 1000.0F);
        helper.check(ledger(helper).isMember(id, mother.getUniqueID()), "the dead mother left her piglets' book");
        HerdRecord record = data(helper).record(mother.getUniqueID());
        helper.check(record != null && record.diedAt() >= 0L, "the dead mother's record has no death");
        helper.check(!ledger(helper).node(mother.getUniqueID()).alive(), "the book's family tree says she lives");
        List<HerdEntry> entries = HerdBooks.entries(helper.world().getMinecraftServer(), id, helper.world().getTotalWorldTime());
        boolean shownDead = false;
        for (HerdEntry entry : entries) {
            shownDead |= entry.id().equals(mother.getUniqueID()) && !entry.alive();
        }
        helper.check(shownDead, "her page doesn't show her dead");
        helper.succeed();
    }

    // ---- Keeping records --------------------------------------------------------------------------------------

    @Scenario
    public static void recordsRefreshWhileLoaded(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        HerdBooks.register(book(), cow);
        cow.setHealth(3.0F);
        HerdBooks.refreshLoaded(helper.world().getMinecraftServer());
        helper.checkEquals(3.0F, data(helper).record(cow.getUniqueID()).health(), "the recorded health");
        helper.succeed();
    }

    // Below the familiarity threshold the book keeps what it knew, and only takes the new familiarity.
    @Scenario
    public static void frozenRecordsKeepTheirValues(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        HerdBooks.register(book(), cow);
        float health = cow.getHealth();
        AnimalStore.set(cow, AnimalStore.get(cow).get().with(CARE, FamiliarityState.NONE.fed(0.2, -1L)));
        cow.setHealth(2.0F);
        HerdBooks.refreshLoaded(helper.world().getMinecraftServer());
        HerdRecord record = data(helper).record(cow.getUniqueID());
        helper.checkEquals(health, record.health(), "the kept health");
        helper.checkEquals(0.2, record.traits().get(CARE).familiarity(), "the familiarity taken");

        helper.succeed();
    }

    @Scenario
    public static void herdBooksSurviveSaveAndLoad(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPig pig = female(helper, EntityPig.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        HerdBooks.register(book, pig);
        UUID id = HerdBookItem.bookId(book);
        NBTTagCompound saved = data(helper).writeToNBT(new NBTTagCompound());
        HerdBookData loaded = new HerdBookData(HerdBookData.NAME);
        loaded.readFromNBT(saved);
        helper.checkEquals(new ArrayList<>(ledger(helper).members(id)), new ArrayList<>(loaded.ledger().members(id)), "the members, in order");
        HerdRecord before = data(helper).record(cow.getUniqueID());
        HerdRecord after = loaded.record(cow.getUniqueID());
        helper.check(after != null, "the cow's record didn't load");
        helper.checkEquals(before.species(), after.species(), "the species");
        helper.checkEquals(before.traits().scale(), after.traits().scale(), "the size");
        helper.checkEquals(before.health(), after.health(), "the health");
        helper.succeed();
    }

    // ---- Showing the book -------------------------------------------------------------------------------------

    @Scenario
    public static void theBookListsEveryMember(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        cow.setCustomNameTag("Daisy");
        EntityPig pig = male(helper, EntityPig.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        HerdBooks.register(book, pig);
        List<HerdEntry> entries = HerdBooks.entries(helper.world().getMinecraftServer(), HerdBookItem.bookId(book),
                helper.world().getTotalWorldTime());
        helper.checkEquals(2, entries.size(), "entries");
        HerdEntry daisy = entries.get(0);
        helper.checkEquals("Daisy", daisy.name(), "the cow's name");
        helper.check(daisy.female() && daisy.alive() && daisy.tracked(), "the cow's page: female, alive, tracked");
        helper.checkEquals(Familiar.FAMILIAR, daisy.familiar(), "the cow's familiarity");
        helper.check(hasLine(daisy, StatKind.SIZE), "the cow's page has no size line");
        helper.check(hasLine(daisy, StatKind.FAMILIARITY), "the cow's page has no familiarity line");
        helper.check(!entries.get(1).female(), "the boar shows as female");
        helper.succeed();
    }

    // A member not loaded still has its page, from its record.
    @Scenario
    public static void unloadedMembersStillShow(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        helper.world().removeEntityDangerously(cow);
        List<HerdEntry> entries = HerdBooks.entries(helper.world().getMinecraftServer(), HerdBookItem.bookId(book),
                helper.world().getTotalWorldTime());
        helper.checkEquals(1, entries.size(), "entries");
        helper.check(entries.get(0).alive(), "an unloaded cow shows as dead");
        helper.succeed();
    }

    @Scenario
    public static void aLayingHenShowsHerEggs(ScenarioHelper helper) {
        EntityChicken hen = EggScenarios.hen(helper, 3.5, 4.5);
        ItemStack book = book();
        HerdBooks.register(book, hen);
        List<HerdEntry> entries = HerdBooks.entries(helper.world().getMinecraftServer(), HerdBookItem.bookId(book),
                helper.world().getTotalWorldTime());
        helper.check(entries.get(0).eggs() != null, "a hen's page has no egg outlook");
        helper.check(!entries.get(0).eggTip().getUnformattedText().isEmpty(), "a hen's egg icon has no tooltip");
        helper.succeed();
    }

    // Her row's milk and shears icons, as the server works them out and as the window gets them.
    @Scenario
    public static void rowsShowMilkAndWool(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntitySheep sheep = female(helper, EntitySheep.class);
        EntityPig pig = female(helper, EntityPig.class);
        // Her first milk, as a wild cow has when she joins the world.
        MilkActions.onJoin(cow);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        HerdBooks.register(book, sheep);
        HerdBooks.register(book, pig);
        HerdEntry milkable = sent(entry(helper, book, cow));
        helper.check(milkable.milkReady(), "a cow with milk has no milk icon");
        helper.checkEquals(ShearState.NONE, milkable.shear(), "a cow's shears icon");
        helper.checkEquals(ShearState.READY, sent(entry(helper, book, sheep)).shear(), "a woolly sheep's shears icon");
        helper.check(!sent(entry(helper, book, pig)).milkReady(), "a pig has a milk icon");
        helper.succeed();
    }

    private static HerdEntry entry(ScenarioHelper helper, ItemStack book, EntityAnimal animal) {
        for (HerdEntry entry : HerdBooks.entries(helper.world().getMinecraftServer(), HerdBookItem.bookId(book), helper.world().getTotalWorldTime())) {
            if (entry.id().equals(animal.getUniqueID())) {
                return entry;
            }
        }
        throw new AssertionError("the animal isn't in the book");
    }

    private static HerdEntry sent(HerdEntry entry) {
        return HerdEntry.read(entry.write());
    }

    @Scenario
    public static void showBookSurvivesTheNetwork(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        UUID id = HerdBookItem.bookId(book);
        List<HerdEntry> entries = HerdBooks.entries(helper.world().getMinecraftServer(), id, helper.world().getTotalWorldTime());
        ByteBuf buffer = Unpooled.buffer();
        new ShowBookMessage(id, entries, true, cow.getUniqueID()).toBytes(buffer);
        ShowBookMessage read = new ShowBookMessage();
        read.fromBytes(buffer);
        helper.checkEquals(id, read.book(), "the book");
        helper.checkEquals(cow.getUniqueID(), read.focus(), "the focus");
        helper.check(read.open(), "the book doesn't open");
        helper.checkEquals(entries.size(), read.entries().size(), "entries");
        HerdEntry before = entries.get(0);
        HerdEntry after = read.entries().get(0);
        helper.checkEquals(before.id(), after.id(), "the animal");
        helper.checkEquals(before.fed(), after.fed(), "fed today");
        helper.checkEquals(before.lines().size(), after.lines().size(), "the page's lines");
        for (int i = 0; i < before.lines().size(); i++) {
            helper.checkEquals(before.lines().get(i).kind(), after.lines().get(i).kind(), "a line's kind");
            helper.checkEquals(before.lines().get(i).text().getUnformattedText(), after.lines().get(i).text().getUnformattedText(), "a line's words");
            helper.checkEquals(before.lines().get(i).fill(), after.lines().get(i).fill(), "a line's bar");
        }
        helper.succeed();
    }

    // ---- Removing ---------------------------------------------------------------------------------------------

    @Scenario
    public static void removalNeedsTheBookInHand(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        UUID id = HerdBookItem.bookId(book);
        EntityPlayer player = helper.playerInWorld();
        helper.check(!HerdBooks.removeRequested((net.minecraft.entity.player.EntityPlayerMP) player, id, cow.getUniqueID()),
                "removed without the book in hand");
        helper.check(ledger(helper).isMember(id, cow.getUniqueID()), "the cow left the book");
        player.setHeldItem(EnumHand.MAIN_HAND, book);
        helper.check(HerdBooks.removeRequested((net.minecraft.entity.player.EntityPlayerMP) player, id, cow.getUniqueID()),
                "not removed with the book in hand");
        helper.check(!ledger(helper).isMember(id, cow.getUniqueID()), "the cow is still in the book");
        helper.succeed();
    }

    // ---- Copying ----------------------------------------------------------------------------------------------

    @Scenario
    public static void aHerdBookCopiesWithABookFeatherAndInk(ScenarioHelper helper) {
        ItemStack book = book();
        HerdBookItem.setBookId(book, UUID.randomUUID());
        InventoryCrafting grid = grid(book, new ItemStack(Items.BOOK), new ItemStack(Items.FEATHER), new ItemStack(Items.DYE, 1, 0));
        HerdBookCopyRecipe recipe = new HerdBookCopyRecipe();
        helper.check(recipe.matches(grid, helper.world()), "the copy recipe doesn't match");
        ItemStack copy = recipe.getCraftingResult(grid);
        helper.checkEquals(HerdBookItem.bookId(book), HerdBookItem.bookId(copy), "the copy's herd");
        NonNullList<ItemStack> left = recipe.getRemainingItems(grid);
        helper.check(left.get(0).getItem() instanceof HerdBookItem, "the herd book was used up");
        helper.checkEquals(HerdBookItem.bookId(book), HerdBookItem.bookId(left.get(0)), "the kept book's herd");
        helper.succeed();
    }

    @Scenario
    public static void aFreshHerdBookDoesNotCopy(ScenarioHelper helper) {
        HerdBookCopyRecipe recipe = new HerdBookCopyRecipe();
        helper.check(!recipe.matches(grid(book(), new ItemStack(Items.BOOK), new ItemStack(Items.FEATHER), new ItemStack(Items.DYE, 1, 0)),
                helper.world()), "a book with no herd copied");
        ItemStack book = book();
        HerdBookItem.setBookId(book, UUID.randomUUID());
        helper.check(!recipe.matches(grid(book, new ItemStack(Items.BOOK), new ItemStack(Items.FEATHER)), helper.world()),
                "copied without ink");
        helper.check(!recipe.matches(grid(book, new ItemStack(Items.BOOK), new ItemStack(Items.FEATHER), new ItemStack(Items.DYE, 1, 4)),
                helper.world()), "copied with lapis for ink");
        helper.succeed();
    }

    @Scenario
    public static void aCopySharesTheHerd(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack book = book();
        HerdBooks.register(book, cow);
        ItemStack copy = new HerdBookCopyRecipe().getCraftingResult(grid(book, new ItemStack(Items.BOOK), new ItemStack(Items.FEATHER),
                new ItemStack(Items.DYE, 1, 0)));
        helper.checkEquals(HerdBooks.RegisterResult.ALREADY, HerdBooks.register(copy, cow), "the cow joining the copy");
        helper.succeed();
    }

    // ---- Herd sticks ------------------------------------------------------------------------------------------

    @Scenario
    public static void herdSticksAreOffUnlessTheConfigSaysSo(ScenarioHelper helper) {
        helper.useConfig("{\"herdSticks\": false}");
        EntityCow cow = helper.spawn(EntityCow.class, 3.5, 4.5);
        AnimalStore.set(cow, traitsOf(Sex.FEMALE, 0.2));
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, HerdStick.create(HerdTool.familiarity(1)));
        helper.checkEquals(0.2, AnimalStore.get(cow).get().get(CARE).familiarity(), "familiarity after a switched-off stick");
        helper.succeed();
    }

    @Scenario
    public static void theFamiliarityStickSteps(ScenarioHelper helper) {
        helper.useConfig("{\"herdSticks\": true}");
        EntityCow cow = helper.spawn(EntityCow.class, 3.5, 4.5);
        AnimalStore.set(cow, traitsOf(Sex.FEMALE, 0.2));
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, HerdStick.create(HerdTool.familiarity(1)));
        helper.checkEquals(StickSteps.familiarity(0.2, 1), AnimalStore.get(cow).get().get(CARE).familiarity(), "familiarity after a step up");
        helper.check(player.getHeldItem(EnumHand.MAIN_HAND).isEmpty(), "a survival player's stick wasn't used up");
        helper.succeed();
    }

    @Scenario
    public static void thePregnancyStickMovesTheDueDay(ScenarioHelper helper) {
        EntityPig mother = female(helper, EntityPig.class);
        EntityPig father = male(helper, EntityPig.class);
        MateTask.breed(mother, father);
        Pregnancy before = BreedingScenarios.pregnancy(helper, mother);
        EntityPlayer player = helper.player();
        ((net.minecraft.entity.player.EntityPlayerMP) player).interactionManager.setGameType(net.minecraft.world.GameType.CREATIVE);
        ItemStack stick = HerdStick.create(HerdTool.pregnancy(1));
        HerdStick.apply(stick, HerdStick.tool(stick), player, mother);
        Pregnancy after = BreedingScenarios.pregnancy(helper, mother);
        helper.check(after.conceivedAt() < before.conceivedAt(), "the pregnancy didn't move forward");
        helper.check(!stick.isEmpty(), "a creative player's stick was used up");
        helper.succeed();
    }

    @Scenario
    public static void setStickNeedsCreative(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 3.5, 4.5);
        AnimalStore.set(cow, traitsOf(Sex.FEMALE, 0.2));
        ItemStack stick = HerdStick.create(HerdTool.familiaritySet(90));
        HerdStick.apply(stick, HerdStick.tool(stick), helper.player(), cow);
        helper.checkEquals(0.2, AnimalStore.get(cow).get().get(CARE).familiarity(), "familiarity set by a survival player");
        helper.succeed();
    }

    @Scenario
    public static void theInfoStickChangesNothing(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        ItemStack stick = HerdStick.create(HerdTool.info());
        HerdStick.apply(stick, HerdStick.tool(stick), helper.player(), cow);
        helper.checkEquals(1.0, AnimalStore.get(cow).get().get(CARE).familiarity(), "familiarity after looking");
        helper.check(!stick.isEmpty(), "the info stick was used up");
        helper.succeed();
    }

    // ---- Helpers ----------------------------------------------------------------------------------------------

    private static ItemStack book() {
        return new ItemStack(HerdContent.HERD_BOOK);
    }

    private static net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits traitsOf(Sex sex, double familiarity) {
        return net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits.of(sex, 1.0)
                .with(CARE, FamiliarityState.NONE.fed(familiarity, -1L));
    }

    private static HerdBookData data(ScenarioHelper helper) {
        return HerdBookData.get(helper.world());
    }

    private static HerdLedger ledger(ScenarioHelper helper) {
        return data(helper).ledger();
    }

    private static boolean hasLine(HerdEntry entry, StatKind kind) {
        for (HerdEntry.Line line : entry.lines()) {
            if (line.kind() == kind) {
                return true;
            }
        }
        return false;
    }

    private static InventoryCrafting grid(ItemStack... stacks) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < stacks.length; i++) {
            grid.setInventorySlotContents(i, stacks[i]);
        }
        return grid;
    }
}
