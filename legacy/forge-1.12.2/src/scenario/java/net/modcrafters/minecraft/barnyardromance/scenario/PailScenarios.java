package net.modcrafters.minecraft.barnyardromance.scenario;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraftforge.common.util.FakePlayer;
import net.modcrafters.minecraft.barnyardromance.GuiHandler;
import net.modcrafters.minecraft.barnyardromance.GuiIds;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Refusable;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.milk.Lactation;
import net.modcrafters.minecraft.barnyardromance.milk.MilkContent;
import net.modcrafters.minecraft.barnyardromance.pail.ConfigEnabledCondition;
import net.modcrafters.minecraft.barnyardromance.pail.MetalPail;
import net.modcrafters.minecraft.barnyardromance.pail.MilkConversionRecipe;
import net.modcrafters.minecraft.barnyardromance.pail.MilkFluids;
import net.modcrafters.minecraft.barnyardromance.pail.PailContainer;
import net.modcrafters.minecraft.barnyardromance.pail.PailContent;
import net.modcrafters.minecraft.barnyardromance.pail.PailContents;
import net.modcrafters.minecraft.barnyardromance.pail.PailFluids;
import net.modcrafters.minecraft.barnyardromance.pail.PailItem;
import net.modcrafters.minecraft.barnyardromance.pail.PailTints;
import net.modcrafters.minecraft.hearthlib.util.GameDay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.milk.MilkSlices.LACTATION;
import static net.modcrafters.minecraft.barnyardromance.scenario.BreedingScenarios.female;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.assertFamiliarity;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.traits;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.withFamiliarity;
import static net.modcrafters.minecraft.barnyardromance.scenario.MilkScenarios.mother;

// The pails on 1.12.2: the newer versions' PailGameTests. 1.12.2 has no goats, so sheep milk stands in for goat milk
// wherever a test needs a second milk, and the window is built directly, as FML opens none for a fake player.
public final class PailScenarios {
    // Familiar enough to be milked but under refusalBelow, with every roll a refusal: a milking that gets as far as the
    // roll is refused, so one that isn't refused never rolled.
    private static final String ALWAYS_REFUSES = "{\"tuning\": {\"refusalBelow\": 0.5, \"refusalChance\": 1.0, \"familiarityThreshold\": 0.3}}";
    private static final double BELOW_REFUSAL = 0.45;
    private static final String GONE = "gone_whey";

    private PailScenarios() {
    }

    @Scenario
    public static void pailsHaveTheirCapacities(ScenarioHelper helper) {
        helper.checkEquals(2000, ((PailItem) PailContent.WOODEN_PAIL).capacity(), "the wooden pail's capacity");
        helper.checkEquals(3000, ((PailItem) PailContent.COPPER_PAIL).capacity(), "the copper pail's capacity");
        helper.checkEquals(5000, ((PailItem) PailContent.IRON_PAIL).capacity(), "the iron pail's capacity");
        helper.succeed();
    }

    @Scenario
    public static void aNewPailIsEmpty(ScenarioHelper helper) {
        for (Item pail : pails()) {
            helper.checkEquals(PailContents.EMPTY, PailItem.contents(new ItemStack(pail)), "a new " + pail.getRegistryName() + "'s contents");
        }
        ItemStack pail = new ItemStack(PailContent.IRON_PAIL);
        PailItem.setContents(pail, new PailContents(MilkFluids.SHEEP, 1000));
        helper.checkEquals(1000, PailItem.contents(pail).amount(), "what the pail kept");
        PailItem.setContents(pail, PailContents.EMPTY);
        helper.checkEquals(PailContents.EMPTY, PailItem.contents(pail), "an emptied pail's contents");
        helper.check(!pail.hasTagCompound(), "an emptied pail kept a tag, so it doesn't stack with a new one");
        helper.succeed();
    }

    @Scenario
    public static void pailsAreInThePailsTag(ScenarioHelper helper) {
        for (Item pail : pails()) {
            helper.check(FoodData.sources().tags().matches("barnyard_romance:pails", pail.getRegistryName().toString(), 0, Collections.<String>emptyList()),
                    pail.getRegistryName() + " isn't in barnyard_romance:pails");
        }
        helper.succeed();
    }

    // 1.12.2 has no copper of its own: the copper pail's recipe takes ingotCopper, which only another mod's copper is.
    // The scenario server's config/barnyard_romance/recipes/copper_pail.json (src/scenario/config) replaces it with
    // bricks, as a pack's file of that name would.
    @Scenario
    public static void pailRecipesCraft(ScenarioHelper helper) {
        helper.checkEquals(PailContent.WOODEN_PAIL, craft(helper, new ItemStack(Blocks.PLANKS, 1, 2)).getItem(), "what birch planks make");
        helper.checkEquals(PailContent.IRON_PAIL, craft(helper, new ItemStack(Items.IRON_INGOT)).getItem(), "what iron makes");
        helper.checkEquals(PailContent.COPPER_PAIL, craft(helper, new ItemStack(Items.BRICK)).getItem(), "what the pack's copper recipe's bricks make");
        assertMetalPail(helper, craft(helper, new ItemStack(Items.BRICK)), "Copper Pail", 0xFF9C70);
        assertMetalPail(helper, craft(helper, new ItemStack(Items.IRON_INGOT)), "Iron Pail", 0xCCD1DE);
        IRecipe copper = CraftingManager.getRecipe(new ResourceLocation("barnyard_romance", "copper_pail"));
        helper.check(copper != null && copper.getIngredients().get(3).apply(new ItemStack(Items.BRICK)),
                "barnyard_romance:copper_pail is still the mod's own recipe, not the pack's");
        helper.succeed();
    }

