package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.EnumDyeColor;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.DamageSource;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.drops.MeatDrop;
import net.modcrafters.minecraft.barnyardromance.drops.ProductDrops;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;

// Drops by size, sex and age: the newer versions' game tests, then what 1.12.2 hooks in its own way.
public final class DropScenarios {
    private DropScenarios() {
    }

    // Twice the base scale doubles leather; a male of twice his base gets his quarter on top.
    @Scenario
    public static void sizedDropsFollowTheRule(ScenarioHelper helper) {
        EntityCow cow = sized(female(helper, EntityCow.class), "minecraft:cow", Sex.FEMALE, 2.0);
        EntityCow bull = sized(male(helper, EntityCow.class), "minecraft:cow", Sex.MALE, 2.0);
        helper.checkEquals(4, ProductDrops.count(cow, new ItemStack(Items.LEATHER), 2), "the leather of a cow twice her base scale");
        helper.checkEquals(5, ProductDrops.count(bull, new ItemStack(Items.LEATHER), 2), "the leather of a bull twice his base scale");
        helper.checkEquals(2, ProductDrops.count(cow, new ItemStack(Items.STICK), 2), "the sticks of a big cow");
        helper.succeed();
    }

    // Beef follows the meat curve for a base-scale female, whose sex and age factor is 1.
    @Scenario
    public static void meatKeepsItsCurve(ScenarioHelper helper) {
        EntityCow cow = sized(female(helper, EntityCow.class), "minecraft:cow", Sex.FEMALE, 1.0);
        double scale = BarnyardConfig.current().sizeFor("minecraft:cow").femaleScale();
        SizeSettings range = BarnyardConfig.current().defaultSize();
        int lowest = MeatDrop.count(scale, range.smallest(), range.largest(), 0.0);
        int highest = MeatDrop.count(scale, range.smallest(), range.largest(), 0.999);
        for (int i = 0; i < 20; i++) {
            int beef = ProductDrops.count(cow, new ItemStack(Items.BEEF), 2);
            helper.check(beef >= lowest && beef <= highest, "a base-scale cow dropped " + beef + " beef, outside " + lowest + "-" + highest);
        }
        helper.succeed();
    }

    // Four times the base scale gives at least four wool, which vanilla's 1-3 never reaches.
    @Scenario
    public static void bigSheepShearMoreWool(ScenarioHelper helper) {
        EntitySheep sheep = sized(female(helper, EntitySheep.class), "minecraft:sheep", Sex.FEMALE, 4.0);
        helper.rightClick(helper.player(), sheep, new ItemStack(Items.SHEARS));
        int wool = dropped(helper, WOOL);
        helper.check(wool >= 4 && wool <= 12 && wool % 4 == 0, "a sheep of four times her base scale gave " + wool + " wool");
        helper.succeed();
    }

    @Scenario
    public static void bigSheepGiveADispenserMoreWool(ScenarioHelper helper) {
        EntitySheep sheep = sized(female(helper, EntitySheep.class), "minecraft:sheep", Sex.FEMALE, 4.0);
        MilkScenarios.dispenseShears(helper, sheep);
        int wool = dropped(helper, WOOL);
        helper.check(wool >= 4 && wool <= 12 && wool % 4 == 0, "a dispenser got " + wool + " wool from a sheep of four times her base scale");
        helper.succeed();
    }

    // A real death, through Forge's drops event: a cow past the top of the range drops 8-9 beef, and four times
    // vanilla's 0-2 leather.
    @Scenario
    public static void aBigCowDropsMoreWhenSheDies(ScenarioHelper helper) {
        kill(helper, sized(female(helper, EntityCow.class), "minecraft:cow", Sex.FEMALE, 4.0));
        int beef = dropped(helper, Items.BEEF);
        int leather = dropped(helper, Items.LEATHER);
        helper.check(beef == 8 || beef == 9, "a huge cow dropped " + beef + " beef");
        helper.check(leather <= 8 && leather % 4 == 0, "a cow of four times her base scale dropped " + leather + " leather");
        helper.succeed();
    }

    @Scenario
    public static void aSmallCowDropsTwoOrThreeBeef(ScenarioHelper helper) {
        kill(helper, sized(female(helper, EntityCow.class), "minecraft:cow", Sex.FEMALE, 0.1));
        int beef = dropped(helper, Items.BEEF);
        helper.check(beef == 2 || beef == 3, "a tiny cow dropped " + beef + " beef");
        helper.succeed();
    }

    // A sheep has one wool, so a hundred times the base scale is a hundred, in stacks that fit and in its colour.
    @Scenario
    public static void aHugeDropSplitsIntoStacks(ScenarioHelper helper) {
        EntitySheep sheep = sized(female(helper, EntitySheep.class), "minecraft:sheep", Sex.FEMALE, 100.0);
        sheep.setFleeceColor(EnumDyeColor.RED);
        kill(helper, sheep);
        helper.checkEquals(100, dropped(helper, WOOL), "the wool of a sheep a hundred times her base scale");
        for (EntityItem drop : helper.entities(EntityItem.class)) {
            ItemStack stack = drop.getItem();
            helper.check(stack.getCount() <= stack.getMaxStackSize(), "a drop of " + stack);
            helper.check(stack.getItem() != WOOL || stack.getMetadata() == EnumDyeColor.RED.getMetadata(), "red wool dropped as " + stack);
        }
        helper.succeed();
    }

    // A species turned off in the config drops what vanilla drops.
    @Scenario
    public static void anUntrackedCowDropsVanillasBeef(ScenarioHelper helper) {
        EntityCow cow = sized(female(helper, EntityCow.class), "minecraft:cow", Sex.FEMALE, 4.0);
        helper.useConfig("{\"species\": {\"minecraft:cow\": {\"enabled\": false}}}");
        kill(helper, cow);
        int beef = dropped(helper, Items.BEEF);
        helper.check(beef >= 1 && beef <= 3, "an untracked cow dropped " + beef + " beef");
        helper.succeed();
    }

    private static final Item WOOL = Item.getItemFromBlock(Blocks.WOOL);

    // A familiar animal of the sex, at a multiple of its species' base scale.
    static <T extends EntityAnimal> T sized(T animal, String species, Sex sex, double times) {
        SizeSettings size = BarnyardConfig.current().sizeFor(species);
        double base = sex == Sex.FEMALE ? size.femaleScale() : size.maleScale();
        AnimalStore.set(animal, AnimalTraits.of(sex, times * base).with(CARE, FamiliarityState.NONE.fed(1.0, -1L)));
        return animal;
    }

    private static void kill(ScenarioHelper helper, EntityAnimal animal) {
        animal.attackEntityFrom(DamageSource.OUT_OF_WORLD, 10_000.0F);
        helper.check(animal.getHealth() <= 0.0F, "the animal didn't die");
    }

    private static int dropped(ScenarioHelper helper, Item item) {
        return helper.entities(EntityItem.class).stream().filter(drop -> drop.getItem().getItem() == item)
                .mapToInt(drop -> drop.getItem().getCount()).sum();
    }
}
