package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.core.text.Names;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsContent;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxTile;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.food.SuperfoodItem;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import net.modcrafters.minecraft.barnyardromance.herd.HerdStatus;
import net.modcrafters.minecraft.barnyardromance.stats.LiveSubject;
import net.modcrafters.minecraft.barnyardromance.stats.StatSheet;
import net.modcrafters.minecraft.barnyardromance.stats.StatText;
import net.modcrafters.minecraft.barnyardromance.stats.api.AnimalFacts;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatLine;
import net.modcrafters.minecraft.barnyardromance.vigour.Vigour;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourActions;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourContent;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.CourtshipScenarios.assertFather;
import static net.modcrafters.minecraft.barnyardromance.scenario.EggScenarios.box;
import static net.modcrafters.minecraft.barnyardromance.scenario.EggScenarios.count;
import static net.modcrafters.minecraft.barnyardromance.scenario.EggScenarios.dueNow;
import static net.modcrafters.minecraft.barnyardromance.scenario.EggScenarios.eggsOnGround;
import static net.modcrafters.minecraft.barnyardromance.scenario.EggScenarios.hen;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.clock;
import static net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices.VIGOUR;

// A male's Vigour on 1.12.2, under the newer versions' test names: VigourGameTests (how meals and midnights fill it,
// what a hungry male pays), Stud Mash from FoodGameTests, the hungry male's mating from CourtshipGameTests, the
// rooster's egg costs from EggGameTests, and the Vigour rows from StatGameTests and HerdBookGameTests. Days are passed
// as overworld clock times, so a scenario can live through several days in one tick.
public final class VigourScenarios {
    private static final long DAY = 10L;
    // Morning on the overworld clock, so no midnight falls in a scenario.
    private static final long MORNING = clock(DAY) + 1_000L;

    private VigourScenarios() {
    }

    // ---- VigourGameTests ----------------------------------------------------------------------------------------

    // He ate yesterday as well, so today's meal doesn't fill him; the next midnight does.
    @Scenario
    public static void vigourRefillsAtMidnightAfterAFedDay(ScenarioHelper helper) {
        EntityCow bull = withVigour(helper, male(helper, EntityCow.class), 0.1, DAY - 1L);
        FamiliarityCare.markEaten(bull, clock(DAY) + 1_000L);
        assertVigour(helper, bull, 0.1, clock(DAY) + 2_000L);

        assertVigour(helper, bull, 1.0, clock(DAY + 1L) + 10L);
        helper.succeed();
    }

    @Scenario
    public static void vigourCarriesOverAfterAHungryDay(ScenarioHelper helper) {
        EntityCow bull = withVigour(helper, male(helper, EntityCow.class), 0.4, DAY - 2L);

        assertVigour(helper, bull, 0.4, clock(DAY + 1L) + 10L);
        helper.succeed();
    }

    @Scenario
    public static void aMealAfterAMissedDayFillsVigour(ScenarioHelper helper) {
        EntityCow bull = withVigour(helper, male(helper, EntityCow.class), 0.1, DAY - 2L);
        FamiliarityCare.markEaten(bull, clock(DAY) + 1_000L);

        assertVigour(helper, bull, 1.0, clock(DAY) + 2_000L);
        helper.succeed();
    }

    @Scenario
    public static void hungryPaymentCostsHealthNotLife(ScenarioHelper helper) {
        EntityCow bull = withVigour(helper, male(helper, EntityCow.class), 1.0, DAY - 2L);
        bull.setHealth(3.0F);
        long now = clock(DAY) + 1_000L;
        helper.check(VigourActions.hungry(bull, now), "a bull last fed two days ago isn't hungry");
        helper.check(VigourActions.canPay(bull, 0.3, 2.0, now), "a hungry bull at 3 health can't mate for 2");

        VigourActions.pay(bull, 0.3, 2.0, now);

        helper.check(Math.abs(bull.getHealth() - 1.0F) < 1.0e-4F, "health after paying is " + bull.getHealth());
        assertVigour(helper, bull, 0.7, now);
        helper.check(!VigourActions.canPay(bull, 0.3, 2.0, now), "a hungry bull at 1 health can still mate for 2");
        helper.succeed();
    }

    // ---- Stud Mash (FoodGameTests) ------------------------------------------------------------------------------