    // A pack's barnyard_romance:pail_shaped recipe (config/barnyard_romance/recipes/lead_pail.json on the scenario
    // server), with gold ingots standing in for another mod's lead.
    @Scenario
    public static void aCustomMetalPailCrafts(ScenarioHelper helper) {
        ItemStack pail = craft(helper, new ItemStack(Items.GOLD_INGOT));
        helper.checkEquals(PailContent.IRON_PAIL, pail.getItem(), "what the lead recipe makes");
        helper.checkEquals(5000, ((PailItem) pail.getItem()).capacity(), "the lead pail's capacity");
        helper.checkEquals(new ResourceLocation("minecraft", "lead"), MetalPail.material(pail), "the lead pail's material");
        assertMetalPail(helper, pail, "Lead Pail", 0x456578);
        // Filling and emptying the pail keeps what it's made of.
        PailItem.setContents(pail, new PailContents(MilkFluids.COW, 1000));
        PailItem.setContents(pail, PailContents.EMPTY);
        assertMetalPail(helper, pail, "Lead Pail", 0x456578);
        helper.succeed();
    }

    // A pail from the creative tab or /give has no material, so it has its item's name and its variant's tint.
    @Scenario
    public static void aMetalPailWithoutAMaterialIsItsItem(ScenarioHelper helper) {
        ItemStack pail = new ItemStack(PailContent.COPPER_PAIL);
        helper.checkEquals(null, MetalPail.material(pail), "a new copper pail's material");
        helper.checkEquals(PailTints.COPPER, MetalPail.tint(pail, PailTints.COPPER), "a new copper pail's tint");
        helper.succeed();
    }

    private static void assertMetalPail(ScenarioHelper helper, ItemStack pail, String name, int tint) {
        helper.checkEquals(name, pail.getDisplayName(), "the crafted pail's name");
        helper.check(!pail.hasDisplayName(), name + " is named like a renamed item, in italics");
        helper.checkEquals(tint, MetalPail.tint(pail, -1), name + "'s tint");
    }

    @Scenario
    public static void theBowlAndBucketStillCraft(ScenarioHelper helper) {
        helper.checkEquals(Items.BOWL, craftV(helper, new ItemStack(Blocks.PLANKS)).getItem(), "what three planks in a V make");
        helper.checkEquals(Items.BUCKET, craftV(helper, new ItemStack(Items.IRON_INGOT)).getItem(), "what three iron in a V make");
        helper.succeed();
    }

    @Scenario
    public static void milkBucketsMapToTheirFluids(ScenarioHelper helper) {
        helper.checkEquals(Optional.of(MilkFluids.COW), PailFluids.forBucket(Items.MILK_BUCKET), "the milk bucket's fluid");
        helper.checkEquals(Optional.of(MilkFluids.SHEEP), PailFluids.forBucket(MilkContent.SHEEP_MILK_BUCKET), "the sheep milk bucket's fluid");
        // Water isn't a pail fluid, and an empty bucket holds nothing.
        helper.checkEquals(Optional.empty(), PailFluids.forBucket(Items.WATER_BUCKET), "the water bucket's pail fluid");
        helper.checkEquals(Optional.empty(), PailFluids.forBucket(Items.BUCKET), "the empty bucket's fluid");
        helper.succeed();
    }

    @Scenario
    public static void fluidsMapBackToTheirBuckets(ScenarioHelper helper) {
        helper.checkEquals(Optional.of(Items.MILK_BUCKET), PailFluids.bucketFor(MilkFluids.COW), "the bucket milk fills");
        helper.checkEquals(Optional.of(MilkContent.SHEEP_MILK_BUCKET), PailFluids.bucketFor(MilkFluids.SHEEP), "the bucket sheep milk fills");
        helper.checkEquals(Optional.empty(), PailFluids.bucketFor(GONE), "the bucket an unknown fluid fills");
        helper.succeed();
    }

    @Scenario
    public static void pailFluidsAreMilkOnly(ScenarioHelper helper) {
        helper.check(!PailFluids.accepts("water"), "a pail takes water");
        helper.check(!PailFluids.accepts("lava"), "a pail takes lava");
        helper.check(PailFluids.accepts(MilkFluids.COW), "a pail doesn't take milk");
        helper.check(PailFluids.accepts(MilkFluids.SHEEP), "a pail doesn't take sheep milk");
        helper.succeed();
    }

    @Scenario
    public static void milksHaveNamesAndColours(ScenarioHelper helper) {
        helper.checkEquals("fluid.barnyard_romance.sheep_milk", key(PailFluids.name(MilkFluids.SHEEP)), "sheep milk's name");
        // Another mod's milk may be the one registered, with its own key, so all that's sure is that it's translated.
        helper.check(!key(PailFluids.name(MilkFluids.COW)).isEmpty(), "milk's name isn't translated");
        helper.checkEquals(MilkFluids.COW_COLOUR, PailFluids.colour(MilkFluids.COW), "milk's colour");
        helper.checkEquals(0xFDF5E2, PailFluids.colour(MilkFluids.SHEEP), "sheep milk's colour");
        helper.succeed();
    }

