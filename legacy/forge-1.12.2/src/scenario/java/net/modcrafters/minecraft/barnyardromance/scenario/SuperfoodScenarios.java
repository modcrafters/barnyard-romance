package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ResourceLocation;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalData;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.food.SuperfoodItem;
import net.modcrafters.minecraft.barnyardromance.pregnancy.Pregnancy;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyContent;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyNbt;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.PregnancyCare;
import net.modcrafters.minecraft.barnyardromance.pregnancy.api.SkippedTime;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.util.Arrays;
import java.util.Collections;

import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.male;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.pregnancy;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.care;

// Superfoods on 1.12.2: the newer versions' FoodGameTests and CareGameTests for Breeder's Mash and Golden Bran.
public final class SuperfoodScenarios {
    private SuperfoodScenarios() {
    }

    // Both recipes are there and craft from their tags, and both items carry their two lore lines. (Dairy Mash, the
    // newer test's third, comes with milk.)
    @Scenario
    public static void superfoodRecipesLoad(ScenarioHelper helper) {
        for (String name : Arrays.asList("breeders_mash", "golden_bran")) {
            helper.check(CraftingManager.getRecipe(new ResourceLocation(Constants.MOD_ID, name)) != null, "the " + name + " recipe is missing");
        }
        assertCrafts(helper, PregnancyContent.BREEDERS_MASH, Items.WHEAT, Items.WHEAT, Items.CARROT, Items.BEETROOT);
        assertCrafts(helper, PregnancyContent.GOLDEN_BRAN, Items.WHEAT, Items.WHEAT, Items.SPECKLED_MELON);
        helper.check(craft(helper, Items.WHEAT, Items.WHEAT, Items.APPLE).isEmpty(), "wheat and an apple made a superfood");
        for (Item item : Arrays.asList(PregnancyContent.BREEDERS_MASH, PregnancyContent.GOLDEN_BRAN)) {
            helper.checkEquals(2, ((SuperfoodItem) item).loreKeys().size(), item.getRegistryName() + "'s tooltip lines");
        }
        helper.succeed();
    }

    @Scenario
    public static void superfoodsNeedAPregnantMother(ScenarioHelper helper) {
        EntityCow bull = male(helper, EntityCow.class);
        EntityPlayer player = helper.player();
        helper.rightClick(player, bull, new ItemStack(PregnancyContent.BREEDERS_MASH));
        helper.checkEquals(1, player.getHeldItemMainhand().getCount(), "mash left after a bull was offered it");
        helper.succeed();
    }

    @Scenario
    public static void breedersMashSpeedsAPregnancy(ScenarioHelper helper) {
        EntityCow cow = pregnantCow(helper, 0.5);
        EntityPlayer player = helper.player();
        long now = helper.world().getTotalWorldTime();
        helper.rightClick(player, cow, new ItemStack(PregnancyContent.BREEDERS_MASH, 2));
        helper.rightClick(player, cow, player.getHeldItemMainhand());

        PregnancyCare care = pregnancy(helper, cow).care();
        helper.check(care.boosting(now) && care.boostFactor() == 2.0, "the mash did not boost the pregnancy: " + care);
        helper.checkEquals(1, player.getHeldItemMainhand().getCount(), "mash left after a second one the same day");
        helper.succeed();
    }

    @Scenario
    public static void goldenBranFeedsTheLitter(ScenarioHelper helper) {
        EntityCow cow = pregnantCow(helper, 0.5);
        helper.rightClick(helper.player(), cow, new ItemStack(PregnancyContent.GOLDEN_BRAN));
        double bonus = pregnancy(helper, cow).care().nutritionBonus();
        helper.check(Math.abs(bonus - 0.25) < 1.0e-9, "golden bran gave a nutrition bonus of " + bonus);
        helper.succeed();
    }

    // Superfoods skip the once-a-day feed, but a mother who ate one hasn't gone hungry.
    @Scenario
    public static void superfoodCountsAsEating(ScenarioHelper helper) {
        EntityCow cow = pregnantCow(helper, 0.5);
        helper.rightClick(helper.player(), cow, new ItemStack(PregnancyContent.BREEDERS_MASH));
        long today = GameDay.of(helper.world().getWorldTime());
        helper.checkEquals(today, care(helper, cow).hunger().lastAteDay(), "the day the mother last ate");
        helper.succeed();
    }

    @Scenario
    public static void pregnancyCareSavesAndSyncs(ScenarioHelper helper) {
        PregnancyCare care = PregnancyCare.NONE.boost(100L, 2.0, 24_000L).progress(24_000L, -0.1).improve(0.25);
        AnimalData data = new AnimalData();
        data.setPregnancy(cowPregnancy(10L, 0.5).withCare(care));

        AnimalData saved = new AnimalData();
        saved.read(data.write());
        AnimalData synced = new AnimalData();
        synced.read(data.writeForClient());

        helper.checkEquals(care, saved.pregnancy().get().care(), "the saved care");
        helper.checkEquals(care, synced.pregnancy().get().care(), "the synced care");
        helper.succeed();
    }

    // A pregnancy saved before Stage 4 has no care and carries on as before.
    @Scenario
    public static void oldPregnancyLoadsWithoutCare(ScenarioHelper helper) {
        NBTTagCompound tag = PregnancyNbt.write(cowPregnancy(10L, 0.5).withCare(PregnancyCare.NONE.improve(0.25)));
        tag.removeTag("care");

        Pregnancy loaded = PregnancyNbt.read(tag);

        helper.check(loaded != null, "an old pregnancy didn't load");
        helper.checkEquals(PregnancyCare.NONE, loaded.care(), "an old pregnancy's care");
        helper.check(loaded.conceivedAt() == 10L && loaded.durationTicks() == 66_000L, "an old pregnancy lost its clock");
        helper.succeed();
    }

    static EntityCow pregnantCow(ScenarioHelper helper, double motherFamiliarity) {
        EntityCow cow = female(helper, EntityCow.class);
        AnimalStore.setPregnancy(cow, cowPregnancy(helper.world().getTotalWorldTime(), motherFamiliarity));
        return cow;
    }

    private static Pregnancy cowPregnancy(long conceivedAt, double motherFamiliarity) {
        return new Pregnancy(conceivedAt, 66_000L, "minecraft:cow", 1.0, 1, motherFamiliarity, Growth.wild(), 0.5,
                Collections.<NBTTagCompound>emptyList(), PregnancyCare.NONE, null, SkippedTime.UNSEEN, null, null);
    }

    private static void assertCrafts(ScenarioHelper helper, Item expected, Item... ingredients) {
        ItemStack result = craft(helper, ingredients);
        helper.check(result.getItem() == expected && result.getCount() == 2,
                Arrays.toString(ingredients) + " crafted " + result + ", not two " + expected.getRegistryName());
    }

    private static ItemStack craft(ScenarioHelper helper, Item... ingredients) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < ingredients.length; i++) {
            grid.setInventorySlotContents(i, new ItemStack(ingredients[i]));
        }
        return CraftingManager.findMatchingResult(grid, helper.world());
    }
}
