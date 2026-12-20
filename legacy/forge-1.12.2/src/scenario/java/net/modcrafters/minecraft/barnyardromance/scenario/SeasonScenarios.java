package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.SharedMonsterAttributes;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Biomes;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.biome.Biome;
import net.minecraftforge.fml.common.Loader;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.api.SizeClass;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.Hatching;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEgg;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.pregnancy.MateTask;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonChill;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonContent;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonState;
import net.modcrafters.minecraft.barnyardromance.stats.LiveSubject;
import net.modcrafters.minecraft.barnyardromance.stats.StatSheet;
import net.modcrafters.minecraft.hearthlib.compat.SeasonMods;
import net.modcrafters.minecraft.hearthlib.season.Seasons;
import net.modcrafters.minecraft.hearthlib.season.SubSeason;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.forceBirth;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.withSex;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.CONSTITUTION;
import static net.modcrafters.minecraft.barnyardromance.seasons.SeasonSlices.SEASONS;

// Seasons on 1.12.2: the newer versions' SeasonGameTests, with a season set by the scenario, and SeasonModsGameTests,
// which asks the real Serene Seasons when the run has it (runScenarios -Pserene=true). Scenarios run one at a time, so a
// season held for a whole scenario changes nobody else's animals.
public final class SeasonScenarios {
    private static final SeasonState BIRTH_CHILL = SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 0, -1L));

    private SeasonScenarios() {
    }

    // A run with Serene Seasons starts with no season anywhere, as its clock would change the other scenarios' milk, wool
    // and births. Season scenarios set their own.
    static void noSeasonByDefault() {
        if (Loader.isModLoaded(SeasonMods.SERENE_SEASONS)) {
            Seasons.setTestSeason(Optional.<SubSeason>empty());
        }
    }

    // ---- Births ------------------------------------------------------------------------------------------------

    @Scenario
    public static void winterCalfInTheColdIsChilled(ScenarioHelper helper) {
        season(helper, SubSeason.MID_WINTER, false);
        SeasonState state = state(helper, birth(helper));
        helper.checkEquals(SeasonState.Cause.BIRTH, state.chill().cause(), "a winter calf's chill in the cold");
        helper.checkEquals(Optional.of(SubSeason.MID_WINTER), state.bornIn(), "when it was born");
        helper.succeed();
    }

    @Scenario
    public static void winterCalfInAWarmBarnIsNotChilled(ScenarioHelper helper) {
        season(helper, SubSeason.MID_WINTER, true);
        SeasonState state = state(helper, birth(helper));
        helper.check(!state.chilled(), "a winter calf in a warm barn is chilled: " + state);
        helper.checkEquals(Optional.of(SubSeason.MID_WINTER), state.bornIn(), "when it was born");
        helper.succeed();
    }

    // Vanilla's breeding (pregnancy off) calls for the calf's season before the calf has its place or its age.
    @Scenario
    public static void winterCalfOfVanillaBreedingIsChilled(ScenarioHelper helper) {
        helper.useConfig("{\"pregnancyEnabled\": false}");
        season(helper, SubSeason.MID_WINTER, false);
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        mother.setInLove(null);
        father.setInLove(null);
        MateTask.breed(mother, father);
        helper.checkEquals(1, BreedingScenarios.babies(helper, EntityCow.class).size(), "calves born at once");
        EntityCow calf = BreedingScenarios.babies(helper, EntityCow.class).get(0);
        helper.checkEquals(SeasonState.Cause.BIRTH, state(helper, calf).chill().cause(), "a winter calf's chill");
        helper.succeed();
    }

    @Scenario
    public static void winterChickHatchedColdIsChilled(ScenarioHelper helper) {
        season(helper, SubSeason.EARLY_WINTER, false);
        SeasonState state = state(helper, hatch(helper, helper.world().getTotalWorldTime()));
        helper.checkEquals(SeasonState.Cause.BIRTH, state.chill().cause(), "a winter chick's chill in the cold");
        helper.succeed();
    }

    // Its egg was due long ago, so it hatches grown: it has no growing up left to end a chill.
    @Scenario
    public static void aChickHatchedGrownIsNotChilled(ScenarioHelper helper) {
        season(helper, SubSeason.EARLY_WINTER, false);
        EntityAnimal chick = hatch(helper, helper.world().getTotalWorldTime() - 10_000_000L);
        helper.check(!chick.isChild(), "a chick due long ago didn't hatch grown");
        helper.check(!state(helper, chick).chilled(), "a chick hatched grown is chilled: " + state(helper, chick));
        helper.succeed();
    }

    @Scenario
    public static void earlySummerCalfIsSummerBorn(ScenarioHelper helper) {
        season(helper, SubSeason.EARLY_SUMMER, false);
        EntityAnimal calf = birth(helper);
        helper.checkEquals(SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER)), state(helper, calf), "an early summer calf");
        noSeason(helper);
        helper.checkEquals(0.75, SeasonFactors.growthFactor(calf), "how long a summer-born calf takes to grow");
        helper.succeed();
    }

    @Scenario
    public static void noSeasonsModNoMarks(ScenarioHelper helper) {
        helper.checkEquals(SeasonState.NONE, state(helper, birth(helper)), "a calf's season with no seasons");
        helper.succeed();
    }

    @Scenario
    public static void switchedOffSpeciesIsNeverChilled(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:cow\": {\"seasons\": false}}}");
        season(helper, SubSeason.MID_WINTER, false);
        helper.checkEquals(SeasonState.NONE, state(helper, birth(helper)), "the season of a cow with seasons off");
        helper.succeed();
    }

    // Near a torch is warm, and the sun doesn't count.
    @Scenario
    public static void aTorchMakesASpotWarm(ScenarioHelper helper) {
        BlockPos torch = helper.pos(3, 0, 3);
        helper.check(!Warmth.isWarm(helper.world(), torch.add(1, 0, 0)), "an unlit spot is warm");
        helper.world().setBlockState(torch, Blocks.TORCH.getDefaultState());
        helper.succeedWhen(() -> helper.check(Warmth.isWarm(helper.world(), torch.add(1, 0, 0)), "a spot beside a torch isn't warm"));
    }

    // ---- The chill ---------------------------------------------------------------------------------------------

    // Seasons on but no season anywhere, so only the chill this scenario gives one calf slows it: two ticks in three.
    @Scenario(timeoutTicks = 400)
    public static void chilledCalfGrowsSlower(ScenarioHelper helper) {
        EntityCow chilled = calf(helper, 2.5, BIRTH_CHILL);
        EntityCow plain = calf(helper, 6.5, SeasonState.NONE);
        noSeason(helper);
        int chilledStart = chilled.getGrowingAge();
        int plainStart = plain.getGrowingAge();
        helper.runAfter(300, () -> {
            int chilledGrew = chilled.getGrowingAge() - chilledStart;
            int plainGrew = plain.getGrowingAge() - plainStart;
            helper.check(Math.abs(plainGrew - 300) <= 5, "the plain calf grew " + plainGrew);
            helper.check(Math.abs(chilledGrew - 200) <= 5, "the chilled calf grew " + chilledGrew + " while the plain one grew " + plainGrew);
            helper.succeed();
        });
    }

    @Scenario
    public static void winterShearingInTheColdChills(ScenarioHelper helper) {
        season(helper, SubSeason.MID_WINTER, false);
        EntitySheep sheep = female(helper, EntitySheep.class);
        shear(helper, sheep);
        helper.checkEquals(SeasonState.Cause.SHEARING, state(helper, sheep).chill().cause(), "the chill of a sheep shorn in the cold");
        noSeason(helper);
        helper.runAfter(2, () -> {
            assertSpeed(helper, sheep, 0.6);
            helper.succeed();
        });
    }

    @Scenario
    public static void winterShearingInAWarmBarnDoesNotChill(ScenarioHelper helper) {
        season(helper, SubSeason.MID_WINTER, true);
        EntitySheep sheep = female(helper, EntitySheep.class);
        shear(helper, sheep);
        helper.check(!state(helper, sheep).chilled(), "a sheep shorn in a warm barn is chilled: " + state(helper, sheep));
        helper.succeed();
    }

    @Scenario
    public static void shearingChillWearsOffWhenWoolGrowsBack(ScenarioHelper helper) {
        noSeason(helper);
        EntitySheep sheep = female(helper, EntitySheep.class);
        sheep.setSheared(true);
        setState(helper, sheep, SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.SHEARING, 0L, 0, -1L)));
        helper.runAfter(2, () -> {
            assertSpeed(helper, sheep, 0.6);
            sheep.setSheared(false);
            helper.runAfter(2, () -> {
                helper.check(!state(helper, sheep).chilled(), "a sheep with its wool back is still chilled: " + state(helper, sheep));
                assertSpeed(helper, sheep, 1.0);
                helper.succeed();
            });
        });
    }

    // When seasons stop applying to it the animal isn't slowed, but it stays Chilled for when they apply again.
    @Scenario
    public static void chillLiftsWhenSeasonsSwitchOff(ScenarioHelper helper) {
        noSeason(helper);
        EntityPig pig = female(helper, EntityPig.class);
        setState(helper, pig, BIRTH_CHILL);
        helper.runAfter(2, () -> {
            assertSpeed(helper, pig, 0.6);
            helper.useConfig("{\"species\": {\"minecraft:pig\": {\"seasons\": false}}}");
            helper.runAfter(2, () -> {
                assertSpeed(helper, pig, 1.0);
                helper.check(state(helper, pig).chilled(), "switching seasons off forgot the chill");
                helper.succeed();
            });
        });
    }

    // A shorn mooshroom becomes a cow, which has no wool to grow back: the shearing chills nothing.
    @Scenario
    public static void aShearedMooshroomsCowIsNotChilled(ScenarioHelper helper) {
        season(helper, SubSeason.MID_WINTER, false);
        EntityCow cow = female(helper, EntityCow.class);
        SeasonChill.afterShearing(cow);
        helper.check(!state(helper, cow).chilled(), "a cow was chilled by a shearing: " + state(helper, cow));
        helper.succeed();
    }

    // ---- Wool --------------------------------------------------------------------------------------------------

    // A factor of 0 leaves nothing to drop, so the spring factor is seen in the wool itself.
    @Scenario
    public static void springWoolFactorReachesTheDrops(ScenarioHelper helper) {
        helper.useConfig("{\"seasons\": {\"springWoolFactor\": 0}}");
        season(helper, SubSeason.MID_SPRING, true);
        EntitySheep sheep = female(helper, EntitySheep.class);
        shear(helper, sheep);
        helper.checkEquals(0, wool(helper), "the wool of spring's first shearing at a factor of 0");
        helper.check(state(helper, sheep).shornThisSpring(), "the first spring shearing wasn't remembered");
        helper.succeed();
    }

    // Vanilla drops one to three, so four times that is four to twelve; outside spring it's vanilla's own.
    @Scenario
    public static void springWoolIsAddedToTheDrops(ScenarioHelper helper) {
        helper.useConfig("{\"seasons\": {\"springWoolFactor\": 4}}");
        season(helper, SubSeason.MID_SPRING, true);
        shear(helper, DropScenarios.sized(female(helper, EntitySheep.class), "minecraft:sheep", Sex.FEMALE, 1.0));
        int spring = wool(helper);
        helper.check(spring >= 4 && spring <= 12 && spring % 4 == 0, "four times a shearing's wool dropped " + spring);
        season(helper, SubSeason.MID_SUMMER, true);
        shear(helper, DropScenarios.sized(helper.spawn(EntitySheep.class, 6.5, 6.5), "minecraft:sheep", Sex.FEMALE, 1.0));
        int summer = wool(helper) - spring;
        helper.check(summer >= 1 && summer <= 3, "a summer shearing dropped " + summer);
        helper.succeed();
    }

    @Scenario
    public static void springWoolFactorReachesADispensersDrops(ScenarioHelper helper) {
        helper.useConfig("{\"seasons\": {\"springWoolFactor\": 0}}");
        season(helper, SubSeason.MID_SPRING, true);
        EntitySheep sheep = female(helper, EntitySheep.class);
        MilkScenarios.dispenseShears(helper, sheep);
        helper.check(sheep.getSheared(), "the dispenser didn't shear the sheep");
        helper.checkEquals(0, wool(helper), "the wool a dispenser sheared at a factor of 0");
        helper.check(state(helper, sheep).shornThisSpring(), "the dispenser's spring shearing wasn't remembered");
        helper.succeed();
    }

    // A shearing asked about twice in its tick is still spring's first.
    @Scenario
    public static void everyStackOfASpringShearingGetsTheBonus(ScenarioHelper helper) {
        season(helper, SubSeason.MID_SPRING, true);
        EntitySheep sheep = female(helper, EntitySheep.class);
        helper.checkEquals(1.5, SeasonFactors.shearWool(sheep), "the first stack's factor");
        helper.checkEquals(1.5, SeasonFactors.shearWool(sheep), "the second stack's factor");
        helper.succeed();
    }

    // Once she has stood outside spring, last spring's shearing is forgotten, so next spring's first gets the bonus again.
    @Scenario
    public static void springBonusComesBackNextSpring(ScenarioHelper helper) {
        EntitySheep sheep = female(helper, EntitySheep.class);
        sheep.setSheared(true);
        setState(helper, sheep, SeasonState.NONE.withSpringShearTick(5L));
        season(helper, SubSeason.MID_SUMMER, true);
        helper.runAfter(2, () -> {
            helper.checkEquals(-1L, state(helper, sheep).springShearTick(), "last spring's shearing in summer");
            helper.succeed();
        });
    }

    // ---- The Warming Tonic -------------------------------------------------------------------------------------

    @Scenario
    public static void warmingTonicCrafts(ScenarioHelper helper) {
        ItemStack tonic = SuperfoodScenarios.craft(helper, Items.SUGAR, Items.GLASS_BOTTLE, Items.APPLE, Items.WHEAT);
        helper.check(tonic.getItem() == SeasonContent.WARMING_TONIC && tonic.getCount() == 1, "sugar, a bottle, an apple and wheat made " + tonic);
        helper.succeed();
    }

    // The first dose of a course, then the last: two days already given, the third (on any later day) cures.
    @Scenario
    public static void threeTonicDaysCureAChilledCalf(ScenarioHelper helper) {
        noSeason(helper);
        EntityCow calf = calf(helper, 3.5, BIRTH_CHILL);
        AnimalStore.set(calf, traits(helper, calf).with(CARE, FamiliarityState.NONE.fed(1.0, -1L)));
        long today = GameDay.of(helper.world().getWorldTime());

        EntityPlayer player = helper.player();
        helper.rightClick(player, calf, new ItemStack(SeasonContent.WARMING_TONIC));
        SeasonState.Chill first = state(helper, calf).chill();
        helper.check(first.chilled() && first.doses() == 1 && first.lastDoseDay() == today, "after the first dose: " + first);
        helper.check(!player.inventory.hasItemStack(new ItemStack(SeasonContent.WARMING_TONIC)), "the tonic wasn't drunk");
        helper.check(player.inventory.hasItemStack(new ItemStack(Items.GLASS_BOTTLE)), "the bottle didn't come back");
        helper.checkEquals(today, traits(helper, calf).get(CARE).hunger().lastAteDay(), "the day of the tonic's meal");

        setState(helper, calf, state(helper, calf).withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, first.since(), 2, today - 2L)));
        helper.rightClick(helper.player(), calf, new ItemStack(SeasonContent.WARMING_TONIC));
        helper.check(!state(helper, calf).chilled(), "three days of tonic didn't cure the calf: " + state(helper, calf));
        helper.succeed();
    }

    @Scenario
    public static void tonicRefusedWhenNotChilled(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(SeasonContent.WARMING_TONIC));
        helper.checkEquals(SeasonContent.WARMING_TONIC, player.getHeldItemMainhand().getItem(), "what a cow that isn't chilled left");
        helper.succeed();
    }

    @Scenario
    public static void secondTonicSameDayRefused(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        long today = GameDay.of(helper.world().getWorldTime());
        setState(helper, cow, SeasonState.NONE.withChill(new SeasonState.Chill(SeasonState.Cause.BIRTH, 0L, 1, today)));
        EntityPlayer player = helper.player();
        helper.rightClick(player, cow, new ItemStack(SeasonContent.WARMING_TONIC));
        helper.checkEquals(SeasonContent.WARMING_TONIC, player.getHeldItemMainhand().getItem(), "what a cow left of a second tonic");
        helper.checkEquals(1, state(helper, cow).chill().doses(), "doses after a second tonic on the same day");
        helper.succeed();
    }

    // ---- Growing up --------------------------------------------------------------------------------------------

    // An L calf that grows up Chilled is an M Frail cow, with a fifth less health than a plain cow.
    @Scenario
    public static void chilledKidGrowsUpFrail(ScenarioHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        EntityCow plain = kid(helper, 6.5, size, SeasonState.NONE);
        EntityCow calf = kid(helper, 2.5, size, BIRTH_CHILL);
        whenGrown(helper, calf, () -> {
            AnimalTraits traits = traits(helper, calf);
            helper.checkEquals(SeasonState.NONE.withMark(SeasonState.Mark.FRAIL), traits.get(SEASONS), "a calf grown up chilled");
            helper.checkEquals(0.8, traits.get(CONSTITUTION), "a frail cow's constitution");
            helper.checkEquals(SizeClass.M, SizeClasses.of(Sex.FEMALE, traits.scale(), size), "a frail L calf's size grown up");
            assertHealth(helper, calf, plain, 0.8F);
            helper.succeed();
        });
    }

    @Scenario
    public static void curedKidGrowsUpPlain(ScenarioHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        EntityCow calf = kid(helper, 2.5, size, SeasonState.NONE.withBornIn(Optional.of(SubSeason.MID_WINTER)));
        whenGrown(helper, calf, () -> {
            AnimalTraits traits = traits(helper, calf);
            helper.checkEquals(SeasonState.Mark.NONE, traits.get(SEASONS).mark(), "a cured calf's mark");
            helper.checkEquals(1.0, traits.get(CONSTITUTION), "a cured calf's constitution");
            helper.checkEquals(size.femaleScale(), traits.scale(), "a cured calf's scale");
            helper.succeed();
        });
    }

    @Scenario
    public static void summerBornKidGrowsUpHardy(ScenarioHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        EntityCow plain = kid(helper, 6.5, size, SeasonState.NONE);
        EntityCow calf = kid(helper, 2.5, size, SeasonState.NONE.withBornIn(Optional.of(SubSeason.EARLY_SUMMER)));
        whenGrown(helper, calf, () -> {
            AnimalTraits traits = traits(helper, calf);
            helper.checkEquals(SeasonState.Mark.HARDY, traits.get(SEASONS).mark(), "a summer-born calf's mark");
            helper.checkEquals(1.15, traits.get(CONSTITUTION), "a hardy cow's constitution");
            helper.checkEquals(size.femaleScale(), traits.scale(), "a hardy cow's scale");
            assertHealth(helper, calf, plain, 1.15F);
            helper.succeed();
        });
    }

    @Scenario
    public static void frailParentsHaveUnmarkedYoung(ScenarioHelper helper) {
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        for (EntityCow parent : Arrays.asList(mother, father)) {
            AnimalStore.set(parent, traits(helper, parent).with(CONSTITUTION, 0.8).with(SEASONS, SeasonState.NONE.withMark(SeasonState.Mark.FRAIL)));
        }
        mother.setInLove(null);
        father.setInLove(null);
        MateTask.breed(mother, father);
        EntityAnimal calf = forceBirth(helper, mother).get(0);
        helper.checkEquals(1.0, traits(helper, calf).get(CONSTITUTION), "the constitution of frail parents' calf");
        helper.checkEquals(SeasonState.Mark.NONE, state(helper, calf).mark(), "the mark of frail parents' calf");
        helper.succeed();
    }

    // The smaller scale is the one the body shows.
    @Scenario
    public static void frailSizeStepReachesAppliedSize(ScenarioHelper helper) {
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:cow");
        EntityCow calf = kid(helper, 2.5, size, BIRTH_CHILL);
        whenGrown(helper, calf, () -> {
            double scale = traits(helper, calf).scale();
            helper.check(Math.abs(scale - (size.femaleScale() - size.variation() / 2.0)) < 1.0e-9, "a frail cow's scale is " + scale);
            helper.checkEquals(scale, AnimalDataCapability.get(calf).appliedScale(), "the scale her body shows");
            helper.succeed();
        });
    }

    // A kid that grows up while seasons don't apply to it (here: switched off for cows) loses its birth chill, unmarked.
    @Scenario
    public static void aKidGrownUpWithoutSeasonsLosesItsChill(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:cow\": {\"seasons\": false}}}");
        EntityCow calf = kid(helper, 2.5, BarnyardConfig.current().sizeFor("minecraft:cow"), BIRTH_CHILL);
        whenGrown(helper, calf, () -> {
            helper.checkEquals(SeasonState.NONE, state(helper, calf), "a cow grown up without seasons");
            helper.succeed();
        });
    }

    // ---- Love, eggs and the rut --------------------------------------------------------------------------------

    // With every winter female refusing, a fed cow eats but isn't in love, and stays refused for the rest of the day even
    // when the chance is 0.
    @Scenario
    public static void winterRefusalSkipsLoveUntilMidnight(ScenarioHelper helper) {
        helper.useConfig("{\"seasons\": {\"winterRefusalChance\": 1}}");
        season(helper, SubSeason.MID_WINTER, false);
        EntityCow cow = female(helper, EntityCow.class);
        helper.rightClick(helper.player(), cow, new ItemStack(Items.WHEAT));
        helper.check(!cow.isInLove(), "a cow that refused is in love");
        helper.checkEquals(GameDay.of(helper.world().getWorldTime()), traits(helper, cow).get(CARE).hunger().lastAteDay(), "the day of the refused meal");
        helper.useConfig("{\"seasons\": {\"winterRefusalChance\": 0}}");
        helper.check(SeasonFactors.refusesLove(cow), "a cow that refused today would fall in love before midnight");
        helper.succeed();
    }

    @Scenario
    public static void aRefusalFromYesterdayIsForgotten(ScenarioHelper helper) {
        helper.useConfig("{\"seasons\": {\"winterRefusalChance\": 0}}");
        season(helper, SubSeason.MID_WINTER, false);
        EntityCow cow = female(helper, EntityCow.class);
        setState(helper, cow, SeasonState.NONE.withLoveRefusedDay(GameDay.of(helper.world().getWorldTime()) - 1L));
        helper.rightClick(helper.player(), cow, new ItemStack(Items.WHEAT));
        helper.check(cow.isInLove(), "yesterday's refusal kept a cow out of love today");
        helper.succeed();
    }

    @Scenario
    public static void noRefusalOutsideWinter(ScenarioHelper helper) {
        helper.useConfig("{\"seasons\": {\"winterRefusalChance\": 1}}");
        season(helper, SubSeason.MID_SPRING, false);
        EntityCow cow = female(helper, EntityCow.class);
        helper.rightClick(helper.player(), cow, new ItemStack(Items.WHEAT));
        helper.check(cow.isInLove(), "a cow refused love in spring");
        helper.succeed();
    }

    @Scenario
    public static void coldHenSkipsWinterDay(ScenarioHelper helper) {
        helper.checkEquals(0, henDay(helper, false).planned(), "the winter eggs a hen in the cold planned");
        helper.succeed();
    }

    @Scenario
    public static void litCoopKeepsWinterEggs(ScenarioHelper helper) {
        helper.check(henDay(helper, true).planned() > 0, "a hen in a lit coop planned no winter eggs");
        helper.succeed();
    }

    @Scenario
    public static void autumnRutMakesMalesFightMoreAndMateCheaper(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        season(helper, SubSeason.MID_AUTUMN, false);
        helper.checkEquals(1.5, SeasonFactors.fightFactor(bull), "how often a bull fights in the rut");
        helper.checkEquals(0.75, SeasonFactors.matingCostFactor(bull), "what a mating costs a bull in the rut");
        season(helper, SubSeason.MID_SPRING, false);
        helper.checkEquals(1.0, SeasonFactors.fightFactor(bull), "how often a bull fights in spring");
        helper.checkEquals(1.0, SeasonFactors.matingCostFactor(bull), "what a mating costs a bull in spring");
        helper.succeed();
    }

    @Scenario
    public static void springEggsHatchSoonerAndMoreOften(ScenarioHelper helper) {
        EntityChicken hen = EggScenarios.hen(helper, 3.5, 4.5);
        season(helper, SubSeason.MID_SPRING, false);
        helper.checkEquals(0.75, SeasonFactors.hatchFactor(hen), "how long a box egg takes in spring");
        helper.checkEquals(1.5, SeasonFactors.thrownHatchFactor(helper.world(), new BlockPos(hen), "minecraft:chicken"), "how often a thrown egg hatches in spring");
        season(helper, SubSeason.MID_AUTUMN, false);
        helper.checkEquals(1.0, SeasonFactors.hatchFactor(hen), "how long a box egg takes in autumn");
        helper.succeed();
    }

    // ---- The stat sheet ----------------------------------------------------------------------------------------

    @Scenario
    public static void herdBookShowsFrail(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        setState(helper, cow, SeasonState.NONE.withMark(SeasonState.Mark.FRAIL));
        boolean shown = StatSheet.lines(LiveSubject.facts(cow).orElseThrow(AssertionError::new)).stream()
                .anyMatch(line -> line.text().equals(Text.of("gui.barnyard_romance.season.frail")));
        helper.check(shown, "a frail cow's stat lines don't say Frail");
        helper.succeed();
    }

    // ---- The seasons mod ---------------------------------------------------------------------------------------

    // Every sub-season Serene's /ss setseason takes (from an operator in the game) comes back from Seasons on plains; a
    // jungle, which Serene gives wet and dry seasons instead, has none.
    @Scenario
    public static void sereneSeasonsReportsItsSeason(ScenarioHelper helper) {
        if (!Loader.isModLoaded(SeasonMods.SERENE_SEASONS)) {
            helper.check(!Boolean.getBoolean("barnyard_romance.expect_serene_seasons"), "this run should have Serene Seasons, and it isn't loaded");
            helper.succeed();
            return;
        }
        Optional<SubSeason> before = Seasons.testSeason();
        helper.cleanUp(() -> Seasons.setTestSeason(before));
        Seasons.clearTestSeason();
        EntityPlayerMP operator = helper.onlinePlayer(3.5, 3.5);
        helper.server().getPlayerList().addOp(operator.getGameProfile());
        helper.cleanUp(() -> helper.server().getPlayerList().removeOp(operator.getGameProfile()));
        BlockPos pos = helper.pos(3, 0, 3);
        setBiome(helper, pos, Biomes.PLAINS);
        for (SubSeason season : SubSeason.values()) {
            helper.server().getCommandManager().executeCommand(operator, "ss setseason " + season.name().toLowerCase(Locale.ROOT));
            helper.checkEquals(Optional.of(season), Seasons.at(helper.world(), pos), "the season on plains after /ss setseason " + season);
        }
        setBiome(helper, pos, Biomes.JUNGLE);
        helper.checkEquals(Optional.empty(), Seasons.at(helper.world(), pos), "a jungle's season");
        helper.succeed();
    }

    // ---- Helpers -----------------------------------------------------------------------------------------------

    // This season everywhere, warm or cold, until the scenario ends or sets another.
    private static void season(ScenarioHelper helper, SubSeason season, boolean warm) {
        hold(helper, Optional.of(season), warm);
    }

    // Seasons on, but no season anywhere, as in a tropical biome.
    private static void noSeason(ScenarioHelper helper) {
        hold(helper, Optional.<SubSeason>empty(), false);
    }

    private static void hold(ScenarioHelper helper, Optional<SubSeason> season, boolean warm) {
        Optional<SubSeason> before = Seasons.testSeason();
        helper.cleanUp(() -> {
            Seasons.setTestSeason(before);
            Warmth.setTestWarm(null);
        });
        Seasons.setTestSeason(season);
        Warmth.setTestWarm(warm);
    }

    private static EntityAnimal birth(ScenarioHelper helper) {
        EntityCow mother = female(helper, EntityCow.class);
        EntityCow father = male(helper, EntityCow.class);
        mother.setInLove(null);
        father.setInLove(null);
        MateTask.breed(mother, father);
        return forceBirth(helper, mother).get(0);
    }

    private static EntityAnimal hatch(ScenarioHelper helper, long hatchedAt) {
        BlockPos at = helper.pos(3, 0, 3);
        return Hatching.hatchWild(helper.world(), WildEgg.of("minecraft:chicken", ""), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, hatchedAt)
                .orElseThrow(AssertionError::new);
    }

    private static EntityCow calf(ScenarioHelper helper, double x, SeasonState state) {
        EntityCow calf = helper.spawn(EntityCow.class, x, 3.5);
        calf.setGrowingAge(-20_000);
        AnimalStore.set(calf, AnimalTraits.of(Sex.FEMALE, 1.0).with(SEASONS, state));
        return calf;
    }

    // A calf at the middle of the female range (an L), with the season state given, a few ticks from growing up.
    private static EntityCow kid(ScenarioHelper helper, double x, SizeSettings size, SeasonState state) {
        EntityCow calf = helper.spawn(EntityCow.class, x, 3.5);
        calf.setGrowingAge(-5);
        AnimalStore.set(calf, AnimalTraits.of(Sex.FEMALE, size.femaleScale()).withSizeRange(size).with(SEASONS, state));
        return calf;
    }

    // Lets the calf grow up by itself, with seasons on (but no season anywhere), then looks at it.
    private static void whenGrown(ScenarioHelper helper, EntityCow calf, Runnable check) {
        noSeason(helper);
        helper.once(() -> !calf.isChild(), () -> helper.runAfter(2, check));
    }

    // A familiar hen's day planned in mid winter, with every cold hen skipping it; no boxes or roosters in reach.
    private static Laying henDay(ScenarioHelper helper, boolean warm) {
        long clock = 10L * GameDay.TICKS + 1_000L;
        helper.setClock(clock);
        helper.useConfig("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"boxRange\": 0, \"roosterRange\": 0}}}, \"seasons\": {\"winterNoEggChance\": 1}}");
        season(helper, SubSeason.MID_WINTER, warm);
        EntityChicken hen = EggScenarios.hen(helper, 3.5, 4.5);
        FamiliarityCare.settle(hen, clock);
        EggLaying.serverTick(hen);
        helper.checkEquals(10L, EggScenarios.laying(hen).day(), "the day the hen planned");
        return EggScenarios.laying(hen);
    }

    private static void shear(ScenarioHelper helper, EntitySheep sheep) {
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        helper.check(sheep.getSheared(), "the sheep wasn't sheared");
    }

    private static int wool(ScenarioHelper helper) {
        return helper.entities(EntityItem.class).stream().filter(drop -> drop.getItem().getItem() == Item.getItemFromBlock(Blocks.WOOL))
                .mapToInt(drop -> drop.getItem().getCount()).sum();
    }

    private static SeasonState state(ScenarioHelper helper, EntityAnimal animal) {
        return traits(helper, animal).get(SEASONS);
    }

    private static void setState(ScenarioHelper helper, EntityAnimal animal, SeasonState state) {
        AnimalStore.set(animal, traits(helper, animal).with(SEASONS, state));
    }

    private static void assertSpeed(ScenarioHelper helper, EntityAnimal animal, double factor) {
        double speed = animal.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getAttributeValue();
        double base = animal.getEntityAttribute(SharedMonsterAttributes.MOVEMENT_SPEED).getBaseValue();
        helper.check(Math.abs(speed - factor * base) < 1.0e-6, animal.getName() + " moves at " + speed + " of " + base + ", not " + factor);
    }

    // Both its maximum health and, as it was never hurt, its health.
    private static void assertHealth(ScenarioHelper helper, EntityAnimal animal, EntityAnimal plain, float factor) {
        float expected = factor * plain.getMaxHealth();
        helper.check(Math.abs(animal.getMaxHealth() - expected) < 1.0e-3F && Math.abs(animal.getHealth() - expected) < 1.0e-3F,
                "it has " + animal.getHealth() + " of " + animal.getMaxHealth() + " health, not " + expected);
    }

    private static void setBiome(ScenarioHelper helper, BlockPos pos, Biome biome) {
        helper.world().getChunkFromBlockCoords(pos).getBiomeArray()[(pos.getZ() & 15) << 4 | pos.getX() & 15] = (byte) Biome.getIdForBiome(biome);
    }
}