    // The recipe crafts from its tags; 1.12.2 has no berries, so an apple stands in for them.
    @Scenario
    public static void studMashCrafts(ScenarioHelper helper) {
        helper.check(CraftingManager.getRecipe(new ResourceLocation(Constants.MOD_ID, "stud_mash")) != null, "the stud_mash recipe is missing");
        ItemStack made = SuperfoodScenarios.craft(helper, Items.WHEAT, Items.WHEAT, Items.CARROT, Items.APPLE, Items.GUNPOWDER);
        helper.check(made.getItem() == VigourContent.STUD_MASH && made.getCount() == 2, "the recipe made " + made);
        helper.checkEquals(2, ((SuperfoodItem) VigourContent.STUD_MASH).loreKeys().size(), "Stud Mash's tooltip lines");
        helper.succeed();
    }

    @Scenario
    public static void studMashDoesNotCountAsAMeal(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        long today = GameDay.of(WorldClock.overworld(helper.world()));
        AnimalTraits traits = traits(helper, bull);
        AnimalStore.set(bull, traits.with(CARE, traits.get(CARE).withHunger(new Hunger(today, today - 2L, today - 1L)))
                .with(VIGOUR, new Vigour(0.2, today, -1L)));

        helper.rightClick(helper.player(), bull, new ItemStack(VigourContent.STUD_MASH));

        helper.check(VigourActions.hungry(bull), "a stud mash saved the bull from a hungry day");
        assertVigour(helper, bull, 0.7);
        helper.succeed();
    }

    @Scenario
    public static void studMashIsRefusedByFemalesAndYoung(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayer forCow = helper.player();
        helper.rightClick(forCow, cow, new ItemStack(VigourContent.STUD_MASH));
        helper.check(forCow.getHeldItemMainhand().getItem() == VigourContent.STUD_MASH, "a cow ate the stud mash");

        EntityCow calf = male(helper, EntityCow.class);
        calf.setGrowingAge(-24000);
        EntityPlayer forCalf = helper.player();
        helper.rightClick(forCalf, calf, new ItemStack(VigourContent.STUD_MASH));
        helper.check(forCalf.getHeldItemMainhand().getItem() == VigourContent.STUD_MASH, "a calf ate the stud mash");
        helper.succeed();
    }

    @Scenario
    public static void studMashRestoresHalfTheVigour(ScenarioHelper helper) {
        EntityCow bull = withVigourToday(helper, male(helper, EntityCow.class), 0.1);
        AnimalTraits before = traits(helper, bull);
        EntityPlayer player = helper.player();

        helper.rightClick(player, bull, new ItemStack(VigourContent.STUD_MASH));

        assertVigour(helper, bull, 0.6);
        AnimalTraits after = traits(helper, bull);
        helper.checkEquals(before.get(CARE).hunger().lastAteDay(), after.get(CARE).hunger().lastAteDay(), "the day he last ate");
        helper.checkEquals(before.get(CARE).familiarity(), after.get(CARE).familiarity(), "his familiarity");
        helper.check(player.getHeldItemMainhand().isEmpty(), "the stud mash wasn't eaten");
        helper.succeed();
    }

    @Scenario
    public static void studMashSkipsTheDailyRule(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        helper.rightClick(helper.player(), bull, new ItemStack(Items.WHEAT));
        long today = GameDay.of(WorldClock.overworld(helper.world()));
        AnimalStore.set(bull, traits(helper, bull).with(VIGOUR, new Vigour(0.4, today, -1L)));
        EntityPlayer player = helper.player();

        helper.rightClick(player, bull, new ItemStack(VigourContent.STUD_MASH));

        helper.check(player.getHeldItemMainhand().isEmpty(), "a bull fed today turned down the stud mash");
        assertVigour(helper, bull, 0.9);
        helper.succeed();
    }

    @Scenario
    public static void studMashTopsOutAtFull(ScenarioHelper helper) {
        EntityCow bull = withVigourToday(helper, male(helper, EntityCow.class), 1.0);
        EntityPlayer player = helper.player();

        helper.rightClick(player, bull, new ItemStack(VigourContent.STUD_MASH));

        helper.check(player.getHeldItemMainhand().getItem() == VigourContent.STUD_MASH, "a bull at full Vigour ate the stud mash");
        assertVigour(helper, bull, 1.0);
        helper.succeed();
    }

    // ---- A hungry male's mating (CourtshipGameTests) ------------------------------------------------------------