    @Scenario
    public static void anUnknownFluidNamesItselfById(ScenarioHelper helper) {
        helper.check(PailFluids.name(GONE).getUnformattedText().contains(GONE), "a fluid that's gone is called " + PailFluids.name(GONE));
        helper.checkEquals(0xFFFFFF, PailFluids.colour(GONE), "a gone fluid's colour");
        helper.succeed();
    }

    @Scenario
    public static void aPailTakesACowsMilk(ScenarioHelper helper) {
        EntityCow cow = mother(helper, EntityCow.class, 0.5);
        Lactation before = traits(helper, cow).get(LACTATION);
        ItemStack pail = new ItemStack(PailContent.IRON_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());

        player.interactOn(cow, EnumHand.MAIN_HAND);

        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.COW, 1000));
        helper.check(!traits(helper, cow).get(LACTATION).equals(before), "the cow wasn't counted as milked");
        helper.succeed();
    }

    @Scenario
    public static void aSecondMilkingAddsToThePail(ScenarioHelper helper) {
        ItemStack pail = new ItemStack(PailContent.IRON_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());

        player.interactOn(mother(helper, EntityCow.class, 0.5), EnumHand.MAIN_HAND);
        player.interactOn(mother(helper, EntityCow.class, 0.5), EnumHand.MAIN_HAND);

        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.COW, 2000));
        helper.succeed();
    }

    @Scenario
    public static void aFullPailSpendsNothing(ScenarioHelper helper) {
        assertSpendsNothing(helper, pail(PailContent.WOODEN_PAIL, MilkFluids.COW, 2000), "message.barnyard_romance.pail.full");
    }

    // Sheep milk stands in for goat milk.
    @Scenario
    public static void aPailOfGoatMilkRefusesACow(ScenarioHelper helper) {
        assertSpendsNothing(helper, pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 1000), "message.barnyard_romance.pail.holds");
    }

    // The pail is turned away before any rule runs: the player is told why, and the cow keeps her milking, her
    // familiarity and her chance to refuse. A bucket on the same cow afterwards is refused, so the roll was armed.
    private static void assertSpendsNothing(ScenarioHelper helper, ItemStack pail, String message) {
        helper.useConfig(ALWAYS_REFUSES);
        EntityCow cow = withFamiliarity(helper, mother(helper, EntityCow.class, 0.5), BELOW_REFUSAL);
        Lactation before = traits(helper, cow).get(LACTATION);
        PailContents contents = PailItem.contents(pail);
        List<ITextComponent> messages = new ArrayList<>();
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, messages);
        long today = GameDay.of(helper.world().getWorldTime());

        EnumActionResult result = player.interactOn(cow, EnumHand.MAIN_HAND);

        helper.checkEquals(EnumActionResult.SUCCESS, result, "what the pail on the cow answered");
        assertHolds(helper, player.getHeldItemMainhand(), pail, contents);
        helper.check(messages.size() == 1 && key(messages.get(0)).equals(message), "the player was told " + messages);
        helper.checkEquals(before, traits(helper, cow).get(LACTATION), "the cow's lactation");
        assertFamiliarity(helper, cow, BELOW_REFUSAL);
        helper.check(!traits(helper, cow).get(CARE).refusals().refused(Refusable.MILKING, today), "the cow refused the pail");

        helper.rightClick(helper.player(), cow, new ItemStack(Items.BUCKET));
        helper.check(traits(helper, cow).get(CARE).refusals().refused(Refusable.MILKING, today), "a bucket wasn't refused either");
        helper.succeed();
    }

    // A dry cow turns the pail away with the bucket's own message, and the pail stays as it was.
    @Scenario
    public static void aPailObeysTheMilkingRules(ScenarioHelper helper) {
        EntityCow cow = female(helper, EntityCow.class);
        AnimalTraits traits = traits(helper, cow);
        AnimalStore.set(cow, traits.with(LACTATION, Lactation.NONE.withGraceGiven()));
        List<ITextComponent> pailMessages = new ArrayList<>();
        ItemStack pail = new ItemStack(PailContent.IRON_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, pailMessages);
        List<ITextComponent> bucketMessages = new ArrayList<>();
        EntityPlayer bucket = holding(helper, new ItemStack(Items.BUCKET), EnumHand.MAIN_HAND, bucketMessages);

        player.interactOn(cow, EnumHand.MAIN_HAND);
        bucket.interactOn(cow, EnumHand.MAIN_HAND);

        assertHolds(helper, player.getHeldItemMainhand(), pail, PailContents.EMPTY);
        helper.checkEquals(Items.BUCKET, bucket.getHeldItemMainhand().getItem(), "what a dry cow gave");
        helper.check(pailMessages.size() == 1 && bucketMessages.size() == 1
                        && key(pailMessages.get(0)).equals("message.barnyard_romance.milk.none")
                        && key(bucketMessages.get(0)).equals("message.barnyard_romance.milk.none"),
                "a dry cow told the pail " + pailMessages + " and the bucket " + bucketMessages);
        helper.succeed();
    }

    // Creative mode keeps a bucket and hands over a new milk bucket; a pail fills where it is instead.
    @Scenario
    public static void aCreativePlayerFillsThePail(ScenarioHelper helper) {
        ItemStack pail = new ItemStack(PailContent.WOODEN_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        player.capabilities.isCreativeMode = true;

        player.interactOn(mother(helper, EntityCow.class, 0.5), EnumHand.MAIN_HAND);

        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.COW, 1000));
        helper.check(!player.inventory.hasItemStack(new ItemStack(Items.MILK_BUCKET)), "the creative player was handed a milk bucket");
        helper.succeed();
    }

    @Scenario
    public static void anOffhandPailFills(ScenarioHelper helper) {
        ItemStack pail = new ItemStack(PailContent.COPPER_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.OFF_HAND, new ArrayList<ITextComponent>());

        player.interactOn(mother(helper, EntitySheep.class, 0.5), EnumHand.OFF_HAND);

        assertHolds(helper, player.getHeldItemOffhand(), pail, new PailContents(MilkFluids.SHEEP, 1000));
        helper.check(player.getHeldItemMainhand().isEmpty(), "the main hand holds " + player.getHeldItemMainhand());
        helper.succeed();
    }

    // An entry naming the iron pail comes before the bucket's, wherever it is in the list; another pail, which the list
    // doesn't name, takes the bucket's milk.
    @Scenario
    public static void aConfigEntryNamingAPailWins(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:sheep\": {\"milk\": ["
                + "{\"bucket\": \"minecraft:bucket\", \"result\": \"barnyard_romance:sheep_milk_bucket\"}, "
                + "{\"bucket\": \"barnyard_romance:iron_pail\", \"result\": \"minecraft:milk_bucket\"}]}}}");
        ItemStack iron = new ItemStack(PailContent.IRON_PAIL);
        EntityPlayer ironPlayer = holding(helper, iron, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        ironPlayer.interactOn(mother(helper, EntitySheep.class, 0.5), EnumHand.MAIN_HAND);
        assertHolds(helper, ironPlayer.getHeldItemMainhand(), iron, new PailContents(MilkFluids.COW, 1000));

        ItemStack wooden = new ItemStack(PailContent.WOODEN_PAIL);
        EntityPlayer woodenPlayer = holding(helper, wooden, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        woodenPlayer.interactOn(mother(helper, EntitySheep.class, 0.5), EnumHand.MAIN_HAND);
        assertHolds(helper, woodenPlayer.getHeldItemMainhand(), wooden, new PailContents(MilkFluids.SHEEP, 1000));
        helper.succeed();
    }

    // A use that no animal takes asks for the window, and the window opens on the pail in that hand, here the offhand.
    @Scenario
    public static void usingAPailOpensItsWindow(ScenarioHelper helper) {
        EntityPlayer player = helper.player();
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        player.setHeldItem(EnumHand.OFF_HAND, pail);

        helper.checkEquals(EnumActionResult.SUCCESS, pail.useItemRightClick(helper.world(), player, EnumHand.OFF_HAND).getType(), "using the pail");
        Object window = new GuiHandler().getServerGuiElement(GuiIds.PAIL, player, helper.world(), EnumHand.OFF_HAND.ordinal(), 0, 0);

        helper.check(window instanceof PailContainer, "the pail's window is " + window);
        PailContainer menu = (PailContainer) window;
        put(menu, player, new ItemStack(Items.BUCKET));
        assertHolds(helper, player.getHeldItemOffhand(), pail, new PailContents(MilkFluids.SHEEP, 1500));
        assertSlot(helper, menu, MilkContent.SHEEP_MILK_BUCKET);
        helper.succeed();
    }

    // Vanilla's empty bucket takes milk through Forge, and the mod's sheep milk by its own bucket.
    @Scenario
    public static void anEmptyBucketTakesAThousand(ScenarioHelper helper) {
        for (String fluid : Arrays.asList(MilkFluids.SHEEP, MilkFluids.COW)) {
            ItemStack pail = pail(PailContent.IRON_PAIL, fluid, 2500);
            EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
            PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

            put(menu, player, new ItemStack(Items.BUCKET));

            assertSlot(helper, menu, PailFluids.bucketFor(fluid).get());
            helper.check(player.inventory.getItemStack().isEmpty(), "the cursor still holds " + player.inventory.getItemStack());
            assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(fluid, 1500));
        }
        helper.succeed();
    }

    @Scenario
    public static void aMilkBucketPoursIn(ScenarioHelper helper) {
        assertBucketPoursIn(helper, MilkContent.SHEEP_MILK_BUCKET, MilkFluids.SHEEP);
    }

    // Vanilla's milk bucket is milk to the pail.
    @Scenario
    public static void aCowMilkBucketPoursIn(ScenarioHelper helper) {
        assertBucketPoursIn(helper, Items.MILK_BUCKET, MilkFluids.COW);
    }

    private static void assertBucketPoursIn(ScenarioHelper helper, Item bucket, String fluid) {
        ItemStack pail = new ItemStack(PailContent.WOODEN_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        put(menu, player, new ItemStack(bucket));

        assertSlot(helper, menu, Items.BUCKET);
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(fluid, 1000));
        helper.succeed();
    }

    // Creative mode: the pail gives its thousand and the empty bucket stays empty.
    @Scenario
    public static void aCreativeEmptyBucketStaysEmpty(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        player.capabilities.isCreativeMode = true;
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        put(menu, player, new ItemStack(Items.BUCKET));

        assertSlot(helper, menu, Items.BUCKET);
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1500));
        helper.succeed();
    }

    // Creative mode: the pail takes a thousand and the milk bucket stays full.
    @Scenario
    public static void aCreativeMilkBucketStaysFull(ScenarioHelper helper) {
        ItemStack pail = new ItemStack(PailContent.WOODEN_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        player.capabilities.isCreativeMode = true;
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        put(menu, player, new ItemStack(MilkContent.SHEEP_MILK_BUCKET));

        assertSlot(helper, menu, MilkContent.SHEEP_MILK_BUCKET);
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1000));
        helper.succeed();
    }

    // An empty container fills from the pail in hand, as much as it takes: here a wooden pail's 2000.
    @Scenario
    public static void anEmptyPailFillsFromTheHeldPail(ScenarioHelper helper) {
        assertPailPour(helper, EnumHand.MAIN_HAND);
    }

    @Scenario
    public static void anOffhandPailPoursIntoAPail(ScenarioHelper helper) {
        assertPailPour(helper, EnumHand.OFF_HAND);
    }

    private static void assertPailPour(ScenarioHelper helper, EnumHand hand) {
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer player = holding(helper, pail, hand, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, hand);

        put(menu, player, new ItemStack(PailContent.WOODEN_PAIL));

        assertSlotPail(helper, menu, PailContent.WOODEN_PAIL, new PailContents(MilkFluids.SHEEP, 2000));
        assertHolds(helper, player.getHeldItem(hand), pail, new PailContents(MilkFluids.SHEEP, 500));
        helper.succeed();
    }

    // A container holding milk pours it into the pail in hand.
    @Scenario
    public static void aPailWithMilkPoursIntoTheHeldPail(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.WOODEN_PAIL, MilkFluids.SHEEP, 500);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        put(menu, player, pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 1000));

        assertSlotPail(helper, menu, PailContent.IRON_PAIL, PailContents.EMPTY);
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1500));
        helper.succeed();
    }

    // Only what fits moves, and the rest stays in the container.
    @Scenario
    public static void aPartialPourLeavesTheRest(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.WOODEN_PAIL, MilkFluids.SHEEP, 1500);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        put(menu, player, pail(PailContent.COPPER_PAIL, MilkFluids.SHEEP, 2000));

        assertSlotPail(helper, menu, PailContent.COPPER_PAIL, new PailContents(MilkFluids.SHEEP, 1500));
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 2000));
        helper.succeed();
    }

    @Scenario
    public static void twoMilksAreRefused(ScenarioHelper helper) {
        assertPailRefused(helper, pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 1000), pail(PailContent.WOODEN_PAIL, MilkFluids.COW, 1000));
    }

    @Scenario
    public static void twoEmptyPailsAreRefused(ScenarioHelper helper) {
        assertPailRefused(helper, new ItemStack(PailContent.IRON_PAIL), new ItemStack(PailContent.WOODEN_PAIL));
    }

    @Scenario
    public static void aFullHeldPailRefusesAPailWithMilk(ScenarioHelper helper) {
        assertPailRefused(helper, pail(PailContent.WOODEN_PAIL, MilkFluids.SHEEP, 2000), pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 1000));
    }

    // Forge's fluid handlers see a pail of a fluid that's no longer registered as empty, but it can't take a second fluid.
    @Scenario
    public static void aPailOfAnUnknownFluidIsRefused(ScenarioHelper helper) {
        assertPailRefused(helper, pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500), pail(PailContent.WOODEN_PAIL, GONE, 1000));
    }

    // The slot refuses the container, which stays on the cursor as it was, and the pail in hand doesn't change.
    private static void assertPailRefused(ScenarioHelper helper, ItemStack pail, ItemStack container) {
        PailContents held = PailItem.contents(pail);
        PailContents offered = PailItem.contents(container);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).isItemValid(container), "the slot takes " + container);
        put(menu, player, container);

        ItemStack carried = player.inventory.getItemStack();
        helper.check(carried.getItem() == container.getItem() && PailItem.contents(carried).equals(offered), "the refused pail became " + carried);
        helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).getHasStack(), "the slot holds " + menu.getSlot(PailContainer.BUCKET_SLOT).getStack());
        assertHolds(helper, player.getHeldItemMainhand(), pail, held);
        helper.succeed();
    }

    // Creative mode: the pail in hand takes the milk, and the pail in the slot keeps it too.
    @Scenario
    public static void aCreativePailPourLeavesTheSlotPail(ScenarioHelper helper) {
        ItemStack pail = new ItemStack(PailContent.IRON_PAIL);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        player.capabilities.isCreativeMode = true;
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        put(menu, player, pail(PailContent.WOODEN_PAIL, MilkFluids.SHEEP, 2000));

        assertSlotPail(helper, menu, PailContent.WOODEN_PAIL, new PailContents(MilkFluids.SHEEP, 2000));
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 2000));
        helper.succeed();
    }

    // The pail the window works on can't go in its own slot, by shift-click or by its hotbar key, even part full.
    @Scenario
    public static void theHeldPailStaysOutOfItsOwnSlot(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.WOODEN_PAIL, MilkFluids.SHEEP, 1000);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);
        int hotbar = -1;
        for (int index = PailContainer.BUCKET_SLOT + 1; index < menu.inventorySlots.size(); index++) {
            if (menu.getSlot(index).getStack() == pail) {
                hotbar = index;
            }
        }
        helper.check(hotbar >= 0, "the held pail isn't in the window's inventory slots");

        helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).isItemValid(pail), "the slot takes the held pail");
        menu.slotClick(hotbar, 0, ClickType.QUICK_MOVE, player);
        assertPailStaysInHand(helper, menu, player, pail, "a shift-click");
        menu.slotClick(PailContainer.BUCKET_SLOT, menu.getSlot(hotbar).getSlotIndex(), ClickType.SWAP, player);
        assertPailStaysInHand(helper, menu, player, pail, "its hotbar key");
        helper.succeed();
    }

    private static void assertPailStaysInHand(ScenarioHelper helper, PailContainer menu, EntityPlayer player, ItemStack pail, String how) {
        helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).getHasStack(), how + " put " + menu.getSlot(PailContainer.BUCKET_SLOT).getStack() + " in the slot");
        helper.check(menu.canInteractWith(player), how + " closed the window");
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1000));
    }

    // Only buckets that trade with this pail go in: not another milk, not water, not anything else.
    @Scenario
    public static void aDifferentMilkBucketIsRefused(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 1000);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        for (Item refused : Arrays.asList(Items.MILK_BUCKET, Items.WATER_BUCKET, Items.STICK)) {
            helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).isItemValid(new ItemStack(refused)), "the slot takes " + refused.getRegistryName());
        }
        put(menu, player, new ItemStack(Items.MILK_BUCKET));

        helper.checkEquals(Items.MILK_BUCKET, player.inventory.getItemStack().getItem(), "what the milk bucket became");
        helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).getHasStack(), "the slot holds " + menu.getSlot(PailContainer.BUCKET_SLOT).getStack());
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1000));
        helper.succeed();
    }

    // A bucket moves exactly 1000 or nothing: 600 doesn't fill one, and 500 free doesn't take one.
    @Scenario
    public static void aBucketNeedsAFullThousand(ScenarioHelper helper) {
        for (String fluid : Arrays.asList(MilkFluids.SHEEP, MilkFluids.COW)) {
            ItemStack low = pail(PailContent.IRON_PAIL, fluid, 600);
            EntityPlayer lowPlayer = holding(helper, low, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
            PailContainer lowMenu = new PailContainer(lowPlayer, EnumHand.MAIN_HAND);
            helper.check(!lowMenu.getSlot(PailContainer.BUCKET_SLOT).isItemValid(new ItemStack(Items.BUCKET)), "a pail of " + fluid + " at 600 takes an empty bucket");
            put(lowMenu, lowPlayer, new ItemStack(Items.BUCKET));
            assertHolds(helper, lowPlayer.getHeldItemMainhand(), low, new PailContents(fluid, 600));

            ItemStack high = pail(PailContent.WOODEN_PAIL, fluid, 1500);
            EntityPlayer highPlayer = holding(helper, high, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
            PailContainer highMenu = new PailContainer(highPlayer, EnumHand.MAIN_HAND);
            ItemStack full = new ItemStack(PailFluids.bucketFor(fluid).get());
            helper.check(!highMenu.getSlot(PailContainer.BUCKET_SLOT).isItemValid(full), "a pail of " + fluid + " with 500 free takes a bucket");
            put(highMenu, highPlayer, full);
            assertHolds(helper, highPlayer.getHeldItemMainhand(), high, new PailContents(fluid, 1500));
        }
        helper.succeed();
    }

    @Scenario
    public static void pourOutEmptiesThePail(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        helper.check(menu.enchantItem(player, PailContainer.POUR_OUT), "pouring out wasn't taken");
        assertHolds(helper, player.getHeldItemMainhand(), pail, PailContents.EMPTY);
        helper.succeed();
    }

    // 1.12.2 hands a window's items back with a packet, so this player needs its connection.
    @Scenario
    public static void closingReturnsTheSlotItem(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer player = helper.playerInWorld();
        player.setHeldItem(EnumHand.MAIN_HAND, pail);
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);
        put(menu, player, new ItemStack(Items.BUCKET));

        menu.onContainerClosed(player);

        helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).getHasStack(), "the slot kept " + menu.getSlot(PailContainer.BUCKET_SLOT).getStack());
        helper.checkEquals(1, count(player, MilkContent.SHEEP_MILK_BUCKET), "sheep milk buckets the player got back");
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1500));
        helper.succeed();
    }

    // Shift-clicking a stack moves one bucket in, which becomes milk; the slot then holds it, so the rest stay put.
    @Scenario
    public static void shiftClickingSixteenBucketsMovesOne(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        player.inventory.setInventorySlotContents(1, new ItemStack(Items.BUCKET, 16));
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        menu.slotClick(menu.inventorySlots.size() - 9 + 1, 0, ClickType.QUICK_MOVE, player);

        assertSlot(helper, menu, MilkContent.SHEEP_MILK_BUCKET);
        helper.checkEquals(15, player.inventory.getStackInSlot(1).getCount(), "empty buckets left in the hotbar");
        helper.checkEquals(15, count(player, Items.BUCKET), "empty buckets in the inventory");
        assertHolds(helper, player.getHeldItemMainhand(), pail, new PailContents(MilkFluids.SHEEP, 1500));
        helper.succeed();
    }

    // However the pail leaves the hand the window is done with it: a copy put in its place, or picked up with the
    // cursor, which leaves an emptied stack behind in the hand. (1.12.2 has no key to swap hands in a window.)
    @Scenario
    public static void movingThePailClosesTheMenu(ScenarioHelper helper) {
        ItemStack copied = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer copiedPlayer = holding(helper, copied, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer copiedMenu = new PailContainer(copiedPlayer, EnumHand.MAIN_HAND);
        helper.check(copiedMenu.canInteractWith(copiedPlayer), "the window closes with the pail still in hand");
        copiedPlayer.setHeldItem(EnumHand.MAIN_HAND, copied.copy());
        helper.check(!copiedMenu.canInteractWith(copiedPlayer), "the window stays open on a copy of the pail");

        ItemStack picked = pail(PailContent.IRON_PAIL, MilkFluids.SHEEP, 2500);
        EntityPlayer pickedPlayer = holding(helper, picked, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer pickedMenu = new PailContainer(pickedPlayer, EnumHand.MAIN_HAND);
        pickedMenu.slotClick(pickedMenu.inventorySlots.size() - 9, 0, ClickType.PICKUP, pickedPlayer);
        helper.check(!pickedMenu.canInteractWith(pickedPlayer), "the window stays open with the pail on the cursor");
        helper.checkEquals(new PailContents(MilkFluids.SHEEP, 2500), PailItem.contents(pickedPlayer.inventory.getItemStack()), "what the pail on the cursor holds");
        helper.succeed();
    }

    // A pail of a fluid that's gone (its mod removed) can still be poured out, but trades no buckets.
    @Scenario
    public static void aDroppedFluidCanStillBePouredOut(ScenarioHelper helper) {
        ItemStack pail = pail(PailContent.IRON_PAIL, GONE, 1500);
        EntityPlayer player = holding(helper, pail, EnumHand.MAIN_HAND, new ArrayList<ITextComponent>());
        PailContainer menu = new PailContainer(player, EnumHand.MAIN_HAND);

        for (Item refused : Arrays.asList(Items.BUCKET, MilkContent.SHEEP_MILK_BUCKET, Items.MILK_BUCKET)) {
            helper.check(!menu.getSlot(PailContainer.BUCKET_SLOT).isItemValid(new ItemStack(refused)), "a pail of " + GONE + " takes " + refused.getRegistryName());
        }
        helper.check(menu.enchantItem(player, PailContainer.POUR_OUT), "pouring out wasn't taken");
        assertHolds(helper, player.getHeldItemMainhand(), pail, PailContents.EMPTY);
        helper.succeed();
    }

    // Sheep milk stands in for goat milk.
    @Scenario
    public static void goatMilkConvertsToMilk(ScenarioHelper helper) {
        MilkConversionRecipe recipe = new MilkConversionRecipe();
        InventoryCrafting one = grid(new ItemStack(MilkContent.SHEEP_MILK_BUCKET));
        helper.check(recipe.matches(one, helper.world()), "the recipe doesn't match sheep milk");
        helper.checkEquals(Items.MILK_BUCKET, recipe.getCraftingResult(one).getItem(), "what sheep milk makes");
        // Two buckets, or a bucket with something else, aren't a conversion.
        helper.check(!recipe.matches(grid(new ItemStack(MilkContent.SHEEP_MILK_BUCKET), new ItemStack(MilkContent.SHEEP_MILK_BUCKET)), helper.world()),
                "two milk buckets convert");
        helper.check(!recipe.matches(grid(new ItemStack(MilkContent.SHEEP_MILK_BUCKET), new ItemStack(Items.WHEAT)), helper.world()),
                "a milk bucket and wheat convert");
        helper.succeed();
    }

    // The sheep milk bucket returns an empty bucket as a craft remainder, so the recipe has to say it returns nothing.
    @Scenario
    public static void conversionLeavesNoBucket(ScenarioHelper helper) {
        for (ItemStack left : new MilkConversionRecipe().getRemainingItems(grid(new ItemStack(MilkContent.SHEEP_MILK_BUCKET)))) {
            helper.check(left.isEmpty(), "the conversion leaves " + left);
        }
        helper.succeed();
    }

    @Scenario
    public static void vanillaMilkDoesNotConvert(ScenarioHelper helper) {
        helper.check(!new MilkConversionRecipe().matches(grid(new ItemStack(Items.MILK_BUCKET)), helper.world()), "vanilla's milk bucket converts to itself");
        helper.succeed();
    }

    @Scenario
    public static void aPailDoesNotConvert(ScenarioHelper helper) {
        for (Item pail : pails()) {
            for (ItemStack stack : Arrays.asList(new ItemStack(pail), pail(pail, MilkFluids.SHEEP, 1000))) {
                helper.check(!new MilkConversionRecipe().matches(grid(stack), helper.world()), "a pail converts: " + stack);
            }
        }
        helper.succeed();
    }

    // Recipes load once, at startup, so this is two checks that together cover it: a default run has no conversion
    // loaded, and the condition follows the config.
    @Scenario
    public static void conversionLoadsOnlyWhenSwitchedOn(ScenarioHelper helper) {
        helper.check(!BarnyardConfig.current().milkConversion(), "the run has the conversion switched on");
        helper.check(CraftingManager.getRecipe(new ResourceLocation("barnyard_romance", "milk_conversion")) == null,
                "the conversion recipe is loaded with the switch off");
        helper.check(CraftingManager.findMatchingRecipe(grid(new ItemStack(MilkContent.SHEEP_MILK_BUCKET)), helper.world()) == null,
                "a sheep milk bucket alone crafts something");
        helper.check(!ConfigEnabledCondition.test("milkConversion"), "the condition passes with the switch off");
        helper.useConfig("{\"milkConversion\": true}");
        helper.check(ConfigEnabledCondition.test("milkConversion"), "the condition fails with the switch on");
        helper.check(!ConfigEnabledCondition.test("notASwitch"), "an unknown key passes");
        helper.succeed();
    }

    // --- helpers ---

    private static List<Item> pails() {
        return Arrays.asList(PailContent.WOODEN_PAIL, PailContent.COPPER_PAIL, PailContent.IRON_PAIL);
    }

    static ItemStack pail(Item item, String fluid, int amount) {
        ItemStack pail = new ItemStack(item);
        PailItem.setContents(pail, new PailContents(fluid, amount));
        return pail;
    }

    // A fake player holding this very stack in the hand, keeping the overlay messages it's sent.
    static EntityPlayer holding(ScenarioHelper helper, ItemStack stack, EnumHand hand, List<ITextComponent> messages) {
        EntityPlayer standIn = helper.player();
        String name = "listener" + UUID.randomUUID().toString().substring(0, 8);
        FakePlayer player = new FakePlayer(helper.world(), new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name)) {
            @Override
            public void sendStatusMessage(ITextComponent message, boolean actionBar) {
                messages.add(message);
            }
        };
        player.setLocationAndAngles(standIn.posX, standIn.posY, standIn.posZ, 0.0F, 0.0F);
        player.setHeldItem(hand, stack);
        return player;
    }

    // The pail is still the very stack the player held, filled where it is or left alone, and holds this.
    static void assertHolds(ScenarioHelper helper, ItemStack held, ItemStack pail, PailContents expected) {
        helper.check(held == pail, "the pail in hand was replaced by " + held);
        helper.checkEquals(expected, PailItem.contents(held), "what the pail holds");
    }

    // The cursor puts this down on the window's slot, as a left click does.
    private static void put(PailContainer menu, EntityPlayer player, ItemStack stack) {
        player.inventory.setItemStack(stack);
        menu.slotClick(PailContainer.BUCKET_SLOT, 0, ClickType.PICKUP, player);
    }

    private static void assertSlot(ScenarioHelper helper, PailContainer menu, Item expected) {
        ItemStack held = menu.getSlot(PailContainer.BUCKET_SLOT).getStack();
        helper.check(held.getItem() == expected && held.getCount() == 1, "the slot holds " + held + ", not one " + expected.getRegistryName());
    }

    private static void assertSlotPail(ScenarioHelper helper, PailContainer menu, Item expected, PailContents contents) {
        assertSlot(helper, menu, expected);
        helper.checkEquals(contents, PailItem.contents(menu.getSlot(PailContainer.BUCKET_SLOT).getStack()), "what the slot's pail holds");
    }

    private static int count(EntityPlayer player, Item item) {
        int count = 0;
        for (int slot = 0; slot < player.inventory.getSizeInventory(); slot++) {
            ItemStack stack = player.inventory.getStackInSlot(slot);
            count += stack.getItem() == item ? stack.getCount() : 0;
        }
        return count;
    }

    private static String key(ITextComponent text) {
        return text instanceof TextComponentTranslation ? ((TextComponentTranslation) text).getKey() : "";
    }

    // The stacks in the grid's first slots, the rest empty.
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

    // A stick above a V of the material.
    private static ItemStack craft(ScenarioHelper helper, ItemStack material) {
        return result(helper, ItemStack.EMPTY, new ItemStack(Items.STICK), ItemStack.EMPTY,
                material.copy(), ItemStack.EMPTY, material.copy(),
                ItemStack.EMPTY, material.copy(), ItemStack.EMPTY);
    }

    // Three of the material in a V, which vanilla's bowl and bucket use.
    private static ItemStack craftV(ScenarioHelper helper, ItemStack material) {
        return result(helper, material.copy(), ItemStack.EMPTY, material.copy(),
                ItemStack.EMPTY, material.copy(), ItemStack.EMPTY,
                ItemStack.EMPTY, ItemStack.EMPTY, ItemStack.EMPTY);
    }

    private static ItemStack result(ScenarioHelper helper, ItemStack... slots) {
        InventoryCrafting grid = grid(slots);
        IRecipe recipe = CraftingManager.findMatchingRecipe(grid, helper.world());
        return recipe == null ? ItemStack.EMPTY : recipe.getCraftingResult(grid);
    }
}
