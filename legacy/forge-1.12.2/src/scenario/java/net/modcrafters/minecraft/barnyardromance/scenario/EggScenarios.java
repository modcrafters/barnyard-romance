package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.modcrafters.minecraft.barnyardromance.eggs.LayInNestTask;
import net.minecraft.util.EnumHand;
import net.minecraft.item.Item;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.projectile.EntityEgg;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.ClickType;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.oredict.OreDictionary;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.breeding.ScaleRoll;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Lineage;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.EggSettings;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.EggData;
import net.modcrafters.minecraft.barnyardromance.eggs.EggLaying;
import net.modcrafters.minecraft.barnyardromance.eggs.EggRules;
import net.modcrafters.minecraft.barnyardromance.eggs.EggSlices;
import net.modcrafters.minecraft.barnyardromance.eggs.EggStacks;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsContent;
import net.modcrafters.minecraft.barnyardromance.eggs.FertilizedEggItem;
import net.modcrafters.minecraft.barnyardromance.eggs.Laying;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxBlock;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxContainer;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxTile;
import net.modcrafters.minecraft.barnyardromance.eggs.ThrownFertilizedEgg;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEgg;
import net.modcrafters.minecraft.barnyardromance.eggs.WildEggs;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// Hens, roosters, the nesting box, fertilized eggs and hatching on 1.12.2, named after the newer versions'
// EggGameTests. A hen's eggs are made due by giving her today's laying with every egg due now (dueNow); the plan
// itself is tested on its own.
public final class EggScenarios {
    // Morning on the overworld clock, a few days in, so yesterday exists.
    private static final long MORNING = 10L * GameDay.TICKS + 1_000L;
    // A hen sits a quarter of an hour for one egg, then comes out.
    private static final int ONE_EGG_SIT = EggRules.sitTicks(1);

    private EggScenarios() {
    }

    // ---- Laying -----------------------------------------------------------------------------------------------