    @Scenario(timeoutTicks = 400)
    public static void aHungryMaleAtTheCostIsNotChosen(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityCow cow = female(helper, EntityCow.class);
        EntityCow bull = male(helper, EntityCow.class);
        bull.setHealth(2.0F);
        cow.setInLove(null);

        helper.runAfter(300, () -> {
            helper.check(!AnimalStore.pregnancy(cow).isPresent(), "a bull mated for his last health");
            helper.check(Math.abs(bull.getHealth() - 2.0F) < 1.0e-4F, "the bull's health is " + bull.getHealth());
            helper.succeed();
        });
    }

    @Scenario(timeoutTicks = 400)
    public static void aHungryMalePaysHealthToMate(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityCow cow = female(helper, EntityCow.class);
        EntityCow bull = male(helper, EntityCow.class);
        bull.setHealth(3.0F);
        helper.check(VigourActions.hungry(bull), "a never-fed bull isn't hungry");
        cow.setInLove(null);

        helper.succeedWhen(() -> {
            assertFather(helper, cow, bull);
            helper.check(Math.abs(bull.getHealth() - 1.0F) < 1.0e-4F, "the bull's health is " + bull.getHealth());
        });
    }

    // ---- The rooster's eggs (EggGameTests) ----------------------------------------------------------------------

    @Scenario(timeoutTicks = 700)
    public static void aHungryRoosterPaysHealthPerEgg(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        EntityChicken rooster = EggScenarios.rooster(helper, 3.5, 6.5);
        rooster.setNoAI(true);
        rooster.setHealth(4.0F);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        dueNow(hen, 2);

        helper.once(box::occupied, () -> {
            helper.check(Math.abs(rooster.getHealth() - 2.0F) < 1.0e-4F, "the rooster's health is " + rooster.getHealth());
            assertVigour(helper, rooster, 0.7);
            helper.succeed();
        });
    }

    // He has Vigour for one egg of the two: one goes in fertilized, the other plain.
    @Scenario(timeoutTicks = 700)
    public static void aRoosterRunsOutMidSitting(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        EntityChicken rooster = rooster(helper, 0.15);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        dueNow(hen, 2);

        helper.once(box::occupied, () -> {
            assertVigour(helper, rooster, 0.0);
            box.finishSitting();
            helper.check(count(box, EggsContent.FERTILIZED_EGG) == 1 && count(box, Items.EGG) == 1,
                    "the box holds " + count(box, EggsContent.FERTILIZED_EGG) + " fertilized and " + count(box, Items.EGG) + " plain eggs");
            helper.succeed();
        });
    }

    @Scenario
    public static void aSpentRoosterLaysPlain(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        hen.setNoAI(true);
        rooster(helper, 0.1);

        Optional<ItemStack> egg = EggLaying.fertilizedEgg(hen, new HashMap<>());
        helper.check(!egg.isPresent(), "a rooster with 10% Vigour fertilized an egg");
        helper.succeed();
    }

    @Scenario(timeoutTicks = 700)
    public static void eachFertilizedEggCostsTheRooster15(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        EntityChicken rooster = rooster(helper, 1.0);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        dueNow(hen, 2);

        helper.once(box::occupied, () -> {
            assertVigour(helper, rooster, 0.7);
            box.finishSitting();
            helper.checkEquals(2, count(box, EggsContent.FERTILIZED_EGG), "fertilized eggs in the box");
            helper.succeed();
        });
    }

    @Scenario
    public static void groundEggsCostTheRoosterNothing(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        EntityChicken rooster = rooster(helper, 1.0);
        dueNow(hen, 1);

        helper.succeedWhen(() -> {
            helper.checkEquals(1, count(eggsOnGround(helper), Items.EGG), "plain eggs on the ground");
            assertVigour(helper, rooster, 1.0);
        });
    }

    // ---- The Vigour rows (StatGameTests, HerdBookGameTests) -----------------------------------------------------

    @Scenario
    public static void aFedGrownBullShowsHisVigour(ScenarioHelper helper) {
        helper.setClock(clock(DAY) + 2_000L);
        EntityCow bull = withVigour(helper, male(helper, EntityCow.class), 0.6, DAY - 1L);
        FamiliarityCare.markEaten(bull, clock(DAY) + 1_000L);

        List<StatLine> lines = lines(helper, bull);

        helper.check(kinds(lines).contains(StatKind.VIGOUR), "a grown bull shows no Vigour: " + kinds(lines));
        helper.check(!kinds(lines).contains(StatKind.FERTILITY), "a bull shows fertility: " + kinds(lines));
        helper.checkEquals(Text.of("gui.barnyard_romance.sheet.vigour", Names.percent(0.6)), lines.get(kinds(lines).indexOf(StatKind.VIGOUR)).text(),
                "his Vigour line");
        helper.succeed();
    }

