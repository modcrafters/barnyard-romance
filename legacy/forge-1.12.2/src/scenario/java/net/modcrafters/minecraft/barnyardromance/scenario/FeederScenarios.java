package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.block.Block;
import net.minecraft.block.BlockRedstoneComparator;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.ai.EntityAITasks;
import net.minecraft.entity.ai.EntityAIWander;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntityChicken;
import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.passive.EntityHorse;
import net.minecraft.entity.passive.EntityOcelot;
import net.minecraft.entity.passive.EntityPig;
import net.minecraft.entity.passive.EntityRabbit;
import net.minecraft.entity.passive.EntityTameable;
import net.minecraft.entity.passive.EntityWolf;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityComparator;
import net.minecraft.tileentity.TileEntityHopper;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.pathfinding.Path;
import net.minecraft.pathfinding.PathPoint;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalStore;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsContent;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.modcrafters.minecraft.barnyardromance.familiarity.Hunger;
import net.modcrafters.minecraft.barnyardromance.familiarity.Origin;
import net.modcrafters.minecraft.barnyardromance.familiarity.api.Upkeep;
import net.modcrafters.minecraft.barnyardromance.feed.EatAtFeederTask;
import net.modcrafters.minecraft.barnyardromance.feed.FeedContent;
import net.modcrafters.minecraft.barnyardromance.feed.FeederBlock;
import net.modcrafters.minecraft.barnyardromance.feed.FeederBlockItem;
import net.modcrafters.minecraft.barnyardromance.feed.FeederContainer;
import net.modcrafters.minecraft.barnyardromance.feed.FeederGroups;
import net.modcrafters.minecraft.barnyardromance.feed.FeederHerd;
import net.modcrafters.minecraft.barnyardromance.feed.FeederKind;
import net.modcrafters.minecraft.barnyardromance.feed.FeederRules;
import net.modcrafters.minecraft.barnyardromance.feed.FeederTile;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEntry;
import net.modcrafters.minecraft.barnyardromance.herd.HerdLedger;
import net.modcrafters.minecraft.barnyardromance.herd.HerdRecord;
import net.modcrafters.minecraft.barnyardromance.herd.HerdStatus;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyContent;
import net.modcrafters.minecraft.barnyardromance.stats.LiveSubject;
import net.modcrafters.minecraft.barnyardromance.stats.StatSheet;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatKind;
import net.modcrafters.minecraft.barnyardromance.stats.api.StatLine;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourContent;
import net.modcrafters.minecraft.hearthlib.text.Text;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;
import static net.modcrafters.minecraft.barnyardromance.scenario.FamiliarityScenarios.clock;

// The feeding blocks on 1.12.2: the newer versions' FeederGameTests. A plot is 9 blocks across, as their test floor is,
// so the columns and pen are theirs: (x, z) here is the same column there.
public final class FeederScenarios {
    // Far past the world's own clock, so the animals' own ticks never settle these days for them.
    private static final long DAY = 10_000L;
    private static final long SUNRISE = clock(DAY);
    // A hopper moves an item every 8 ticks; this is long enough for eight.
    private static final int HOPPER_TICKS = 100;
    // Long enough for the animals to land first.
    private static final int MORNING = 600;
    // For ten cows round one Manger (see the newer versions' CROWD_TICKS).
    private static final int CROWD = 2000;

    private FeederScenarios() {
    }

    @Scenario
    public static void feedingBlocksRememberPlacementFacing(ScenarioHelper helper) {
        EntityPlayer player = helper.player();
        BlockPos pos = helper.pos(4, 0, 4);
        List<Block> blocks = new ArrayList<>(FeedContent.BLOCKS.values());
        blocks.add(EggsContent.NESTING_BOX);
        for (Block block : blocks) {
            for (EnumFacing look : EnumFacing.HORIZONTALS) {
                player.rotationYaw = look.getHorizontalAngle();
                player.rotationYawHead = player.rotationYaw;
                IBlockState state = block.getStateForPlacement(helper.world(), pos, EnumFacing.UP, 0.5F, 1.0F, 0.5F, 0, player);
                String name = block.getRegistryName().toString();
                helper.check(block.getStateFromMeta(block.getMetaFromState(state)) == state, name + " loses its facing when saved");
                if (block == FeedContent.BLOCKS.get(FeederKind.BIRD_FEEDER)) {
                    helper.check(!state.getPropertyKeys().contains(FeederBlock.FACING), "symmetric feeding block saves a facing");
                    helper.check(state == block.getDefaultState(), "symmetric placement depends on player direction");
                    helper.check(state.withRotation(Rotation.CLOCKWISE_90) == state && state.withMirror(Mirror.LEFT_RIGHT) == state,
                            "symmetric feeding block changes when rotated or mirrored");
                    helper.checkEquals(5, block.getBlockState().getValidStates().size(), "the Bird Feeder's states");
                    continue;
                }
                EnumFacing facing = look.getOpposite();
                helper.checkEquals(facing, state.getValue(FeederBlock.FACING), name + "'s facing, placed looking " + look);
                helper.checkEquals(facing.rotateY(), state.withRotation(Rotation.CLOCKWISE_90).getValue(FeederBlock.FACING), name + " rotated");
                helper.checkEquals(Mirror.LEFT_RIGHT.mirror(facing), state.withMirror(Mirror.LEFT_RIGHT).getValue(FeederBlock.FACING), name + " mirrored");
            }
        }
        helper.succeed();
    }

    // The outline is the model's; only the Manger and Feeder keep a fence-high wall for livestock.
    @Scenario
    public static void feedingBlockShapesFollowTheirModels(ScenarioHelper helper) {
        BlockPos pos = helper.pos(4, 0, 4);
        double[][] heights = {
                // outline, collision
                {8.125, 8.125}, {11.375, 11.375}, {14.875, 24.0}, {16.0, 24.0}, {5.625, 5.625}};
        FeederKind[] kinds = FeederKind.values();
        for (int i = 0; i < kinds.length; i++) {
            Block block = FeedContent.BLOCKS.get(kinds[i]);
            IBlockState state = block.getDefaultState();
            double outline = state.getBoundingBox(helper.world(), pos).maxY * 16.0;
            double collision = state.getCollisionBoundingBox(helper.world(), pos).maxY * 16.0;
            helper.check(Math.abs(outline - heights[i][0]) < 1.0E-6, kinds[i] + " outline is " + outline + " high");
            helper.check(Math.abs(collision - heights[i][1]) < 1.0E-6, kinds[i] + " collision is " + collision + " high");
        }
        IBlockState trough = FeedContent.BLOCKS.get(FeederKind.TROUGH).getDefaultState();
        helper.check(trough.getBoundingBox(helper.world(), pos).minZ > 0.0
                        && trough.withProperty(FeederBlock.FACING, EnumFacing.EAST).getBoundingBox(helper.world(), pos).minX > 0.0,
                "the trough's outline doesn't turn with it");
        IBlockState bowl = FeedContent.BLOCKS.get(FeederKind.PET_BOWL).getDefaultState();
        helper.check(bowl.getBoundingBox(helper.world(), pos).minX > 0.0, "the pet bowl's outline is a full block wide");
        helper.succeed();
    }

    @Scenario
    public static void mangerHayTracksInventoryAndHerd(ScenarioHelper helper) {
        foodTracksInventoryAndHerd(helper, EntityCow.class, FeederKind.MANGER, Items.WHEAT);
    }

    @Scenario
    public static void feederFoodTracksInventoryAndHerd(ScenarioHelper helper) {
        foodTracksInventoryAndHerd(helper, EntityPig.class, FeederKind.FEEDER, Items.CARROT);
    }

    @Scenario
    public static void troughFoodTracksInventoryAndHerd(ScenarioHelper helper) {
        foodTracksInventoryAndHerd(helper, EntityRabbit.class, FeederKind.TROUGH, Items.CARROT);
    }

    @Scenario
    public static void birdFeederSeedsTrackInventoryAndHerd(ScenarioHelper helper) {
        foodTracksInventoryAndHerd(helper, EntityChicken.class, FeederKind.BIRD_FEEDER, Items.WHEAT_SEEDS);
    }

    @Scenario
    public static void petBowlFoodTracksDogs(ScenarioHelper helper) {
        foodTracksInventoryAndHerd(helper, EntityWolf.class, FeederKind.PET_BOWL, Items.BEEF);
    }

    @Scenario
    public static void petBowlFoodTracksCats(ScenarioHelper helper) {
        foodTracksInventoryAndHerd(helper, EntityOcelot.class, FeederKind.PET_BOWL, Items.FISH);
    }