    @Scenario
    public static void vanillaEggTimerIsOff(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 3.5, 4.5);
        hen.timeUntilNextEgg = 1;
        helper.runAfter(5, () -> {
            helper.check(hen.timeUntilNextEgg > 1000, "vanilla's egg timer still counts down: " + hen.timeUntilNextEgg);
            helper.check(eggsOnGround(helper).isEmpty(), "vanilla's timer laid an egg");
            helper.succeed();
        });
    }

    @Scenario
    public static void excludedChickensLayLikeVanilla(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:chicken\": {\"enabled\": false}}}");
        EntityChicken hen = helper.spawn(EntityChicken.class, 3.5, 4.5);
        hen.timeUntilNextEgg = 3;
        helper.succeedWhen(() -> helper.check(!eggsOnGround(helper).isEmpty(), "an excluded chicken laid no egg by vanilla's timer"));
    }

    @Scenario
    public static void henLaysHerDailyEggsOnTheGround(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        dueNow(hen, 1);
        helper.succeedWhen(() -> {
            helper.checkEquals(1, count(eggsOnGround(helper), Items.EGG), "plain eggs on the ground");
            helper.checkEquals(1, laying(hen).laid(), "eggs she counts as laid");
        });
    }

    @Scenario
    public static void dueEggsAreLaidTogether(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        dueNow(hen, 3);
        helper.succeedWhen(() -> helper.checkEquals(3, count(eggsOnGround(helper), Items.EGG), "eggs laid at once"));
    }

    @Scenario
    public static void skippedEggsAreNotLaid(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        long clock = WorldClock.overworld(helper.world());
        int longAgo = GameDay.ticksSinceMidnight(clock) - 1_000;
        AnimalStore.set(hen, AnimalStore.get(hen).get().with(EggSlices.LAYING,
                new Laying(GameDay.of(clock), Collections.nCopies(2, longAgo), 0, 0)));
        helper.runAfter(5, () -> {
            helper.check(eggsOnGround(helper).isEmpty(), "eggs she wasn't there for were laid");
            helper.checkEquals(2, laying(hen).next(), "eggs behind her");
            helper.checkEquals(0, laying(hen).laid(), "eggs she counts as laid");
            helper.succeed();
        });
    }

    @Scenario
    public static void largeHappyHenPlansThree(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = helper.spawn(EntityChicken.class, 3.5, 4.5);
        SizeSettings size = BarnyardConfig.current().sizeFor("minecraft:chicken");
        long today = GameDay.of(MORNING);
        AnimalStore.set(hen, AnimalTraits.of(Sex.FEMALE, ScaleRoll.fromPercent(Sex.FEMALE, size, 0.95)).withSizeRange(size)
                .with(CARE, FamiliarityState.NONE.fed(1.0, -1L).withHunger(new Hunger(today, today - 1L, -1L))));
        helper.succeedWhen(() -> helper.checkEquals(3, laying(hen).planned(), "eggs a large, happy hen plans"));
    }

    @Scenario
    public static void hungryHenPlansNone(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = helper.spawn(EntityChicken.class, 3.5, 4.5);
        long today = GameDay.of(MORNING);
        AnimalStore.set(hen, AnimalTraits.of(Sex.FEMALE, 1.0)
                .with(CARE, FamiliarityState.NONE.fed(1.0, -1L).withHunger(new Hunger(today, today - 2L, today - 1L))));
        helper.succeedWhen(() -> {
            helper.checkEquals(today, laying(hen).day(), "the day she planned");
            helper.checkEquals(0, laying(hen).planned(), "eggs a hen hungry yesterday plans");
        });
    }

    @Scenario
    public static void roosterAndChickLayNothing(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken rooster = rooster(helper, 3.5, 4.5);
        EntityChicken chick = hen(helper, 5.5, 4.5);
        chick.setGrowingAge(-24000);
        dueNow(rooster, 2);
        dueNow(chick, 2);
        helper.runAfter(5, () -> {
            helper.check(!EggLaying.isLayingHen(rooster), "a rooster lays");
            helper.check(!EggLaying.isLayingHen(chick), "a chick lays");
            helper.check(eggsOnGround(helper).isEmpty(), "a rooster or a chick laid an egg");
            helper.succeed();
        });
    }

    @Scenario
    public static void seedsNeverBreedChickens(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 3.5, 4.5);
        EntityChicken rooster = rooster(helper, 5.5, 4.5);
        EntityPlayer player = helper.player();
        helper.rightClick(player, hen, new ItemStack(Items.WHEAT_SEEDS, 8));
        helper.rightClick(player, rooster, new ItemStack(Items.WHEAT_SEEDS, 8));
        helper.check(!hen.isInLove() && !rooster.isInLove(), "seeds put a chicken in love");
        helper.runAfter(100, () -> {
            helper.check(BreedingScenarios.babies(helper, EntityChicken.class).isEmpty(), "seeds bred a chick");
            helper.succeed();
        });
    }

    // ---- Roosters ----------------------------------------------------------------------------------------------

    @Scenario
    public static void groundEggsArePlainWithARooster(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        rooster(helper, 5.5, 4.5);
        dueNow(hen, 2);
        helper.succeedWhen(() -> {
            helper.checkEquals(2, count(eggsOnGround(helper), Items.EGG), "plain eggs on the ground");
            helper.checkEquals(0, count(eggsOnGround(helper), EggsContent.FERTILIZED_EGG), "fertilized eggs on the ground");
        });
    }

    @Scenario(timeoutTicks = 700)
    public static void boxEggIsFertilizedWithAFedRooster(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        EntityChicken rooster = rooster(helper, 3.5, 6.5);
        rooster.setNoAI(true);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        dueNow(hen, 1);
        helper.succeedWhen(() -> {
            EggData egg = onlyEgg(helper, box);
            helper.checkEquals(hen.getUniqueID(), egg.mother(), "the egg's mother");
            helper.checkEquals(rooster.getUniqueID(), egg.father(), "the egg's father");
        });
    }

    @Scenario
    public static void closestRoosterIsTheFather(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 3.5, 4.5);
        hen.setNoAI(true);
        EntityChicken far = rooster(helper, 3.5, 8.5);
        EntityChicken near = rooster(helper, 3.5, 5.5);
        far.setNoAI(true);
        near.setNoAI(true);
        ItemStack egg = EggLaying.fertilizedEgg(hen, new java.util.HashMap<>()).orElse(ItemStack.EMPTY);
        helper.check(EggStacks.data(egg) != null, "no fertilized egg with roosters near");
        helper.checkEquals(near.getUniqueID(), EggStacks.data(egg).father(), "the father");
        helper.succeed();
    }

    @Scenario
    public static void aRoosterInAnotherPenDoesNotFertilize(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 2.5, 4.5);
        hen.setNoAI(true);
        EntityChicken rooster = rooster(helper, 6.5, 4.5);
        rooster.setNoAI(true);
        for (int z = 0; z < helper.plotSize(); z++) {
            helper.world().setBlockState(helper.pos(4, 0, z), Blocks.OAK_FENCE.getDefaultState());
        }
        helper.check(!EggLaying.fertilizedEgg(hen, new java.util.HashMap<>()).isPresent(), "a rooster behind a fence fathered an egg");
        helper.succeed();
    }

    // ---- The hen and the box ------------------------------------------------------------------------------------

    @Scenario(timeoutTicks = 700)
    public static void henLaysIntoANearbyBox(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 2.5, 4.5);
        UUID id = hen.getUniqueID();
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        dueNow(hen, 1);
        helper.once(box::occupied, () -> {
            helper.check(hen.isDead, "the hen is still out while sitting");
            helper.checkEquals(id, box.occupant().id(), "who sits in the box");
            helper.succeedWhen(() -> {
                helper.check(!box.occupied(), "the hen is still sitting");
                helper.checkEquals(1, count(box, Items.EGG), "plain eggs in the box");
                helper.check(eggsOnGround(helper).isEmpty(), "an egg was laid on the ground");
                helper.check(helper.world().getEntityFromUuid(id) != null, "the hen didn't come back out");
            });
        });
    }

    @Scenario(timeoutTicks = 700)
    public static void henUsesABoxWithAFenceOnTop(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 2.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        helper.world().setBlockState(helper.pos(6, 1, 4), Blocks.OAK_FENCE.getDefaultState());
        dueNow(hen, 1);
        helper.succeedWhen(() -> helper.check(box.occupied() || count(box, Items.EGG) == 1, "the hen didn't get into a box with a fence on top"));
    }

    @Scenario
    public static void unreachableBoxGivesUp(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 2.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        CourtshipScenarios.fenceAround(helper, hen);
        dueNow(hen, 1);
        helper.succeedWhen(() -> {
            helper.checkEquals(1, count(eggsOnGround(helper), Items.EGG), "eggs laid on the ground");
            helper.check(!box.occupied() && box.isEmpty(), "a fenced-in hen got into the box");
        });
    }

    @Scenario
    public static void leashedHenLaysOnTheGround(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 2.5, 4.5);
        hen.setLeashHolder(helper.playerInWorld(), false);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        dueNow(hen, 1);
        helper.succeedWhen(() -> {
            helper.checkEquals(1, count(eggsOnGround(helper), Items.EGG), "eggs laid on the ground");
            helper.check(box.isEmpty(), "a leashed hen laid in the box");
        });
    }

    @Scenario
    public static void henSitsLongerForMoreEggs(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        long now = helper.world().getTotalWorldTime();
        List<ItemStack> eggs = Collections.nCopies(3, new ItemStack(Items.EGG));
        helper.check(box.enter(hen, eggs, now), "the hen didn't go in");
        helper.checkEquals(now + EggRules.sitTicks(3), box.occupant().exitAt(), "when she comes out");
        helper.check(EggRules.sitTicks(3) > EggRules.sitTicks(1), "three eggs take no longer than one");
        helper.succeed();
    }

    @Scenario
    public static void sittingHenReservesHerSlot(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        helper.check(box.enter(hen, Collections.singletonList(new ItemStack(Items.EGG)), helper.world().getTotalWorldTime()), "the hen didn't go in");
        int hers = box.occupant().slot();
        helper.check(box.canPlaceEgg(new ItemStack(Items.EGG)) != hers, "a plain egg would go in the sitting hen's nest");
        helper.check(box.canPlaceEgg(fertilized(helper, 1000L)) != hers, "a fertilized egg would go in the sitting hen's nest");
        helper.succeed();
    }

    @Scenario(timeoutTicks = 600)
    public static void boxTakesEveryEggOfASitting(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        List<ItemStack> eggs = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            eggs.add(fertilized(helper, 20_000L));
        }
        helper.check(box.enter(hen, eggs, helper.world().getTotalWorldTime()), "the hen didn't go in");
        helper.succeedWhen(() -> {
            helper.check(!box.occupied(), "the hen is still sitting");
            helper.checkEquals(3, count(box, EggsContent.FERTILIZED_EGG), "fertilized eggs in the box");
        });
    }

    @Scenario(timeoutTicks = 600)
    public static void eggsThatDoNotFitComeOutWithHer(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        for (int i = 0; i < NestingBoxTile.SLOTS - 1; i++) {
            box.placeEgg(fertilized(helper, 20_000L));
        }
        List<ItemStack> eggs = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            eggs.add(fertilized(helper, 20_000L));
        }
        helper.check(box.enter(hen, eggs, helper.world().getTotalWorldTime()), "the hen didn't go in");
        helper.succeedWhen(() -> {
            helper.check(!box.occupied(), "the hen is still sitting");
            helper.checkEquals(NestingBoxTile.SLOTS, count(box, EggsContent.FERTILIZED_EGG), "eggs in the box");
            List<EntityItem> outside = eggsOnGround(helper);
            helper.checkEquals(2, count(outside, EggsContent.FERTILIZED_EGG), "eggs left in front of the box");
            for (EntityItem item : outside) {
                helper.check(WildEggs.wild(item.getItem()), "an egg left outside the box kept its parents");
            }
        });
    }

    @Scenario
    public static void secondHenDoesNotShareABox(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken first = hen(helper, 5.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        helper.check(box.enter(first, Collections.singletonList(new ItemStack(Items.EGG)), helper.world().getTotalWorldTime()), "the first hen didn't go in");
        EntityChicken second = hen(helper, 2.5, 4.5);
        dueNow(second, 1);
        helper.succeedWhen(() -> {
            helper.checkEquals(1, count(eggsOnGround(helper), Items.EGG), "the second hen's eggs on the ground");
            helper.checkEquals(first.getUniqueID(), box.occupant().id(), "who sits in the box");
        });
    }

    @Scenario(timeoutTicks = 400)
    public static void henComesOutDespiteACopy(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        UUID id = hen.getUniqueID();
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        helper.check(box.enter(hen, Collections.singletonList(new ItemStack(Items.EGG)), helper.world().getTotalWorldTime()), "the hen didn't go in");
        helper.runAfter(2, () -> {
            EntityChicken copy = new EntityChicken(helper.world());
            copy.setUniqueId(id);
            copy.setLocationAndAngles(helper.pos(2, 0, 2).getX() + 0.5, helper.pos(2, 0, 2).getY(), helper.pos(2, 0, 2).getZ() + 0.5, 0.0F, 0.0F);
            helper.check(helper.world().spawnEntity(copy), "the copy wasn't added");
            box.finishSitting();
            helper.check(!box.occupied(), "the hen stayed in because of a copy");
            helper.checkEquals(2, helper.entities(EntityChicken.class).size(), "chickens: the copy and the hen");
            helper.succeed();
        });
    }

    @Scenario
    public static void boxSurvivesSaveWithHen(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        UUID id = hen.getUniqueID();
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(fertilized(helper, 5_000L));
        helper.check(box.enter(hen, Collections.singletonList(new ItemStack(Items.EGG)), helper.world().getTotalWorldTime()), "the hen didn't go in");
        NBTTagCompound saved = box.writeToNBT(new NBTTagCompound());
        NestingBoxTile loaded = new NestingBoxTile();
        loaded.readFromNBT(saved);
        helper.check(loaded.occupied(), "the hen didn't stay in the box through a save");
        helper.checkEquals(id, loaded.occupant().id(), "who sits in the loaded box");
        helper.checkEquals(box.occupant().exitAt(), loaded.occupant().exitAt(), "when she comes out");
        helper.checkEquals(1, count(loaded, EggsContent.FERTILIZED_EGG), "the egg in the loaded box");
        helper.succeed();
    }

    @Scenario
    public static void breakingBoxReleasesHenAndEggs(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        UUID id = hen.getUniqueID();
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(fertilized(helper, 5_000L));
        helper.check(box.enter(hen, Collections.singletonList(fertilized(helper, 5_000L)), helper.world().getTotalWorldTime()), "the hen didn't go in");
        helper.world().destroyBlock(helper.pos(6, 0, 4), true);
        helper.runAfter(1, () -> {
            helper.check(helper.world().getEntityFromUuid(id) != null, "the hen was lost with the box");
            List<EntityItem> dropped = eggsOnGround(helper);
            helper.checkEquals(2, count(dropped, EggsContent.FERTILIZED_EGG), "eggs dropped from the box");
            for (EntityItem item : dropped) {
                if (EggStacks.isFertilized(item.getItem())) {
                    helper.check(WildEggs.wild(item.getItem()), "a dropped egg kept its parents");
                }
            }
            helper.succeed();
        });
    }

    // Her animal's mod is gone, or another mod won't let her join the world: breaking the box mustn't lose her. The box
    // drops as an item that still holds her, and placed again it has her in it, ready to try again.
    @Scenario
    public static void aHenWhoCannotComeOutStaysInTheDroppedBox(ScenarioHelper helper) {
        EntityChicken hen = hen(helper, 5.5, 4.5);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        helper.check(box.enter(hen, Collections.singletonList(new ItemStack(Items.EGG)), helper.world().getTotalWorldTime()), "the hen didn't go in");
        NBTTagCompound saved = box.occupant().hen();
        saved.setString("id", "barnyard_romance:no_such_bird");
        helper.world().destroyBlock(helper.pos(6, 0, 4), true);

        List<ItemStack> boxes = new ArrayList<>();
        for (EntityItem item : helper.entities(EntityItem.class)) {
            if (item.getItem().getItem() == Item.getItemFromBlock(EggsContent.NESTING_BOX)) {
                boxes.add(item.getItem().copy());
                item.setDead();
            }
        }
        helper.checkEquals(1, boxes.size(), "boxes dropped");
        FakePlayer player = helper.playerInWorld();
        player.setHeldItem(EnumHand.MAIN_HAND, boxes.get(0));
        boxes.get(0).onItemUse(player, helper.world(), helper.pos(6, -1, 4), EnumHand.MAIN_HAND, EnumFacing.UP, 0.5F, 1.0F, 0.5F);
        NestingBoxTile placed = (NestingBoxTile) helper.world().getTileEntity(helper.pos(6, 0, 4));
        helper.check(placed != null && placed.occupied(), "the placed box doesn't hold the hen");
        helper.checkEquals(saved, placed.occupant().hen(), "the hen in the placed box");
        helper.check(placed.occupant().eggs().isEmpty(), "her eggs dropped and are in the box too");
        helper.succeed();
    }

    // From a side or from no side at all: plain eggs come out, as they do for a hopper, and fertilized ones stay.
    @Scenario
    public static void pipesTakeOnlyPlainEggsFromANestingBox(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        for (EnumFacing side : new EnumFacing[]{EnumFacing.DOWN, EnumFacing.NORTH, null}) {
            box.setInventorySlotContents(0, new ItemStack(Items.EGG, 2));
            box.setInventorySlotContents(1, fertilized(helper, 5_000L));
            IItemHandler pipe = box.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
            helper.check(pipe != null, "the nesting box has no item capability from " + side);
            int taken = 0;
            for (int slot = 0; slot < pipe.getSlots(); slot++) {
                taken += pipe.extractItem(slot, 8, false).getCount();
            }
            helper.checkEquals(2, taken, "eggs a pipe took from " + side);
            helper.check(EggStacks.isFertilized(box.getStackInSlot(1)), "a pipe from " + side + " took the fertilized egg");
        }
        helper.succeed();
    }

    // She unloads halfway to the box, with her eggs already counted and paid for by the rooster. Loaded again, she sets
    // off with the same eggs, and he doesn't pay twice.
    @Scenario(timeoutTicks = 400)
    public static void aHenUnloadedOnHerWayKeepsHerEggs(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 2.5, 4.5);
        NestingBoxTile box = box(helper, 7, 4, EnumFacing.WEST);
        dueNow(hen, 2);
        helper.once(() -> LayInNestTask.target(hen).isPresent(), () -> {
            EntityChicken back = unloadedAndBack(helper, hen);
            helper.runAfter(1, () -> {
                helper.check(LayInNestTask.target(back).isPresent() || box.occupied(), "she forgot the eggs she was taking to the box");
                helper.once(box::occupied, () -> {
                    helper.checkEquals(2, box.occupant().eggs().size(), "eggs she took into the box");
                    box.finishSitting();
                    helper.checkEquals(2, count(box, Items.EGG), "eggs in the box");
                    helper.runAfter(5, () -> {
                        EntityChicken out = (EntityChicken) helper.world().getEntityFromUuid(back.getUniqueID());
                        helper.check(!LayInNestTask.target(out).isPresent(), "she set off again with eggs she has laid");
                        helper.check(eggsOnGround(helper).isEmpty(), "she laid her eggs twice");
                        helper.succeed();
                    });
                });
            });
        });
    }

    // The box is gone by the time she's back, so she lays where she is, once.
    @Scenario
    public static void aHenBackWithNoBoxLaysOnTheGround(ScenarioHelper helper) {
        helper.setClock(MORNING);
        EntityChicken hen = hen(helper, 2.5, 4.5);
        box(helper, 7, 4, EnumFacing.WEST);
        dueNow(hen, 2);
        helper.once(() -> LayInNestTask.target(hen).isPresent(), () -> {
            helper.world().setBlockToAir(helper.pos(7, 0, 4));
            unloadedAndBack(helper, hen);
            helper.runAfter(5, () -> {
                helper.checkEquals(2, count(eggsOnGround(helper), Items.EGG), "eggs she laid on the ground");
                helper.succeed();
            });
        });
    }

    // The hen saved with her chunk and loaded again, as a new entity.
    private static EntityChicken unloadedAndBack(ScenarioHelper helper, EntityChicken hen) {
        NBTTagCompound saved = new NBTTagCompound();
        helper.check(hen.writeToNBTAtomically(saved), "the hen didn't save");
        helper.world().removeEntityDangerously(hen);
        EntityChicken back = (EntityChicken) EntityList.createEntityFromNBT(saved, helper.world());
        helper.check(helper.world().spawnEntity(back), "the world refused the loaded hen");
        return back;
    }

    // ---- The box's nests ---------------------------------------------------------------------------------------

    @Scenario
    public static void boxRecipe(ScenarioHelper helper) {
        InventoryCrafting grid = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        ItemStack plank = new ItemStack(Blocks.PLANKS, 1, 2);
        for (int slot : new int[]{0, 2, 3, 5, 6, 7, 8}) {
            grid.setInventorySlotContents(slot, plank.copy());
        }
        grid.setInventorySlotContents(4, new ItemStack(Items.WHEAT));
        ItemStack made = CraftingManager.findMatchingResult(grid, helper.world());
        helper.checkEquals(EggsContent.NESTING_BOX_ITEM, made.getItem(), "what planks around wheat make");
        helper.succeed();
    }

    @Scenario
    public static void boxTakesSixteenEggs(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        for (int i = 0; i < NestingBoxTile.SLOTS; i++) {
            helper.check(box.placeEgg(fertilized(helper, 5_000L)), "egg " + (i + 1) + " didn't fit");
        }
        helper.check(!box.placeEgg(fertilized(helper, 5_000L)), "a seventeenth egg fit");
        helper.succeed();
    }

    @Scenario
    public static void plainEggsStackInOneSlot(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        for (int i = 0; i < 5; i++) {
            box.placeEgg(new ItemStack(Items.EGG));
        }
        helper.checkEquals(5, box.getStackInSlot(0).getCount(), "plain eggs in the first nest");
        helper.check(box.getStackInSlot(1).isEmpty(), "plain eggs spilled into a second nest");
        helper.succeed();
    }

    @Scenario
    public static void plainEggsCannotBePutIn(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        NestingBoxContainer window = new NestingBoxContainer(helper.player().inventory, box);
        helper.check(!window.getSlot(0).isItemValid(new ItemStack(Items.EGG)), "a plain egg can be put in a nest by hand");
        helper.check(!box.isItemValidForSlot(0, new ItemStack(Items.EGG)), "the box takes a plain egg");
        helper.check(window.getSlot(0).isItemValid(fertilized(helper, 1_000L)), "a fertilized egg can't be put in an empty nest");
        helper.succeed();
    }

    @Scenario
    public static void anEggTakenByHandGoesWild(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(fertilized(helper, 5_000L));
        ItemStack taken = box.decrStackSize(0, 1);
        helper.check(EggStacks.data(taken) == null, "an egg taken out kept its parents");
        helper.check(WildEggs.wild(taken), "an egg taken out isn't wild");
        helper.succeed();
    }

    @Scenario
    public static void anEggSwappedOutGoesWild(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(fertilized(helper, 5_000L));
        ItemStack before = box.getStackInSlot(0);
        box.setInventorySlotContents(0, ItemStack.EMPTY);
        helper.check(WildEggs.wild(before), "an egg swapped out kept its parents");
        helper.succeed();
    }

    @Scenario
    public static void aShiftClickedEggGoesWild(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(fertilized(helper, 5_000L));
        EntityPlayer player = helper.player();
        NestingBoxContainer window = new NestingBoxContainer(player.inventory, box);
        window.slotClick(0, 0, ClickType.QUICK_MOVE, player);
        helper.check(box.getStackInSlot(0).isEmpty(), "the egg stayed in its nest");
        ItemStack moved = ItemStack.EMPTY;
        for (ItemStack stack : player.inventory.mainInventory) {
            if (EggStacks.isFertilized(stack)) {
                moved = stack;
            }
        }
        helper.check(WildEggs.wild(moved), "a shift-clicked egg kept its parents");
        helper.succeed();
    }

    @Scenario
    public static void wildEggsGoInOneToANest(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        EntityPlayer player = helper.player();
        ItemStack wild = WildEggs.taint(fertilized(helper, 5_000L));
        wild.setCount(3);
        player.inventory.setInventorySlotContents(0, wild);
        NestingBoxContainer window = new NestingBoxContainer(player.inventory, box);
        // The hotbar's first slot comes after the nests and the three rows of the inventory.
        window.slotClick(NestingBoxTile.SLOTS + 27, 0, ClickType.QUICK_MOVE, player);
        for (int slot = 0; slot < 3; slot++) {
            helper.checkEquals(1, box.getStackInSlot(slot).getCount(), "eggs in nest " + slot);
        }
        helper.succeed();
    }

    @Scenario
    public static void wildEggsOfAKindStack(ScenarioHelper helper) {
        ItemStack one = WildEggs.taint(fertilized(helper, 5_000L));
        ItemStack two = WildEggs.taint(fertilized(helper, 9_000L));
        helper.check(ItemStack.areItemStackTagsEqual(one, two), "two wild chicken eggs differ");
        helper.checkEquals(WildEggs.STACK, one.getMaxStackSize(), "a wild egg's stack size");
        helper.succeed();
    }

    @Scenario
    public static void fertilizedEggsDoNotStack(ScenarioHelper helper) {
        helper.checkEquals(1, fertilized(helper, 5_000L).getMaxStackSize(), "a box egg's stack size");
        helper.succeed();
    }

    @Scenario
    public static void fertilizedEggIsAnEgg(ScenarioHelper helper) {
        List<String> names = new ArrayList<>();
        for (int id : OreDictionary.getOreIDs(fertilized(helper, 5_000L))) {
            names.add(OreDictionary.getOreName(id));
        }
        helper.check(names.contains("egg") && names.contains("listAllegg"), "a fertilized egg's ore names: " + names);
        helper.succeed();
    }

    @Scenario
    public static void aFertilizedEggSaysItsSpecies(ScenarioHelper helper) {
        List<Text> lines = FertilizedEggItem.lines(fertilized(helper, 5_000L));
        helper.checkEquals(Text.of("item.barnyard_romance.fertilized_egg.species", Text.of("entity.Chicken.name")), lines.get(0), "the first line");
        helper.succeed();
    }

    @Scenario
    public static void onlyABoxEggWarnsAboutTakingItOut(ScenarioHelper helper) {
        Text warning = Text.of("item.barnyard_romance.fertilized_egg.taking_out");
        helper.check(FertilizedEggItem.lines(fertilized(helper, 5_000L)).contains(warning), "a box egg doesn't warn");
        helper.check(!FertilizedEggItem.lines(WildEggs.taint(fertilized(helper, 5_000L))).contains(warning), "a wild egg warns");
        helper.succeed();
    }

    @Scenario(timeoutTicks = 100)
    public static void hopperPullsOnlyPlainEggs(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        BlockPos below = helper.pos(6, -1, 4);
        helper.world().setBlockState(below, Blocks.HOPPER.getDefaultState());
        box.placeEgg(fertilized(helper, 50_000L));
        box.placeEgg(new ItemStack(Items.EGG, 2));
        helper.succeedWhen(() -> {
            TileEntityHopper hopper = (TileEntityHopper) helper.world().getTileEntity(below);
            int plain = 0;
            for (int slot = 0; slot < hopper.getSizeInventory(); slot++) {
                ItemStack stack = hopper.getStackInSlot(slot);
                helper.check(!EggStacks.isFertilized(stack), "the hopper pulled a fertilized egg");
                plain += stack.getItem() == Items.EGG ? stack.getCount() : 0;
            }
            helper.checkEquals(2, plain, "plain eggs in the hopper");
            helper.checkEquals(1, count(box, EggsContent.FERTILIZED_EGG), "fertilized eggs left in the box");
        });
    }

    @Scenario
    public static void boxDropsEggsWhenBroken(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(fertilized(helper, 5_000L));
        box.placeEgg(new ItemStack(Items.EGG, 3));
        helper.world().destroyBlock(helper.pos(6, 0, 4), true);
        helper.runAfter(1, () -> {
            List<EntityItem> dropped = eggsOnGround(helper);
            helper.checkEquals(1, count(dropped, EggsContent.FERTILIZED_EGG), "fertilized eggs dropped");
            helper.checkEquals(3, count(dropped, Items.EGG), "plain eggs dropped");
            for (EntityItem item : dropped) {
                if (EggStacks.isFertilized(item.getItem())) {
                    helper.check(WildEggs.wild(item.getItem()), "a dropped egg kept its parents");
                }
            }
            helper.succeed();
        });
    }

    // ---- Hatching ----------------------------------------------------------------------------------------------

    @Scenario(timeoutTicks = 120)
    public static void eggHatchesInTheBox(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        UUID mother = UUID.randomUUID();
        UUID father = UUID.randomUUID();
        box.placeEgg(FertilizedEggItem.create(eggData(mother, father, 40L)));
        helper.succeedWhen(() -> {
            List<EntityChicken> chicks = BreedingScenarios.babies(helper, EntityChicken.class);
            helper.checkEquals(1, chicks.size(), "chicks hatched");
            helper.check(box.isEmpty(), "the egg is still in the box");
            AnimalTraits traits = BreedingScenarios.traits(helper, chicks.get(0));
            helper.checkEquals(new Lineage(mother, father), traits.lineage(), "the chick's parents");
        });
    }

    @Scenario
    public static void hatchedChickInherits(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        EggData data = eggData(UUID.randomUUID(), UUID.randomUUID(), 1L);
        box.placeEgg(FertilizedEggItem.create(data));
        helper.succeedWhen(() -> {
            List<EntityChicken> chicks = BreedingScenarios.babies(helper, EntityChicken.class);
            helper.checkEquals(1, chicks.size(), "chicks hatched");
            AnimalTraits traits = BreedingScenarios.traits(helper, chicks.get(0));
            helper.check(traits.weight() > 0.0, "the chick has no weight");
            long since = helper.world().getTotalWorldTime() - traits.bornTick();
            helper.check(Math.abs(chicks.get(0).getGrowingAge() - (since - traits.growthTicks())) <= 1,
                    "the chick's age " + chicks.get(0).getGrowingAge() + " isn't its growth time " + traits.growthTicks() + " less the " + since + " ticks since");
            helper.check(traits.get(CARE).familiarity() > 0.0, "a familiar mother's chick isn't familiar");
        });
    }

    @Scenario(timeoutTicks = 60)
    public static void blockedFrontHatchesOnTop(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        helper.world().setBlockState(helper.pos(5, 0, 4), Blocks.PLANKS.getDefaultState());
        box.placeEgg(FertilizedEggItem.create(eggData(UUID.randomUUID(), UUID.randomUUID(), 1L)));
        helper.succeedWhen(() -> {
            List<EntityChicken> chicks = BreedingScenarios.babies(helper, EntityChicken.class);
            helper.checkEquals(1, chicks.size(), "chicks hatched");
            helper.checkEquals(helper.pos(6, 1, 4), new BlockPos(chicks.get(0)), "where the chick hatched");
        });
    }

    @Scenario(timeoutTicks = 60)
    public static void timeSkipCountsEggsDown(ScenarioHelper helper) {
        helper.setClock(MORNING);
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(FertilizedEggItem.create(eggData(UUID.randomUUID(), UUID.randomUUID(), 5_000L)));
        helper.runAfter(2, () -> {
            helper.world().setWorldTime(MORNING + 6_000L);
            helper.succeedWhen(() -> helper.checkEquals(1, BreedingScenarios.babies(helper, EntityChicken.class).size(), "chicks hatched after a skip"));
        });
    }

    @Scenario(timeoutTicks = 60)
    public static void hatchingCatchesUpAfterUnload(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(FertilizedEggItem.create(eggData(UUID.randomUUID(), UUID.randomUUID(), 5_000L)));
        helper.runAfter(2, () -> {
            // As if the box had been unloaded for 6,000 ticks: it was last counted then.
            NBTTagCompound saved = box.writeToNBT(new NBTTagCompound());
            long now = helper.world().getTotalWorldTime();
            saved.setLong("lastCounted", now - 6_000L);
            saved.setLong("lastClock", WorldClock.overworld(helper.world()) - 6_000L);
            box.readFromNBT(saved);
            helper.succeedWhen(() -> {
                List<EntityChicken> chicks = BreedingScenarios.babies(helper, EntityChicken.class);
                helper.checkEquals(1, chicks.size(), "chicks hatched after an unload");
                long born = BreedingScenarios.traits(helper, chicks.get(0)).bornTick();
                helper.check(born <= now - 900L, "the chick was born when it was due, not now: born " + born + ", now " + now);
            });
        });
    }

    @Scenario(timeoutTicks = 60)
    public static void aWildEggHatchesAChickWithNoParents(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        ItemStack wild = new ItemStack(EggsContent.FERTILIZED_EGG);
        EggStacks.setWild(wild, new WildEgg("minecraft:chicken", "", 1L, 1L));
        box.placeEgg(wild);
        helper.succeedWhen(() -> {
            List<EntityChicken> chicks = BreedingScenarios.babies(helper, EntityChicken.class);
            helper.checkEquals(1, chicks.size(), "chicks hatched");
            helper.checkEquals(Lineage.UNKNOWN, BreedingScenarios.traits(helper, chicks.get(0)).lineage(), "a wild chick's parents");
        });
    }

    @Scenario
    public static void aWildEggPutBackStartsAfresh(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(WildEggs.taint(fertilized(helper, 5_000L)));
        helper.succeedWhen(() -> {
            EggSettings settings = BarnyardConfig.current().eggsFor("minecraft:chicken");
            WildEgg egg = EggStacks.wild(box.getStackInSlot(0));
            helper.check(egg != null && egg.started(), "a wild egg in a box has no countdown");
            helper.check(egg.totalTicks() >= settings.hatchTicks().min() && egg.totalTicks() <= settings.hatchTicks().max(),
                    "a wild egg's countdown is outside the hatch range: " + egg.totalTicks());
        });
    }

    @Scenario(timeoutTicks = 60)
    public static void failedHatchKeepsTheEgg(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        EggData gone = new EggData("nosuchmod:duck", UUID.randomUUID(), null, 1.0, 24000, 0.5, 0.5, 1.0, 24000, 0.5, "", 1L, 1L, null);
        box.placeEgg(FertilizedEggItem.create(gone));
        helper.runAfter(40, () -> {
            helper.checkEquals(1, count(box, EggsContent.FERTILIZED_EGG), "eggs left in the box");
            helper.succeed();
        });
    }

    // The countdowns are brought up to date once a second. In between nothing in the box changes, so its chunk has
    // nothing new to save and comparators have nothing to look at.
    @Scenario
    public static void aBoxIsOnlySavedWhenItsEggsChange(ScenarioHelper helper) {
        int[] changes = {0};
        NestingBoxTile box = new NestingBoxTile() {
            @Override
            public void markDirty() {
                changes[0]++;
            }
        };
        box.setWorld(helper.world());
        box.setPos(helper.pos(6, 0, 4));
        box.setInventorySlotContents(0, fertilized(helper, 5_000L));
        box.update();
        changes[0] = 0;
        box.update();
        helper.checkEquals(0, changes[0], "times a tick that counted nothing marked the box changed");
        helper.succeed();
    }

    @Scenario
    public static void anEggWithoutARangeTakesOneInTheBox(ScenarioHelper helper) {
        NestingBoxTile box = box(helper, 6, 4, EnumFacing.WEST);
        box.placeEgg(FertilizedEggItem.create(eggData(UUID.randomUUID(), UUID.randomUUID(), 50_000L)));
        helper.succeedWhen(() -> helper.checkEquals(BarnyardConfig.current().sizeFor("minecraft:chicken"),
                EggStacks.data(box.getStackInSlot(0)).sizeRange(), "the egg's range"));
    }

    // ---- Thrown eggs -------------------------------------------------------------------------------------------

    @Scenario(timeoutTicks = 100)
    public static void thrownPlainEggNeverHatches(ScenarioHelper helper) {
        List<EntityEgg> eggs = new ArrayList<>();
        for (int i = 0; i < 32; i++) {
            eggs.add(drop(helper, new EntityEgg(helper.world()), i));
        }
        helper.succeedWhen(() -> {
            for (EntityEgg egg : eggs) {
                helper.check(egg.isDead, "an egg hasn't landed");
            }
            helper.check(helper.entities(EntityChicken.class).isEmpty(), "a thrown plain egg hatched");
        });
    }

    @Scenario(timeoutTicks = 100)
    public static void excludedChickensThrownEggsHatch(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:chicken\": {\"enabled\": false}}}");
        for (int i = 0; i < 64; i++) {
            drop(helper, new EntityEgg(helper.world()), i);
        }
        helper.succeedWhen(() -> helper.check(!helper.entities(EntityChicken.class).isEmpty(), "no vanilla chick from 64 thrown eggs"));
    }

    @Scenario(timeoutTicks = 100)
    public static void thrownFertilizedEggHatchesTainted(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"thrownHatchChance\": 1.0}}}}");
        ThrownFertilizedEgg egg = new ThrownFertilizedEgg(helper.world(), helper.player(), fertilized(helper, 5_000L));
        drop(helper, egg, 0);
        helper.succeedWhen(() -> {
            List<EntityChicken> chicks = BreedingScenarios.babies(helper, EntityChicken.class);
            helper.checkEquals(1, chicks.size(), "chicks from a thrown fertilized egg");
            AnimalTraits traits = BreedingScenarios.traits(helper, chicks.get(0));
            helper.checkEquals(0.25, traits.weight(), "a tainted chick's weight");
            helper.checkEquals(Lineage.UNKNOWN, traits.lineage(), "a tainted chick's parents");
        });
    }

    @Scenario(timeoutTicks = 100)
    public static void thrownFertilizedEggUsesTheChance(ScenarioHelper helper) {
        helper.useConfig("{\"species\": {\"minecraft:chicken\": {\"eggs\": {\"thrownHatchChance\": 0.0}}}}");
        List<ThrownFertilizedEgg> eggs = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            eggs.add(drop(helper, new ThrownFertilizedEgg(helper.world(), helper.player(), fertilized(helper, 5_000L)), i));
        }
        helper.succeedWhen(() -> {
            for (ThrownFertilizedEgg egg : eggs) {
                helper.check(egg.isDead, "an egg hasn't landed");
            }
            helper.check(helper.entities(EntityChicken.class).isEmpty(), "a thrown egg hatched at no chance");
        });
    }

    // ---- Helpers -----------------------------------------------------------------------------------------------

    static EntityChicken hen(ScenarioHelper helper, double x, double z) {
        return BreedingScenarios.withSex(helper, helper.spawn(EntityChicken.class, x, z), Sex.FEMALE);
    }

    static EntityChicken rooster(ScenarioHelper helper, double x, double z) {
        return BreedingScenarios.withSex(helper, helper.spawn(EntityChicken.class, x, z), Sex.MALE);
    }

    // A box at (x, z) on the plot's floor with its hole facing the way given.
    static NestingBoxTile box(ScenarioHelper helper, int x, int z, EnumFacing facing) {
        BlockPos at = helper.pos(x, 0, z);
        helper.world().setBlockState(at, EggsContent.NESTING_BOX.getDefaultState().withProperty(NestingBoxBlock.FACING, facing));
        return (NestingBoxTile) helper.world().getTileEntity(at);
    }

    // Today's laying with that many eggs due this very tick.
    static void dueNow(EntityAnimal hen, int eggs) {
        long clock = WorldClock.overworld(hen.world);
        AnimalStore.set(hen, AnimalStore.get(hen).get().with(EggSlices.LAYING,
                new Laying(GameDay.of(clock), Collections.nCopies(eggs, GameDay.ticksSinceMidnight(clock)), 0, 0)));
    }

    static Laying laying(EntityAnimal hen) {
        return AnimalStore.get(hen).get().get(EggSlices.LAYING);
    }

    static EggData eggData(UUID mother, UUID father, long remaining) {
        return new EggData("minecraft:chicken", mother, father, 1.0, 24000, 0.5, 1.0, 1.0, 24000, 0.5, "", remaining, remaining, null);
    }

    static ItemStack fertilized(ScenarioHelper helper, long remaining) {
        return FertilizedEggItem.create(eggData(UUID.randomUUID(), UUID.randomUUID(), remaining));
    }

    static EggData onlyEgg(ScenarioHelper helper, NestingBoxTile box) {
        EggData found = null;
        for (int slot = 0; slot < box.getSizeInventory(); slot++) {
            EggData data = EggStacks.data(box.getStackInSlot(slot));
            if (data != null) {
                helper.check(found == null, "more than one fertilized egg in the box");
                found = data;
            }
        }
        if (found == null) {
            helper.fail("no fertilized egg in the box");
        }
        return found;
    }

    static List<EntityItem> eggsOnGround(ScenarioHelper helper) {
        List<EntityItem> eggs = new ArrayList<>();
        for (EntityItem item : helper.entities(EntityItem.class)) {
            if (item.getItem().getItem() == Items.EGG || EggStacks.isFertilized(item.getItem())) {
                eggs.add(item);
            }
        }
        return eggs;
    }

    static int count(List<EntityItem> items, net.minecraft.item.Item item) {
        int total = 0;
        for (EntityItem entity : items) {
            total += entity.getItem().getItem() == item ? entity.getItem().getCount() : 0;
        }
        return total;
    }

    static int count(NestingBoxTile box, net.minecraft.item.Item item) {
        int total = 0;
        for (int slot = 0; slot < box.getSizeInventory(); slot++) {
            ItemStack stack = box.getStackInSlot(slot);
            total += stack.getItem() == item ? stack.getCount() : 0;
        }
        return total;
    }

    // Lets the thrown egg fall onto the plot's floor, a column apart from the others.
    static <T extends net.minecraft.entity.projectile.EntityThrowable> T drop(ScenarioHelper helper, T egg, int index) {
        BlockPos at = helper.pos(1 + index % 7, 3, 1 + (index / 7) % 7);
        egg.setLocationAndAngles(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0.0F, 0.0F);
        egg.motionX = 0.0;
        egg.motionY = -0.5;
        egg.motionZ = 0.0;
        helper.check(helper.world().spawnEntity(egg), "the world refused a thrown egg");
        return egg;
    }
}