    @Scenario
    public static void aHungryBullNotesTheHealthCost(ScenarioHelper helper) {
        helper.setClock(clock(DAY) + 1_000L);
        EntityCow bull = withVigour(helper, male(helper, EntityCow.class), 1.0, DAY - 2L);

        List<StatLine> lines = lines(helper, bull);

        int at = kinds(lines).indexOf(StatKind.VIGOUR);
        helper.check(at >= 0 && at + 1 < lines.size(), "a hungry bull shows no Vigour: " + kinds(lines));
        helper.checkEquals(StatKind.DETAIL, lines.get(at + 1).kind(), "what follows his Vigour");
        helper.checkEquals(StatText.VIGOUR_HUNGRY_TEXT, lines.get(at + 1).text(), "the note under his Vigour");
        helper.succeed();
    }

    @Scenario
    public static void aBookPageShowsHealthAndVigour(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        long now = helper.world().getTotalWorldTime();
        HerdBooks.register(new ItemStack(HerdContent.HERD_BOOK), bull);
        HerdBookData data = HerdBookData.get(helper.world());

        HerdEntry entry = HerdStatus.entry(data.record(bull.getUniqueID()), data.ledger().node(bull.getUniqueID()), now, clock(10L), true);

        List<StatKind> kinds = new ArrayList<>();
        for (HerdEntry.Line line : entry.lines()) {
            kinds.add(line.kind());
        }
        helper.check(kinds.contains(StatKind.HEALTH), "the page has no health: " + kinds);
        helper.check(kinds.contains(StatKind.VIGOUR), "the page has no Vigour: " + kinds);
        helper.succeed();
    }

    // ---- Helpers ------------------------------------------------------------------------------------------------

    // Settled on DAY with the given Vigour, last fed on lastAteDay.
    static <T extends EntityAnimal> T withVigour(ScenarioHelper helper, T animal, double vigour, long lastAteDay) {
        AnimalTraits current = traits(helper, animal);
        AnimalStore.set(animal, current.with(CARE, current.get(CARE).withHunger(new Hunger(DAY, lastAteDay, -1L))).with(VIGOUR, new Vigour(vigour, DAY, -1L)));
        return animal;
    }

    // Fed and settled today, with the given Vigour.
    static <T extends EntityAnimal> T withVigourToday(ScenarioHelper helper, T male, double vigour) {
        long today = GameDay.of(WorldClock.overworld(helper.world()));
        AnimalTraits current = traits(helper, male);
        AnimalStore.set(male, current.with(CARE, current.get(CARE).withHunger(new Hunger(today, today, -1L))).with(VIGOUR, new Vigour(vigour, today, -1L)));
        return male;
    }

    // A fed rooster near the hen, standing still, with the given Vigour today.
    static EntityChicken rooster(ScenarioHelper helper, double vigour) {
        EntityChicken rooster = withVigourToday(helper, EggScenarios.rooster(helper, 3.5, 6.5), vigour);
        rooster.setNoAI(true);
        return rooster;
    }

    static void assertVigour(ScenarioHelper helper, EntityAnimal male, double expected) {
        assertVigour(helper, male, expected, WorldClock.overworld(male.world));
    }

    static void assertVigour(ScenarioHelper helper, EntityAnimal male, double expected, long clock) {
        Optional<AnimalTraits> traits = VigourActions.current(male, clock);
        double actual = traits.isPresent() ? traits.get().get(VIGOUR).value() : -1.0;
        helper.check(Math.abs(actual - expected) < 1.0e-6, "Vigour is " + actual + ", expected " + expected);
    }

    private static List<StatLine> lines(ScenarioHelper helper, EntityAnimal animal) {
        Optional<AnimalFacts> facts = LiveSubject.facts(animal);
        if (!facts.isPresent()) {
            helper.fail("the " + animal.getName() + " has no facts");
        }
        return StatSheet.lines(facts.get());
    }

    private static List<StatKind> kinds(List<StatLine> lines) {
        List<StatKind> kinds = new ArrayList<>();
        for (StatLine line : lines) {
            kinds.add(line.kind());
        }
        return kinds;
    }
}