    private static void foodTracksInventoryAndHerd(ScenarioHelper helper, Class<? extends EntityAnimal> type, FeederKind kind, Item food) {
        onceLanded(helper, type, new int[][]{{2, 3}, {6, 3}, {2, 5}, {6, 5}}, animals -> {
            animals.forEach(animal -> familiar(animal, 0.8));
            if (kind == FeederKind.PET_BOWL) {
                EntityPlayer owner = helper.playerInWorld();
                animals.forEach(pet -> ((EntityTameable) pet).setTamedBy(owner));
            }
            FeederTile feeder = blockAt(helper, kind, 4, 4);
            BlockPos pos = feeder.getPos();
            IBlockState placed = helper.world().getBlockState(pos);
            if (placed.getPropertyKeys().contains(FeederBlock.FACING)) {
                helper.world().setBlockState(pos, placed.withProperty(FeederBlock.FACING, EnumFacing.WEST), 2);
            }
            feeder.refreshHerd();
            assertHerd(helper, feeder, animals);
            helper.check(feeder.isItemValidForSlot(0, new ItemStack(food)), "fill test food is not accepted");
            feeder.setInventorySlotContents(0, new ItemStack(food, 8));
            assertFoodLevel(helper, feeder, 4);
            feeder.takeOne();
            assertFoodLevel(helper, feeder, 3);
            helper.checkEquals(7, feeder.food(), "food after a meal");
            feeder.decrStackSize(0, 7);
            assertFoodLevel(helper, feeder, 0);
            feeder.setInventorySlotContents(0, new ItemStack(food, 6));
            assertFoodLevel(helper, feeder, 3);
            familiar(animals.get(2), 0.0);
            familiar(animals.get(3), 0.0);
            feeder.refreshHerd();
            assertHerd(helper, feeder, animals.subList(0, 2));
            assertFoodLevel(helper, feeder, 4);
            feeder.clear();
            helper.runAfter(21, () -> {
                assertFoodLevel(helper, feeder, 0);
                helper.succeed();
            });
        });
    }

    // The block's look: its fill, and the facing it was given. The same tile all along.
    private static void assertFoodLevel(ScenarioHelper helper, FeederTile feeder, int expected) {
        BlockPos pos = feeder.getPos();
        IBlockState state = helper.world().getBlockState(pos);
        IBlockState actual = state.getActualState(helper.world(), pos);
        helper.checkEquals(expected, feeder.fill(), "the fill of " + state);
        helper.check(actual.getPropertyKeys().stream().anyMatch(property -> property.getName().endsWith("_level")
                && actual.getValue(property).equals(expected)), "the block shows " + actual + ", not fill " + expected);
        if (state.getBlock() == FeedContent.BLOCKS.get(FeederKind.BIRD_FEEDER)) {
            helper.check(!state.getPropertyKeys().contains(FeederBlock.FACING), "food update added a facing");
        } else {
            helper.checkEquals(EnumFacing.WEST, state.getValue(FeederBlock.FACING), "the facing after a food update");
        }
        helper.check(helper.world().getTileEntity(pos) == feeder, "food update replaced the inventory");
    }

    // Superfoods are for feeding by hand.
    @Scenario
    public static void feederRefusesSuperfoods(ScenarioHelper helper) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);

        helper.check(!manger.isItemValidForSlot(0, new ItemStack(VigourContent.STUD_MASH)), "the Manger takes Stud Mash");
        helper.check(!manger.isItemValidForSlot(0, new ItemStack(PregnancyContent.BREEDERS_MASH)), "the Manger takes Breeder's Mash");
        helper.succeed();
    }

    // By hand too: the window's slots ask the block.
    @Scenario
    public static void feederTakesWheatButNotBeef(ScenarioHelper helper) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
        FeederContainer window = new FeederContainer(helper.player().inventory, manger);

        helper.check(manger.isItemValidForSlot(0, new ItemStack(Items.WHEAT)), "the Manger refuses wheat");
        helper.check(!manger.isItemValidForSlot(0, new ItemStack(Items.BEEF)), "the Manger takes beef");
        helper.check(window.getSlot(0).isItemValid(new ItemStack(Items.WHEAT)), "the Manger's window refuses wheat");
        helper.check(!window.getSlot(0).isItemValid(new ItemStack(Items.BEEF)), "the Manger's window takes beef");
        helper.succeed();
    }

    @Scenario
    public static void birdFeederTakesSeeds(ScenarioHelper helper) {
        FeederTile birds = blockAt(helper, FeederKind.BIRD_FEEDER, 4, 4);

        helper.check(birds.isItemValidForSlot(0, new ItemStack(Items.WHEAT_SEEDS)), "the Bird Feeder refuses seeds");
        helper.check(!birds.isItemValidForSlot(0, new ItemStack(Items.BEEF)), "the Bird Feeder takes beef");
        helper.succeed();
    }

    // Each block item's tooltip names the animals in its feeds_from group, in order: other mods' animals only when
    // they're installed. The server can't translate, so this checks the names' keys.
    @Scenario
    public static void feedingBlockItemsListTheirAnimals(ScenarioHelper helper) {
        for (FeederKind kind : FeederKind.values()) {
            Item item = FeedContent.ITEMS.get(kind);
            helper.check(item instanceof FeederBlockItem && ((FeederBlockItem) item).kind() == kind, kind + "'s item is not a FeederBlockItem of its kind");
            List<String> expected = new ArrayList<>();
            for (String id : FeederGroups.species(kind)) {
                net.minecraft.util.ResourceLocation name = new net.minecraft.util.ResourceLocation(id);
                if (EntityList.getClass(name) != null) {
                    expected.add("entity." + EntityList.getTranslationName(name) + ".name");
                }
            }
            List<String> keys = FeederBlockItem.nameKeys(kind);
            helper.check(!keys.isEmpty(), kind + " names no animals");
            helper.checkEquals(expected, keys, kind + "'s names");
            if (kind == FeederKind.TROUGH) {
                helper.checkEquals(Arrays.asList("entity.Rabbit.name"), keys, "the Trough's names");
            }
        }
        helper.succeed();
    }

    // The refused beef sits first in the hopper, so the hopper has to pass it over to move the wheat.
    @Scenario(timeoutTicks = HOPPER_TICKS + 50)
    public static void aHopperFillsAMangerAndKeepsWhatItRefuses(ScenarioHelper helper) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
        helper.world().setBlockState(helper.pos(4, 1, 4), Blocks.HOPPER.getDefaultState());
        TileEntityHopper hopper = (TileEntityHopper) helper.world().getTileEntity(helper.pos(4, 1, 4));
        hopper.setInventorySlotContents(0, new ItemStack(Items.BEEF, 4));
        hopper.setInventorySlotContents(1, new ItemStack(Items.WHEAT, 4));

        helper.runAfter(HOPPER_TICKS, () -> {
            helper.check(manger.food() == 4 && count(manger, Items.WHEAT) == 4, "the Manger holds " + contents(manger));
            helper.check(count(hopper, Items.BEEF) == 4 && count(hopper, Items.WHEAT) == 0, "the hopper holds " + contents(hopper));
            helper.succeed();
        });
    }

    @Scenario(timeoutTicks = HOPPER_TICKS + 50)
    public static void aHopperCannotEmptyAManger(ScenarioHelper helper) {
        helper.world().setBlockState(helper.pos(4, 0, 4), Blocks.HOPPER.getDefaultState());
        TileEntityHopper hopper = (TileEntityHopper) helper.world().getTileEntity(helper.pos(4, 0, 4));
        FeederTile manger = blockAt(helper, FeederKind.MANGER, helper.pos(4, 1, 4));
        manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 4));

        helper.runAfter(HOPPER_TICKS, () -> {
            helper.check(count(manger, Items.WHEAT) == 4, "the Manger holds " + contents(manger));
            helper.check(hopper.isEmpty(), "the hopper took " + contents(hopper));
            helper.succeed();
        });
    }

    @Scenario
    public static void breakingAMangerDropsItsFood(ScenarioHelper helper) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
        manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 5));
        manger.setInventorySlotContents(4, new ItemStack(Blocks.HAY_BLOCK, 2));
        BlockPos pos = manger.getPos();

        // As a player breaks it, so the block drops too.
        helper.world().destroyBlock(pos, true);

        List<EntityItem> dropped = helper.world().getEntitiesWithinAABB(EntityItem.class, new AxisAlignedBB(pos).grow(2.0));
        helper.checkEquals(5, dropped(dropped, Items.WHEAT), "wheat dropped");
        helper.checkEquals(2, dropped(dropped, Item.getItemFromBlock(Blocks.HAY_BLOCK)), "hay dropped");
        helper.checkEquals(1, dropped(dropped, FeedContent.ITEMS.get(FeederKind.MANGER)), "Mangers dropped");
        helper.succeed();
    }

    @Scenario
    public static void aMealComesFromTheFirstFullSlot(ScenarioHelper helper) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
        manger.setInventorySlotContents(2, new ItemStack(Items.WHEAT, 1));
        manger.setInventorySlotContents(5, new ItemStack(Items.CARROT, 3));

        ItemStack first = manger.takeOne();
        ItemStack second = manger.takeOne();
        int left = manger.food();
        manger.takeOne();
        manger.takeOne();
        ItemStack empty = manger.takeOne();

        helper.check(first.getItem() == Items.WHEAT && first.getCount() == 1, "the first meal was " + first);
        helper.check(second.getItem() == Items.CARROT && second.getCount() == 1, "the second meal was " + second);
        helper.check(left == 2 && manger.getStackInSlot(2).isEmpty(), "after two meals the Manger holds " + contents(manger));
        helper.check(empty.isEmpty() && manger.food() == 0, "an empty Manger gave " + empty);
        helper.succeed();
    }

    // A fence ring keeps the fourth cow out of the pen, though she's well within reach.
    @Scenario
    public static void aMangerFindsTheCowsInItsPen(ScenarioHelper helper) {
        onceLanded(helper, EntityCow.class, new int[][]{{1, 3}, {3, 3}, {1, 5}, {6, 4}}, cows -> {
            cows.forEach(cow -> familiar(cow, 0.8));
            fenceRing(helper, helper.pos(2, 0, 4));
            FeederTile manger = blockAt(helper, FeederKind.MANGER, 2, 4);
            manger.refreshHerd();

            assertHerd(helper, manger, cows.subList(0, 3));
            for (int i = 0; i < cows.size(); i++) {
                boolean inHerd = UpkeepScenarios.upkeep(helper, cows.get(i)).inHerd();
                helper.check(inHerd == i < 3, "cow " + i + (inHerd ? " is" : " isn't") + " marked as in a herd");
            }
            helper.succeed();
        });
    }

    // Two cows (one scaled up) and a horse are found for a Manger by the pen's side, then pressed into three corners and
    // a cow put in the fourth: the Manger keeps them all, though the far corners are more than 4 blocks off. A new
    // Manger in the middle, within 4 blocks of every corner, takes them all too.
    @Scenario
    public static void aCowInAPenCornerStaysInTheHerd(ScenarioHelper helper) {
        List<EntityAnimal> animals = Arrays.asList(spawn(helper, EntityCow.class, 5, 5), spawn(helper, EntityCow.class, 3, 5),
                spawn(helper, EntityCow.class, 3, 3), spawn(helper, EntityHorse.class, 5, 3));
        // Which way each is pressed into its corner: towards the far fence (1) or the near one (-1).
        int[][] corners = {{1, 1}, {-1, 1}, {-1, -1}, {1, -1}};
        helper.once(() -> ready(helper, animals), () -> {
            animals.forEach(FeederScenarios::holdStill);
            penIn(helper);
            AnimalStore.set(animals.get(1), AnimalTraits.of(Sex.FEMALE, 1.3).with(CARE, FamiliarityState.NONE.fed(0.8, -1L).withOrigin(Origin.FARM)));
            TraitScenarios.setScale(animals.get(1), 1.3);
            familiar(animals.get(0), 0.8);
            familiar(animals.get(2), 0.8);
            familiar(animals.get(3), 0.8);
            FeederTile side = blockAt(helper, FeederKind.MANGER, 1, 4);
            side.refreshHerd();
            assertHerd(helper, side, animals);

            for (int i = 0; i < animals.size(); i++) {
                EntityAnimal animal = animals.get(i);
                // Up against the fence posts on both sides, which stand 0.375 in from the pen's edge.
                double half = animal.width / 2.0 + 0.05;
                double x = corners[i][0] > 0 ? 8.375 - half : 0.625 + half;
                double z = corners[i][1] > 0 ? 8.375 - half : 0.625 + half;
                if (i == 0) {
                    x = 7.69;
                    z = 7.70;
                }
                BlockPos origin = helper.pos(0, 0, 0);
                animal.setPositionAndUpdate(origin.getX() + x, animal.posY, origin.getZ() + z);
            }
            side.refreshHerd();
            assertHerd(helper, side, animals);

            FeederTile middle = blockAt(helper, FeederKind.MANGER, 4, 4);
            middle.refreshHerd();
            assertHerd(helper, middle, animals);
            helper.succeed();
        });
    }

    @Scenario
    public static void anUnfamiliarCowIsNotInTheHerd(ScenarioHelper helper) {
        onceLanded(helper, EntityCow.class, new int[][]{{3, 4}, {5, 4}}, cows -> {
            familiar(cows.get(0), 0.8);
            familiar(cows.get(1), 0.2);
            FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);

            manger.refreshHerd();

            assertHerd(helper, manger, cows.subList(0, 1));
            helper.succeed();
        });
    }

    // Food for two days of ten: every cow eats on the first two and goes hungry on the other eight.
    @Scenario
    public static void catchUpSharesTwoDaysOfFoodOverTenDays(ScenarioHelper helper) {
        threeCowsAndAManger(helper, (cows, manger) -> {
            FeederContainer window = new FeederContainer(helper.player().inventory, manger);
            helper.check(window.animals() == 3 && window.days() == 2, "the window says " + window.days() + " days for " + window.animals() + " animals");

            manger.tick(clock(DAY));

            helper.checkEquals(DAY, manger.settledDay(), "the day the Manger is settled to");
            helper.check(manger.food() == 0, "the Manger still holds " + contents(manger));
            for (EntityAnimal cow : cows) {
                assertSettled(helper, cow, 2.0F, 0.4);
                Hunger hunger = FamiliarityScenarios.care(helper, cow).hunger();
                helper.checkEquals(DAY - 9L, hunger.lastAteDay(), "the day the cow last ate");
                helper.checkEquals(DAY - 1L, hunger.lastHungryDay(), "the day the cow was last hungry");
                Upkeep upkeep = UpkeepScenarios.upkeep(helper, cow);
                helper.check(upkeep.fedByFeederOn(DAY - 9L) && upkeep.feeder().equals("manger"), "the cow's upkeep is " + upkeep);
            }
            helper.succeed();
        });
    }

    // With no feeder loaded, a cow in a herd gives hers a moment to load, then settles alone.
    @Scenario
    public static void aCowWaitsForItsManger(ScenarioHelper helper) {
        EntityCow cow = spawn(helper, EntityCow.class, 4, 4);
        unsettled(cow, 0.8, DAY - 3L, Upkeep.NONE.withInHerd(true));
        UpkeepScenarios.eachTick(helper, () -> {
            boolean waiting = cow.ticksExisted < FamiliarityCare.HERD_WAIT_TICKS;
            FamiliarityCare.settle(cow, clock(DAY));
            long settled = FamiliarityScenarios.care(helper, cow).hunger().settledDay();
            if (waiting) {
                helper.checkEquals(DAY - 3L, settled, "the day the cow is settled to after " + cow.ticksExisted + " ticks");
                return false;
            }
            helper.checkEquals(DAY, settled, "the day the cow is settled to after " + cow.ticksExisted + " ticks");
            assertSettled(helper, cow, 7.0F, 0.65);
            helper.succeed();
            return true;
        });
    }

    // 20 cows and 15 days is more than one tick's work. Food lasts 9 days, so each cow goes hungry on 6 whether the
    // Manger or the cow settles them. One that was settled twice would have lost more.
    @Scenario(timeoutTicks = 400)
    public static void breakingTheMangerMidCatchUpLetsTheRestSettleAlone(ScenarioHelper helper) {
        List<EntityAnimal> cows = twentyCows(helper);
        long[] broken = {-1L};
        UpkeepScenarios.eachTick(helper, () -> {
            long now = helper.world().getTotalWorldTime();
            if (broken[0] < 0L) {
                if (!ready(helper, cows)) {
                    return false;
                }
                cows.forEach(FeederScenarios::holdStill);
                FeederTile manger = stockedFor20(helper, cows, 4, 4);

                manger.tick(clock(DAY));

                helper.check(manger.settledDay() < DAY, "300 cow-days were settled in one tick");
                helper.check(cows.stream().anyMatch(cow -> settledDay(helper, cow) > DAY - 15L), "the Manger's first tick settled nothing");
                helper.world().destroyBlock(manger.getPos(), false);
                broken[0] = now;
                return false;
            }
            cows.forEach(cow -> FamiliarityCare.settle(cow, clock(DAY)));
            if (cows.stream().allMatch(cow -> settledDay(helper, cow) == DAY)) {
                cows.forEach(cow -> assertSettled(helper, cow, 4.0F, 0.5));
                helper.succeed();
                return true;
            }
            helper.check(now <= broken[0] + 120L, "cows still unsettled 120 ticks after the Manger broke: "
                    + cows.stream().map(cow -> settledDay(helper, cow)).collect(Collectors.toList()));
            return false;
        });
    }

    // A second Manger starts on the same 20 cows while the first is partway through. Each day is settled by one of
    // them only: the first gives up a cow the second has moved on.
    @Scenario
    public static void twoMangersCatchingUpAtOnceSettleEachDayOnce(ScenarioHelper helper) {
        List<EntityAnimal> cows = twentyCows(helper);
        FeederTile[] first = {null};
        UpkeepScenarios.eachTick(helper, () -> {
            if (first[0] == null) {
                if (!ready(helper, cows)) {
                    return false;
                }
                cows.forEach(FeederScenarios::holdStill);
                first[0] = stockedFor20(helper, cows, 4, 4);
                FeederTile second = blockAt(helper, FeederKind.MANGER, 4, 7);
                second.refreshHerd();
                assertHerd(helper, second, cows);

                first[0].tick(clock(DAY));
                helper.check(first[0].settledDay() < DAY, "300 cow-days were settled in one tick");
                second.tick(clock(DAY));
                helper.checkEquals(DAY, second.settledDay(), "the day the second Manger is settled to");
                return false;
            }
            if (first[0].settledDay() == DAY) {
                cows.forEach(cow -> assertSettled(helper, cow, 4.0F, 0.5));
                helper.succeed();
                return true;
            }
            return false;
        });
    }

    // Last night the pen was loaded, so the herd had its chance to walk over and eat. A cow that didn't isn't fed from
    // the Manger at midnight.
    @Scenario
    public static void aDayThePenWasLoadedTakesNoFood(ScenarioHelper helper) {
        onceLanded(helper, EntityCow.class, new int[][]{{3, 4}}, cows -> {
            EntityAnimal cow = cows.get(0);
            FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
            manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 6));
            unsettled(cow, 0.8, DAY - 1L, Upkeep.NONE);
            manger.refreshHerd();
            manger.tick(clock(DAY - 1L));

            manger.tick(clock(DAY));

            helper.check(manger.food() == 6, "the Manger holds " + contents(manger));
            assertSettled(helper, cow, 9.0F, 0.75);
            helper.succeed();
        });
    }

    // Her familiarity has fallen under the threshold since the herd was found, so she gets nothing; the other cow eats
    // every day. Never familiar since she was marked, she is neither hurt nor sent off.
    @Scenario
    public static void aCowBelowFamiliarGetsNoFood(ScenarioHelper helper) {
        List<EntityAnimal> cows = Arrays.asList(spawn(helper, EntityCow.class, 3, 4), spawn(helper, EntityCow.class, 5, 4));
        FeederTile[] manger = {null};
        UpkeepScenarios.eachTick(helper, () -> {
            if (manger[0] == null) {
                if (ready(helper, cows)) {
                    cows.forEach(FeederScenarios::holdStill);
                    manger[0] = blockAt(helper, FeederKind.MANGER, 4, 4);
                    manger[0].setInventorySlotContents(0, new ItemStack(Items.WHEAT, 20));
                    cows.forEach(cow -> unsettled(cow, 0.8, DAY - 10L, Upkeep.NONE));
                    // A tick just before sunrise on her first day: the Manger finds its herd, as a block just placed
                    // does, and has nothing to settle yet.
                    manger[0].tick(clock(DAY - 10L) - 1L);
                    assertHerd(helper, manger[0], cows);
                }
                return false;
            }
            // Not on the Manger's own tick of the minute, when it would find its herd again without her.
            if (FeederHerd.due(helper.world().getTotalWorldTime(), manger[0].refreshSlot())) {
                return false;
            }
            unsettled(cows.get(1), 0.25, DAY - 10L, Upkeep.NONE.withInHerd(true));

            manger[0].tick(clock(DAY));

            helper.check(manger[0].food() == 10, "the Manger holds " + contents(manger[0]));
            assertSettled(helper, cows.get(0), 10.0F, 0.8);
            assertSettled(helper, cows.get(1), 10.0F, 0.0);
            helper.succeed();
            return true;
        });
    }

    // Her first missed day she eats the Manger's one wheat, which heals her as it would by hand (1, the default for a
    // food with no nutrition), and the second she goes hungry (1 damage): back where she started.
    @Scenario
    public static void aCatchUpMealHeals(ScenarioHelper helper) {
        onceLanded(helper, EntityCow.class, new int[][]{{3, 4}}, cows -> {
            EntityAnimal cow = cows.get(0);
            FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
            manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1));
            unsettled(cow, 0.8, DAY - 2L, Upkeep.NONE);
            cow.setHealth(6.0F);
            manger.refreshHerd();

            manger.tick(clock(DAY));

            helper.check(manger.food() == 0, "the Manger holds " + contents(manger));
            assertSettled(helper, cow, 6.0F, 0.75);
            helper.succeed();
        });
    }

    // The food just leaves the block: nobody is sent anywhere.
    @Scenario
    public static void catchUpDoesNotWalk(ScenarioHelper helper) {
        threeCowsAndAManger(helper, (cows, manger) -> {
            List<double[]> before = cows.stream().map(cow -> new double[]{cow.posX, cow.posY, cow.posZ}).collect(Collectors.toList());

            manger.tick(clock(DAY));

            for (int i = 0; i < cows.size(); i++) {
                EntityAnimal cow = cows.get(i);
                helper.check(cow.getNavigator().noPath(), "cow " + i + " was sent walking");
                helper.check(Arrays.equals(before.get(i), new double[]{cow.posX, cow.posY, cow.posZ}), "cow " + i + " moved during catch-up");
            }
            helper.succeed();
        });
    }

    // Whichever Manger gets to her first settles her missed days; the other leaves her be.
    @Scenario
    public static void aCowInTwoHerdsIsSettledOnce(ScenarioHelper helper) {
        onceLanded(helper, EntityCow.class, new int[][]{{4, 4}}, cows -> {
            EntityAnimal cow = cows.get(0);
            unsettled(cow, 0.8, DAY - 2L, Upkeep.NONE);
            FeederTile first = blockAt(helper, FeederKind.MANGER, 2, 4);
            FeederTile second = blockAt(helper, FeederKind.MANGER, 6, 4);
            first.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 3));
            second.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 3));
            first.refreshHerd();
            second.refreshHerd();
            assertHerd(helper, first, cows);
            assertHerd(helper, second, cows);

            first.tick(clock(DAY));
            second.tick(clock(DAY));

            helper.check(first.food() == 1 && second.food() == 3, "the Mangers hold " + first.food() + " and " + second.food());
            helper.checkEquals(DAY, second.settledDay(), "the day the second Manger is settled to");
            assertSettled(helper, cow, 10.0F, 0.8);
            helper.succeed();
        });
    }

    @Scenario
    public static void noneModeCatchUpTakesNoFood(ScenarioHelper helper) {
        threeCowsAndAManger(helper, (cows, manger) -> {
            helper.useConfig("{\"hunger\": {\"catchUp\": \"NONE\"}}");
            manger.tick(clock(DAY));

            helper.check(manger.food() == 6, "the Manger holds " + contents(manger));
            cows.forEach(cow -> assertSettled(helper, cow, 10.0F, 0.8));
            helper.succeed();
        });
    }

    // Ten days away count as one, and that day comes out of the Manger.
    @Scenario
    public static void oneDayModeCatchUpFeedsOneDay(ScenarioHelper helper) {
        threeCowsAndAManger(helper, (cows, manger) -> {
            helper.useConfig("{\"hunger\": {\"catchUp\": \"ONE_DAY\"}}");
            manger.tick(clock(DAY));

            helper.check(manger.food() == 3, "the Manger holds " + contents(manger));
            for (EntityAnimal cow : cows) {
                assertSettled(helper, cow, 10.0F, 0.8);
                helper.checkEquals(DAY - 1L, FamiliarityScenarios.care(helper, cow).hunger().lastAteDay(), "the day the cow last ate");
            }
            helper.succeed();
        });
    }

    // Three cows six blocks off walk over at sunrise and eat the Manger's three wheat, one each. None sets off before
    // sunrise.
    @Scenario(timeoutTicks = MORNING)
    public static void cowsWalkToTheMangerAndEat(ScenarioHelper helper) {
        Set<EntityAnimal> near = new HashSet<>();
        morning(helper, EntityCow.class, new int[][]{{7, 3}, {7, 4}, {7, 5}}, FeederKind.MANGER, new int[]{1, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 3)),
                m -> {
                    for (EntityAnimal cow : m.animals) {
                        helper.check(m.clock >= SUNRISE || !EatAtFeederTask.walking(cow), "a cow set off before sunrise");
                        if (EatAtFeederTask.within(cow, m.at, 2.0)) {
                            near.add(cow);
                        }
                    }
                    if (m.animals.stream().allMatch(cow -> ateOn(helper, cow, DAY)) && m.feeder.food() == 0 && near.size() == 3) {
                        for (EntityAnimal cow : m.animals) {
                            Upkeep upkeep = UpkeepScenarios.upkeep(helper, cow);
                            helper.check(upkeep.fedByFeederOn(DAY) && upkeep.feeder().equals("manger"), "the cow's upkeep is " + upkeep);
                        }
                        return true;
                    }
                    return false;
                });
    }

    // The meal counts the moment she reaches the Manger, and she stands there eating for EAT_TICKS, still on her trip,
    // before she walks off and the trip is over. Off means two blocks from where she ate.
    @Scenario(timeoutTicks = MORNING)
    public static void aCowStaysToEatThenWalksOff(ScenarioHelper helper) {
        long[] ate = {-1L};
        double[][] ateAt = {null};
        morning(helper, EntityCow.class, new int[][]{{7, 4}}, FeederKind.MANGER, new int[]{1, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1)),
                m -> {
                    EntityAnimal cow = m.animals.get(0);
                    if (ate[0] < 0L) {
                        if (ateOn(helper, cow, DAY)) {
                            ate[0] = m.clock;
                            ateAt[0] = new double[]{cow.posX, cow.posY, cow.posZ};
                        } else {
                            helper.check(m.clock <= SUNRISE + 300, "she never reached the Manger: she's at " + cow.getPosition() + ", it's at " + m.at);
                        }
                        return false;
                    }
                    long into = m.clock - ate[0];
                    if (into < FeederRules.EAT_TICKS - 2) {
                        helper.check(EatAtFeederTask.within(cow, m.at, FeederRules.REACH + 0.25), "she left the Manger " + into + " ticks into her meal");
                        helper.check(EatAtFeederTask.walking(cow), "her trip ended " + into + " ticks into her meal");
                        return false;
                    }
                    if (!EatAtFeederTask.walking(cow) && cow.getDistance(ateAt[0][0], ateAt[0][1], ateAt[0][2]) >= 2.0) {
                        return true;
                    }
                    helper.check(into <= FeederRules.EAT_TICKS + 120, "she hadn't walked off: on her trip " + EatAtFeederTask.walking(cow)
                            + ", at " + cow.getPosition());
                    return false;
                });
    }

    // Done eating, she walks off before anything else can take her: her wandering, forced on every tick from her meal
    // on, only starts once she's off.
    @Scenario(timeoutTicks = MORNING)
    public static void aCowWalkingOffDoesntWander(ScenarioHelper helper) {
        long[] ate = {-1L};
        double[][] ateAt = {null};
        morning(helper, EntityCow.class, new int[][]{{7, 4}}, FeederKind.MANGER, new int[]{1, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1)),
                m -> {
                    EntityAnimal cow = m.animals.get(0);
                    if (ate[0] < 0L) {
                        if (ateOn(helper, cow, DAY)) {
                            ate[0] = m.clock;
                            ateAt[0] = new double[]{cow.posX, cow.posY, cow.posZ};
                        } else {
                            helper.check(m.clock <= SUNRISE + 300, "she never reached the Manger: she's at " + cow.getPosition() + ", it's at " + m.at);
                        }
                        return false;
                    }
                    double off = cow.getDistance(ateAt[0][0], ateAt[0][1], ateAt[0][2]);
                    boolean wandering = false;
                    for (EntityAITasks.EntityAITaskEntry entry : cow.tasks.taskEntries) {
                        if (entry.action instanceof EntityAIWander) {
                            wandering |= entry.using;
                        }
                    }
                    if (wandering) {
                        helper.check(off >= 2.0, "she wandered off " + (m.clock - ate[0]) + " ticks after her meal, only " + off + " from where she ate");
                        return true;
                    }
                    for (EntityAITasks.EntityAITaskEntry entry : cow.tasks.taskEntries) {
                        if (entry.action instanceof EntityAIWander) {
                            ((EntityAIWander) entry.action).makeUpdate();
                        }
                    }
                    helper.check(m.clock - ate[0] <= FeederRules.EAT_TICKS + 200, "she never wandered: she's " + off + " from where she ate");
                    return false;
                });
    }

    // Beside the fence the Manger stands at, with the pen's next fence a block behind her, she still finds a way off that
    // takes her 2 blocks or more, every time.
    @Scenario
    public static void aCowInAFenceCornerStillWalksOff(ScenarioHelper helper) {
        onceLanded(helper, EntityCow.class, new int[][]{{4, 4}}, cows -> {
            EntityAnimal cow = cows.get(0);
            penIn(helper);
            BlockPos manger = blockAt(helper, FeederKind.MANGER, 1, 4).getPos();
            BlockPos corner = helper.pos(0, 0, 0);
            int stuck = 0;
            for (double z : new double[]{2.16, 6.84}) {
                cow.setPositionAndUpdate(corner.getX() + 1.6, cow.posY, corner.getZ() + z);
                for (int i = 0; i < 100; i++) {
                    Path way = EatAtFeederTask.wayOff(cow, manger);
                    PathPoint end = way == null ? null : way.getFinalPathPoint();
                    if (end == null || Math.hypot(end.x + 0.5 - cow.posX, end.z + 0.5 - cow.posZ) < 2.0) {
                        stuck++;
                    }
                }
            }
            helper.checkEquals(0, stuck, "the walks off, of 200, that leave her where she ate");
            helper.succeed();
        });
    }

    // Ten hungry cows and ten wheat: they go four at a time, and in the end all of them eat.
    @Scenario(timeoutTicks = CROWD)
    public static void noMoreThanFourWalkAtOnce(ScenarioHelper helper) {
        int[] most = {0};
        // Away from the pen's corners, where a cow more than 4 blocks from the Manger only joins its herd later.
        int[][] columns = {{4, 2}, {4, 6}, {5, 2}, {5, 4}, {5, 6}, {6, 3}, {6, 5}, {7, 2}, {7, 4}, {7, 6}};
        morning(helper, EntityCow.class, columns, FeederKind.MANGER, new int[]{2, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 10)),
                m -> {
                    // Walking there or eating, with the task running; one walking off afterwards leaves its place.
                    int walking = (int) m.animals.stream().filter(cow -> taskRunning(cow) && EatAtFeederTask.onTheWay(cow)).count();
                    helper.check(walking <= FeederRules.MAX_WALKING, walking + " cows are walking to the Manger at once");
                    most[0] = Math.max(most[0], walking);
                    if (m.animals.stream().allMatch(cow -> ateOn(helper, cow, DAY)) && m.feeder.food() == 0) {
                        helper.checkEquals(FeederRules.MAX_WALKING, most[0], "the most cows that ever walked at once");
                        return true;
                    }
                    return false;
                });
    }

    // Fed by hand before sunrise, she's had today's meal, so she's never sent and the Manger keeps its second wheat.
    // The other cow eats at the Manger, which leaves her hand-feeding to come: it still wins her over a little.
    @Scenario(timeoutTicks = MORNING)
    public static void aHandFedCowStaysPut(ScenarioHelper helper) {
        long[] otherAte = {-1L};
        morning(helper, EntityCow.class, new int[][]{{7, 3}, {7, 5}}, FeederKind.MANGER, new int[]{1, 4},
                m -> {
                    m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 2));
                    handFeed(helper, m.animals.get(0), m.clock);
                    helper.check(ateOn(helper, m.animals.get(0), DAY), "the hand-fed cow hasn't eaten today");
                },
                m -> {
                    EntityAnimal handFed = m.animals.get(0);
                    EntityAnimal other = m.animals.get(1);
                    helper.check(!EatAtFeederTask.walking(handFed) && !taskRunning(handFed), "the hand-fed cow was sent to the Manger");
                    long now = helper.world().getTotalWorldTime();
                    if (otherAte[0] < 0L) {
                        if (ateOn(helper, other, DAY)) {
                            otherAte[0] = now;
                        }
                        return false;
                    }
                    // Five more rounds for the hand-fed cow to be sent, if she were going to be.
                    if (now < otherAte[0] + 5L * FeederRules.ROUND_TICKS) {
                        return false;
                    }
                    helper.check(m.feeder.food() == 1, "the Manger holds " + contents(m.feeder));
                    double before = FamiliarityScenarios.care(helper, other).familiarity();
                    handFeed(helper, other, m.clock);
                    double after = FamiliarityScenarios.care(helper, other).familiarity();
                    helper.check(after > before + 1.0e-9, "hand-feeding after her Manger meal left her at " + after);
                    return true;
                });
    }

    // Her wheat at the Manger heals her, but doesn't win her over or put her in love as the same wheat would by hand.
    @Scenario(timeoutTicks = MORNING)
    public static void aFeederMealIsNotLove(ScenarioHelper helper) {
        morning(helper, EntityCow.class, new int[][]{{7, 4}}, FeederKind.MANGER, new int[]{1, 4},
                m -> {
                    m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1));
                    m.animals.get(0).setHealth(6.0F);
                },
                m -> {
                    EntityAnimal cow = m.animals.get(0);
                    if (!ateOn(helper, cow, DAY)) {
                        return false;
                    }
                    FamiliarityState care = FamiliarityScenarios.care(helper, cow);
                    helper.check(m.feeder.food() == 0, "the Manger holds " + contents(m.feeder));
                    helper.check(!cow.isInLove(), "a Manger meal put her in love");
                    helper.check(Math.abs(care.familiarity() - 0.8) < 1.0e-9, "a Manger meal moved her familiarity to " + care.familiarity());
                    helper.checkEquals(-1L, care.lastFedTick(), "the tick she was last fed by hand");
                    helper.check(cow.getHealth() > 6.0F, "a Manger meal left her health at " + cow.getHealth());
                    return true;
                });
    }

    // The Manger is empty at sunrise, so nobody walks. At noon it gets wheat, and the cows are fed by the next rounds.
    @Scenario(timeoutTicks = MORNING)
    public static void foodAddedAtNoonFeedsTheHungry(ScenarioHelper helper) {
        long[] stocked = {-1L};
        morning(helper, EntityCow.class, new int[][]{{7, 3}, {7, 4}, {7, 5}}, FeederKind.MANGER, new int[]{1, 4},
                m -> {
                },
                m -> {
                    long now = helper.world().getTotalWorldTime();
                    if (stocked[0] < 0L) {
                        m.animals.forEach(cow -> helper.check(!EatAtFeederTask.walking(cow), "a cow walked to the empty Manger"));
                        if (m.clock >= SUNRISE + 60L) {
                            m.clock = SUNRISE + 6_000L;
                            m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 3));
                            stocked[0] = now;
                        }
                        return false;
                    }
                    if (m.animals.stream().allMatch(cow -> ateOn(helper, cow, DAY))) {
                        helper.check(m.feeder.food() == 0, "the Manger holds " + contents(m.feeder));
                        return true;
                    }
                    helper.check(now <= stocked[0] + 200L, "the cows hadn't all eaten 200 ticks after the Manger was filled");
                    return false;
                });
    }

    // The player watching is above the pen: in range, but out of the cow's way.
    @Scenario(timeoutTicks = MORNING)
    public static void aMorningFeederMealEarnsSelfService(ScenarioHelper helper) {
        EntityPlayerMP watching = helper.onlinePlayer(4.5, 4.5);
        watching.setPosition(watching.posX, watching.posY + 5.0, watching.posZ);
        morning(helper, EntityCow.class, new int[][]{{7, 4}}, FeederKind.MANGER, new int[]{1, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1)),
                m -> {
                    boolean earned = AdvancementScenarios.earned(helper, watching, BarnyardAdvancements.SELF_SERVICE);
                    if (!ateOn(helper, m.animals.get(0), DAY)) {
                        helper.check(!earned, "Self-Service came before the meal");
                        return false;
                    }
                    helper.check(earned, "a morning meal at a Manger didn't earn Self-Service nearby");
                    return true;
                });
    }

    // Told to sit five blocks from her Pet Bowl, she stays sitting there and goes without. Moved to two blocks off,
    // still sitting, she eats from it where she sits.
    @Scenario(timeoutTicks = MORNING)
    public static void aSittingWolfIsNotMoved(ScenarioHelper helper) {
        double[][] seat = {null};
        long[] moved = {-1L};
        morning(helper, EntityWolf.class, new int[][]{{7, 4}}, FeederKind.PET_BOWL, new int[]{2, 4},
                m -> {
                    EntityWolf wolf = (EntityWolf) m.animals.get(0);
                    wolf.setTamedBy(helper.playerInWorld());
                    wolf.getAISit().setSitting(true);
                    wolf.setSitting(true);
                    m.feeder.setInventorySlotContents(0, new ItemStack(Items.BEEF, 2));
                    seat[0] = new double[]{wolf.posX, wolf.posY, wolf.posZ};
                },
                m -> {
                    EntityWolf wolf = (EntityWolf) m.animals.get(0);
                    long now = helper.world().getTotalWorldTime();
                    helper.check(wolf.isSitting() && wolf.getAISit().isSitting, "the wolf got up");
                    helper.check(wolf.getDistance(seat[0][0], seat[0][1], seat[0][2]) < 0.1, "the sitting wolf moved to " + wolf.getPosition());
                    helper.check(!EatAtFeederTask.walking(wolf), "the sitting wolf was sent to the Pet Bowl");
                    if (moved[0] < 0L) {
                        helper.check(!ateOn(helper, wolf, DAY), "the wolf ate from five blocks off");
                        if (m.clock >= SUNRISE + 5L * FeederRules.ROUND_TICKS) {
                            BlockPos two = m.at.add(2, 0, 0);
                            wolf.setPositionAndUpdate(two.getX() + 0.5, wolf.posY, two.getZ() + 0.5);
                            seat[0] = new double[]{wolf.posX, wolf.posY, wolf.posZ};
                            moved[0] = now;
                        }
                        return false;
                    }
                    if (ateOn(helper, wolf, DAY)) {
                        helper.check(m.feeder.food() == 1, "the Pet Bowl holds " + contents(m.feeder));
                        return true;
                    }
                    helper.check(now <= moved[0] + 3L * FeederRules.ROUND_TICKS, "the wolf two blocks off hadn't eaten");
                    return false;
                });
    }

    // From the corner spot where a path search may never leave its start, she still gets to the Manger and eats.
    @Scenario(timeoutTicks = MORNING)
    public static void aCowInACornerWalksOutToEat(ScenarioHelper helper) {
        morning(helper, EntityCow.class, new int[][]{{7, 7}}, FeederKind.MANGER, new int[]{3, 4},
                m -> {
                    m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1));
                    EntityAnimal cow = m.animals.get(0);
                    BlockPos origin = helper.pos(0, 0, 0);
                    cow.setPositionAndUpdate(origin.getX() + 7.69, cow.posY, origin.getZ() + 7.70);
                },
                m -> {
                    if (ateOn(helper, m.animals.get(0), DAY)) {
                        helper.check(m.feeder.food() == 0, "the Manger holds " + contents(m.feeder));
                        return true;
                    }
                    return false;
                });
    }

    // Fed at the Manger and not by hand, she is fed today on her stat sheet and her herd book page, which name the
    // Manger, and the book's contents show her fed by a feeding block.
    @Scenario(timeoutTicks = MORNING)
    public static void aMangerMealShowsOnTheFedRow(ScenarioHelper helper) {
        morning(helper, EntityCow.class, new int[][]{{7, 4}}, FeederKind.MANGER, new int[]{1, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 1)),
                m -> {
                    EntityAnimal cow = m.animals.get(0);
                    if (!ateOn(helper, cow, DAY)) {
                        return false;
                    }
                    Text expected = Text.of("gui.barnyard_romance.herd_book.fed_today_by", Text.of("block.barnyard_romance.manger"));
                    long now = helper.world().getTotalWorldTime();
                    // The live sheet reads the overworld's clock: set to the scenario's for the look.
                    helper.setClock(m.clock);
                    Text live = fedRow(StatSheet.lines(LiveSubject.facts(cow).orElseThrow(AssertionError::new)));
                    helper.checkEquals(expected, live, "her fed row");
                    HerdBooks.register(new ItemStack(HerdContent.HERD_BOOK), cow);
                    HerdBookData data = HerdBookData.get(helper.world());
                    HerdRecord record = data.record(cow.getUniqueID());
                    HerdLedger.Node node = data.ledger().node(cow.getUniqueID());
                    for (boolean loaded : new boolean[]{true, false}) {
                        HerdEntry entry = HerdStatus.entry(record, node, now, m.clock, loaded);
                        String how = loaded ? "" : " while unloaded";
                        String page = "missing";
                        for (HerdEntry.Line line : entry.lines()) {
                            if (line.kind() == StatKind.FED) {
                                page = describe(line.text());
                            }
                        }
                        helper.checkEquals("gui.barnyard_romance.herd_book.fed_today_by(block.barnyard_romance.manger)", page, "her page's fed row" + how);
                        helper.checkEquals(HerdEntry.Fed.FEEDER, entry.fed(), "how the contents page shows her fed" + how);
                    }
                    return true;
                });
    }

    // The pen is loaded just after sunrise, long enough for the nearest cow to walk over and eat, then unloaded for
    // three days. The other two never had their chance that morning, so the Manger feeds them that day when the pen
    // loads again, and the food it holds lasts the whole herd the same.
    @Scenario(timeoutTicks = MORNING)
    public static void aBriefMorningLoadLeavesTheRestOfTheDayToCatchUp(ScenarioHelper helper) {
        FeederTile[] reloaded = {null};
        morning(helper, EntityCow.class, new int[][]{{3, 4}, {7, 3}, {7, 5}}, FeederKind.MANGER, new int[]{1, 4},
                m -> m.feeder.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 6)),
                m -> {
                    if (reloaded[0] == null) {
                        long ate = m.animals.stream().filter(cow -> ateOn(helper, cow, DAY)).count();
                        if (ate == 0L) {
                            return false;
                        }
                        helper.check(ate < m.animals.size(), "every cow ate before the pen could unload");
                        m.animals.forEach(FeederScenarios::holdStill);
                        // Unloaded: saved and taken out of the world, so nothing ticks it. It comes back three days on,
                        // as from a save, and settles the days it missed.
                        BlockPos pos = m.at;
                        NBTTagCompound saved = m.feeder.writeToNBT(new NBTTagCompound());
                        helper.world().removeTileEntity(pos);
                        m.clock += 3L * 24_000L;
                        reloaded[0] = (FeederTile) TileEntity.create(helper.world(), saved);
                        helper.world().setTileEntity(pos, reloaded[0]);
                        m.feeder = reloaded[0];
                        return false;
                    }
                    if (reloaded[0].settledDay() < DAY + 3L) {
                        return false;
                    }
                    helper.check(reloaded[0].food() == 0, "the Manger holds " + contents(reloaded[0]));
                    for (EntityAnimal cow : m.animals) {
                        FamiliarityState care = FamiliarityScenarios.care(helper, cow);
                        helper.checkEquals(DAY + 3L, care.hunger().settledDay(), "the day a cow is settled to");
                        helper.check(care.hunger().lastAteDay() == DAY + 1L && care.hunger().lastHungryDay() == DAY + 2L,
                                "a cow last ate on day " + care.hunger().lastAteDay() + " and was last hungry on " + care.hunger().lastHungryDay());
                        // One hungry day each: one that missed the brief morning would have lost twice this.
                        helper.check(Math.abs(care.familiarity() - 0.75) < 1.0e-6, "a cow's familiarity is " + care.familiarity());
                        UpkeepScenarios.assertHealth(helper, cow, 9.0F);
                    }
                    return true;
                });
    }

    // A comparator reading the Manger gives a chest's signal for what it holds: up when wheat goes in, and 0 again
    // once it's empty.
    @Scenario
    public static void aComparatorReadsHowFullAMangerIs(ScenarioHelper helper) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
        BlockPos comparator = helper.pos(5, 0, 4);
        // A comparator reads the block its facing points at.
        helper.world().setBlockState(comparator, Blocks.UNPOWERED_COMPARATOR.getDefaultState().withProperty(BlockRedstoneComparator.FACING, EnumFacing.WEST));
        manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 64));
        boolean[] emptied = {false};
        UpkeepScenarios.eachTick(helper, () -> {
            TileEntity reader = helper.world().getTileEntity(comparator);
            int signal = reader instanceof TileEntityComparator ? ((TileEntityComparator) reader).getOutputSignal() : -1;
            if (!emptied[0] && signal > 0) {
                helper.checkEquals(Container.calcRedstoneFromInventory(manger), signal, "the comparator's signal from 64 wheat");
                manger.setInventorySlotContents(0, ItemStack.EMPTY);
                emptied[0] = true;
            } else if (emptied[0] && signal == 0) {
                helper.succeed();
                return true;
            }
            return false;
        });
    }

    // Each grid has to make its own block and not a vanilla one: five planks in a U is a boat and three bricks in a
    // V a flower pot, which is why the Trough takes slabs and the Pet Bowl a full row of bricks.
    @Scenario
    public static void feedingBlockRecipesCraftTheirBlocks(ScenarioHelper helper) {
        ItemStack e = ItemStack.EMPTY;
        ItemStack p = new ItemStack(Blocks.PLANKS);
        ItemStack s = new ItemStack(Items.STICK);
        ItemStack h = new ItemStack(Blocks.HAY_BLOCK);
        ItemStack b = new ItemStack(Items.BRICK);
        ItemStack w = new ItemStack(Items.WHEAT_SEEDS);
        ItemStack l = new ItemStack(Blocks.WOODEN_SLAB);
        ItemStack g = new ItemStack(Items.WHEAT);
        crafts(helper, "bird_feeder", e, s, e, e, w, e, p, p, p);
        crafts(helper, "trough", l, g, l, l, l, l);
        crafts(helper, "feeder", p, e, p, p, h, p, p, p, p);
        crafts(helper, "manger", s, s, s, s, h, s, p, s, p);
        crafts(helper, "pet_bowl", b, e, b, b, b, b);
        helper.succeed();
    }

    // Six items fill the grid's top two rows, nine all of it.
    private static void crafts(ScenarioHelper helper, String name, ItemStack... grid) {
        InventoryCrafting input = new InventoryCrafting(new Container() {
            @Override
            public boolean canInteractWith(EntityPlayer player) {
                return true;
            }
        }, 3, 3);
        for (int i = 0; i < grid.length; i++) {
            input.setInventorySlotContents(i, grid[i].copy());
        }
        IRecipe recipe = CraftingManager.findMatchingRecipe(input, helper.world());
        String made = recipe == null ? "nothing" : String.valueOf(recipe.getRegistryName());
        helper.checkEquals("barnyard_romance:" + name, made, "what the " + name + " grid makes");
        helper.check(recipe.getRecipeOutput().getItem() == FeedContent.ITEMS.get(kind(name)), "the " + name + " recipe makes " + recipe.getRecipeOutput());
    }

    private static FeederKind kind(String id) {
        for (FeederKind kind : FeederKind.values()) {
            if (kind.id().equals(id)) {
                return kind;
            }
        }
        throw new IllegalArgumentException(id);
    }

    // A morning scenario: its animals, its feeding block and the clock the block runs on.
    private static final class Morning {
        final List<EntityAnimal> animals;
        FeederTile feeder;
        final BlockPos at;
        long clock = SUNRISE - 20L;

        Morning(List<EntityAnimal> animals, FeederTile feeder, BlockPos at) {
            this.animals = animals;
            this.feeder = feeder;
            this.at = at;
        }
    }

    // A morning step: true once the scenario has passed.
    private interface MorningStep {
        boolean run(Morning morning);
    }

    // Landed animals, fenced in round the edge of the floor, farm-raised and familiar (80%) at 10 health and settled
    // up to today (DAY), around a feeding block at this column. The block runs on the scenario's own clock, which starts
    // 20 ticks before sunrise and moves on a tick each tick; a scenario can move it further.
    private static void morning(ScenarioHelper helper, Class<? extends EntityAnimal> type, int[][] columns, FeederKind kind, int[] at,
                                Consumer<Morning> setUp, MorningStep each) {
        List<EntityAnimal> animals = new ArrayList<>();
        for (int[] column : columns) {
            EntityAnimal animal = spawn(helper, type, column[0], column[1]);
            // Familiar females from the first tick, so two males never start a fight while they land.
            unsettled(animal, 0.8, DAY, Upkeep.NONE);
            animals.add(animal);
        }
        Morning[] morning = {null};
        UpkeepScenarios.eachTick(helper, () -> {
            if (morning[0] == null) {
                if (!ready(helper, animals)) {
                    return false;
                }
                penIn(helper);
                // Back to where they started, in case one wandered to the edge and is now in the fence.
                for (int i = 0; i < animals.size(); i++) {
                    BlockPos start = helper.pos(columns[i][0], 0, columns[i][1]);
                    animals.get(i).setPositionAndUpdate(start.getX() + 0.5, animals.get(i).posY, start.getZ() + 0.5);
                }
                animals.forEach(animal -> unsettled(animal, 0.8, DAY, Upkeep.NONE));
                BlockPos pos = helper.pos(at[0], 0, at[1]);
                morning[0] = new Morning(animals, blockAt(helper, kind, pos), pos);
                morning[0].feeder.runOnClock(morning[0].clock);
                setUp.accept(morning[0]);
                return false;
            }
            Morning m = morning[0];
            m.clock++;
            if (each.run(m)) {
                helper.succeed();
                return true;
            }
            m.feeder.runOnClock(m.clock);
            return false;
        });
    }

    // A fence round the edge of the plot's floor: the newer versions' pen, a block in from the plot's own fence.
    private static void penIn(ScenarioHelper helper) {
        for (int x = 0; x <= 8; x++) {
            for (int z = 0; z <= 8; z++) {
                if (x == 0 || x == 8 || z == 0 || z == 8) {
                    helper.world().setBlockState(helper.pos(x, 0, z), Blocks.OAK_FENCE.getDefaultState());
                }
            }
        }
    }

    // By hand, on the scenario's clock: the overworld's is set to it for the feed and put back.
    private static void handFeed(ScenarioHelper helper, EntityAnimal animal, long clock) {
        long before = helper.world().getWorldTime();
        try {
            helper.world().setWorldTime(clock);
            helper.rightClick(helper.player(), animal, new ItemStack(Items.WHEAT));
        } finally {
            helper.world().setWorldTime(before);
        }
    }

    private static boolean ateOn(ScenarioHelper helper, EntityAnimal animal, long day) {
        return FamiliarityScenarios.care(helper, animal).hunger().lastAteDay() == day;
    }

    // The animal's walk to a feeding block is under way: its task is running.
    private static boolean taskRunning(EntityAnimal animal) {
        for (EntityAITasks.EntityAITaskEntry entry : animal.tasks.taskEntries) {
            if (entry.using && entry.action instanceof EatAtFeederTask) {
                return true;
            }
        }
        return false;
    }

    // Three familiar cows at 10 health and 80%, ten days unsettled, around a Manger holding 6 wheat.
    private static void threeCowsAndAManger(ScenarioHelper helper, BiConsumer<List<EntityAnimal>, FeederTile> then) {
        onceLanded(helper, EntityCow.class, new int[][]{{3, 4}, {5, 4}, {4, 6}}, cows -> {
            FeederTile manger = blockAt(helper, FeederKind.MANGER, 4, 4);
            manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 6));
            cows.forEach(cow -> unsettled(cow, 0.8, DAY - 10L, Upkeep.NONE));
            manger.refreshHerd();
            assertHerd(helper, manger, cows);
            then.accept(cows, manger);
        });
    }

    // Packed a block apart around the middle.
    private static List<EntityAnimal> twentyCows(ScenarioHelper helper) {
        List<EntityAnimal> cows = new ArrayList<>();
        for (int x = 2; x <= 6; x++) {
            for (int z = 2; z <= 6; z++) {
                if ((x != 4 || z != 4) && cows.size() < 20) {
                    cows.add(spawn(helper, EntityCow.class, x, z));
                }
            }
        }
        return cows;
    }

    // The 20 cows, 15 days unsettled at 80% and 10 health, around a Manger holding 180 wheat: food for 9 days.
    private static FeederTile stockedFor20(ScenarioHelper helper, List<EntityAnimal> cows, int x, int z) {
        FeederTile manger = blockAt(helper, FeederKind.MANGER, x, z);
        manger.setInventorySlotContents(0, new ItemStack(Items.WHEAT, 64));
        manger.setInventorySlotContents(1, new ItemStack(Items.WHEAT, 64));
        manger.setInventorySlotContents(2, new ItemStack(Items.WHEAT, 52));
        cows.forEach(cow -> unsettled(cow, 0.8, DAY - 15L, Upkeep.NONE));
        manger.refreshHerd();
        assertHerd(helper, manger, cows);
        return manger;
    }

    // Animals spawned on these columns. Once all have landed they're held still, so only the scenario moves them.
    private static void onceLanded(ScenarioHelper helper, Class<? extends EntityAnimal> type, int[][] columns, Consumer<List<EntityAnimal>> then) {
        List<EntityAnimal> animals = new ArrayList<>();
        for (int[] column : columns) {
            animals.add(spawn(helper, type, column[0], column[1]));
        }
        helper.once(() -> ready(helper, animals), () -> {
            animals.forEach(FeederScenarios::holdStill);
            then.accept(animals);
        });
    }

    // At the middle of the column.
    private static <T extends EntityAnimal> T spawn(ScenarioHelper helper, Class<T> type, int x, int z) {
        return helper.spawn(type, x + 0.5, z + 0.5);
    }

    // The animals have landed, and the chunks around the plot are loaded, as a block waits for before it settles
    // anything. All four corners: two opposite ones can leave out a chunk that a block between them reaches.
    private static boolean ready(ScenarioHelper helper, List<? extends EntityAnimal> animals) {
        return animals.stream().allMatch(animal -> animal.onGround)
                && Stream.of(helper.pos(0, 0, 0), helper.pos(8, 0, 0), helper.pos(0, 0, 8), helper.pos(8, 0, 8))
                        .allMatch(corner -> FeederTile.animalsLoaded(helper.world(), corner));
    }

    private static void holdStill(EntityAnimal animal) {
        animal.setNoAI(true);
        animal.getNavigator().clearPath();
    }

    private static FeederTile blockAt(ScenarioHelper helper, FeederKind kind, int x, int z) {
        return blockAt(helper, kind, helper.pos(x, 0, z));
    }

    private static FeederTile blockAt(ScenarioHelper helper, FeederKind kind, BlockPos pos) {
        helper.world().setBlockState(pos, FeedContent.BLOCKS.get(kind).getDefaultState());
        return (FeederTile) helper.world().getTileEntity(pos);
    }

    // A one-high fence ring two blocks out from the middle: a 3x3 pen.
    private static void fenceRing(ScenarioHelper helper, BlockPos middle) {
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (Math.max(Math.abs(dx), Math.abs(dz)) == 2) {
                    helper.world().setBlockState(middle.add(dx, 0, dz), Blocks.OAK_FENCE.getDefaultState());
                }
            }
        }
    }

    // Farm-raised and familiar.
    private static void familiar(EntityAnimal animal, double familiarity) {
        AnimalStore.set(animal, AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.fed(familiarity, -1L).withOrigin(Origin.FARM)));
    }

    // Farm-raised, at this familiarity and 10 health, settled up to the start of day `from` and unfed since.
    private static void unsettled(EntityAnimal animal, double familiarity, long from, Upkeep upkeep) {
        AnimalStore.set(animal, AnimalTraits.of(Sex.FEMALE, 1.0).with(CARE, FamiliarityState.NONE.fed(familiarity, -1L).withOrigin(Origin.FARM)
                .withHunger(new Hunger(from, -1L, -1L)).withUpkeep(upkeep)));
        animal.setHealth(10.0F);
    }

    private static long settledDay(ScenarioHelper helper, EntityAnimal animal) {
        return FamiliarityScenarios.care(helper, animal).hunger().settledDay();
    }

    private static void assertHerd(ScenarioHelper helper, FeederTile feeder, List<? extends EntityAnimal> expected) {
        Set<UUID> herd = new HashSet<>(feeder.herd());
        Set<UUID> ids = expected.stream().map(EntityAnimal::getUniqueID).collect(Collectors.toSet());
        helper.check(herd.equals(ids) && feeder.herd().size() == ids.size(),
                "the herd holds " + feeder.herd().size() + " animals, expected " + ids.size() + (herd.equals(ids) ? "" : " others"));
    }

    private static void assertSettled(ScenarioHelper helper, EntityAnimal animal, float health, double familiarity) {
        FamiliarityState care = FamiliarityScenarios.care(helper, animal);
        helper.checkEquals(DAY, care.hunger().settledDay(), "the day the cow is settled to");
        UpkeepScenarios.assertHealth(helper, animal, health);
        helper.check(Math.abs(care.familiarity() - familiarity) < 1.0e-6, "the cow's familiarity is " + care.familiarity() + ", expected " + familiarity);
    }

    private static Text fedRow(List<StatLine> lines) {
        for (StatLine line : lines) {
            if (line.kind() == StatKind.FED) {
                return line.text();
            }
        }
        return Text.of("missing");
    }

    // A translated text as key(arg, ...), so it can be checked without the server translating it.
    private static String describe(ITextComponent text) {
        if (!(text instanceof TextComponentTranslation)) {
            return text.getUnformattedText();
        }
        TextComponentTranslation translation = (TextComponentTranslation) text;
        StringBuilder out = new StringBuilder(translation.getKey());
        Object[] args = translation.getFormatArgs();
        if (args.length > 0) {
            out.append('(');
            for (int i = 0; i < args.length; i++) {
                out.append(i > 0 ? ", " : "").append(args[i] instanceof ITextComponent ? describe((ITextComponent) args[i]) : String.valueOf(args[i]));
            }
            out.append(')');
        }
        return out.toString();
    }

    private static int count(IInventory inventory, Item item) {
        int count = 0;
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            if (inventory.getStackInSlot(slot).getItem() == item) {
                count += inventory.getStackInSlot(slot).getCount();
            }
        }
        return count;
    }

    private static int dropped(List<EntityItem> dropped, Item item) {
        return dropped.stream().filter(entity -> entity.getItem().getItem() == item).mapToInt(entity -> entity.getItem().getCount()).sum();
    }

    private static String contents(IInventory inventory) {
        StringBuilder text = new StringBuilder("[");
        for (int slot = 0; slot < inventory.getSizeInventory(); slot++) {
            if (!inventory.getStackInSlot(slot).isEmpty()) {
                text.append(text.length() > 1 ? ", " : "").append(inventory.getStackInSlot(slot));
            }
        }
        return text.append("]").toString();
    }
}
