package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.nbt.NBTTagString;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.config.Tuning;
import net.modcrafters.minecraft.hearthlib.util.GameDay;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

// Nine slots of plain food for a feeding block's animals, as the newer versions' FeederBlockEntity. Food goes in by
// hand, hopper or pipe from any side, but only what FeederFoods allows, and only the animals take it out (takeOne).
// The block remembers its herd (FeederHerd) and, when its pen loads after missed days, settles them for the whole herd
// at once (FeederCatchUp). How full it looks (fill) goes to the client with the block's update, since 1.12.2's block
// metadata only has room for the facing.
public class FeederTile extends TileEntity implements ISidedInventory, ITickable {
    public static final int SLOTS = 9;
    private static final int[] ALL_SLOTS = {0, 1, 2, 3, 4, 5, 6, 7, 8};
    private static final long NEVER = -1L;
    // A block that hasn't ticked for longer than this isn't running (unloaded, or waiting for the chunks around it to
    // load), so no animal waits for it.
    private static final long RUNNING_TICKS = 2L;
    // The window's values: days of food, then the herd's size.
    public static final int DAYS = 0;
    public static final int ANIMALS = 1;

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private final FeederHerd herd = new FeederHerd();
    // The herd's days before this one are settled.
    private long settledDay = NEVER;
    // The last day the block ticked after sunrise, when its herd could walk over and eat from it.
    private long liveDay = NEVER;
    // Not saved: a catch-up cut short by an unload starts again from where each animal's own days have reached.
    private @Nullable FeederCatchUp catchUp;
    // A block just placed finds its herd on its first tick; one loaded from a save has its herd already.
    private boolean placed = true;
    // The game time it last ticked with the chunks around it loaded.
    private long lastTick = Long.MIN_VALUE;
    // Every tick, waiting or not, so a wait for the chunks isn't taken for an unload (see TickGap).
    private final TickGap gap = new TickGap();
    // Not saved, and always 0 in a game: a scenario runs a block on a clock of its own, this far from the overworld's.
    private long clockShift;
    // How full it looks, 0 to FeederFill.LEVELS. The client's copy comes with the block's update.
    private int fill;
    // The client's copies of the window's values.
    private int clientDays;
    private int clientAnimals;

    public FeederKind kind() {
        if (world != null) {
            Block block = world.getBlockState(pos).getBlock();
            if (block instanceof FeederBlock) {
                return ((FeederBlock) block).kind();
            }
        }
        return FeederKind.MANGER;
    }

    @Override
    public void update() {
        if (world != null && !world.isRemote) {
            tick(clock());
        }
    }

    // One tick at this overworld clock time (a scenario passes its own): the herd is found again on the block's own
    // tick of the minute, the herd's missed days are settled once a day has turned, and from sunrise the herd walks over
    // to eat (MorningFeeding) on the block's own tick of each second.
    public void tick(long clock) {
        long now = world.getTotalWorldTime();
        // Inventory edits update at once; this also picks up config reloads and herd changes.
        if (placed || Math.floorMod(now - refreshSlot(), 20L) == 0L) {
            updateFoodLevel();
        }
        long today = GameDay.of(clock);
        gap.tick(now);
        boolean refresh = placed || FeederHerd.due(now, refreshSlot());
        // Finding the herd and settling its days both need the animals around the block, which come with their chunks.
        if ((refresh || catchUp != null || settledDay < today) && !animalsLoaded(world, pos)) {
            return;
        }
        // Ticking all along, it ran on to the end of its last live day, so the morning feeding had all of it. Loaded
        // again after a break, it may have stopped partway through that day.
        boolean ranOn = gap.ranOn();
        lastTick = now;
        if (refresh) {
            placed = false;
            refreshHerd();
        }
        if (catchUp == null && settledDay < today) {
            catchUp = FeederCatchUp.start(this, today, liveDay, ranOn);
        }
        if (catchUp != null && catchUp.step(this, FeederRules.ANIMAL_DAYS_PER_TICK)) {
            settledDay = catchUp.today();
            catchUp = null;
            markDirty();
        }
        if (catchUp == null && liveDay < today && GameDay.afterSunrise(clock)) {
            liveDay = today;
            markDirty();
        }
        // Only once today is settled, and so only on a day that is live: catch-up never hands out food for it again.
        if (catchUp == null && settledDay >= today && liveDay == today
                && Math.floorMod(now - refreshSlot(), (long) FeederRules.ROUND_TICKS) == 0L) {
            MorningFeeding.tick(this, clock);
        }
    }

    // Finds the herd again: the familiar animals of its kind around it that can walk to it.
    public void refreshHerd() {
        HerdRefresh.refresh(this);
    }

    // The animals that eat here, nearest first when last found.
    public List<UUID> herd() {
        return herd.members();
    }

    public boolean herdHolds(UUID id) {
        return herd.contains(id);
    }

    void setHerd(List<UUID> ids) {
        herd.set(ids);
        index();
        markDirty();
    }

    // The overworld clock as this block sees it: the overworld's own in a game.
    public long clock() {
        return WorldClock.overworld(world) + clockShift;
    }

    // For scenarios: the block runs on this clock from now on, moving on with the overworld's.
    public void runOnClock(long clock) {
        clockShift = clock - WorldClock.overworld(world);
    }

    public long settledDay() {
        return settledDay;
    }

    public int refreshSlot() {
        return FeederHerd.refreshSlot(pos.hashCode());
    }

    public int fill() {
        return fill;
    }

    // One item eaten from the first slot with food in it; empty when there's nothing left.
    public ItemStack takeOne() {
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = items.get(slot);
            if (!stack.isEmpty()) {
                ItemStack taken = stack.splitStack(1);
                markDirty();
                return taken;
            }
        }
        return ItemStack.EMPTY;
    }

    // Every item inside, counted one by one.
    public int food() {
        int food = 0;
        for (ItemStack stack : items) {
            food += stack.getCount();
        }
        return food;
    }

    @Override
    public void markDirty() {
        super.markDirty();
        updateFoodLevel();
    }

    private void updateFoodLevel() {
        if (world == null || world.isRemote) {
            return;
        }
        int level = FeederFill.level(food(), herd.size(), fullDays(kind()));
        if (level != fill) {
            fill = level;
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
    }

    private static int fullDays(FeederKind kind) {
        Tuning tuning = BarnyardConfig.current().tuning();
        switch (kind) {
            case MANGER:
                return tuning.mangerFullDays();
            case BIRD_FEEDER:
                return tuning.birdFeederFullDays();
            case PET_BOWL:
                return tuning.petBowlFullDays();
            case TROUGH:
                return tuning.troughFullDays();
            default:
                return tuning.feederFullDays();
        }
    }

    // Whether the chunks every block of a herd's reach from here touches are loaded, entities and all: nine at the
    // usual reach.
    public static boolean animalsLoaded(World world, BlockPos pos) {
        int range = BarnyardConfig.current().tuning().feederRange();
        for (int x = FeederHerd.firstChunk(pos.getX(), range); x <= FeederHerd.lastChunk(pos.getX(), range); x++) {
            for (int z = FeederHerd.firstChunk(pos.getZ(), range); z <= FeederHerd.lastChunk(pos.getZ(), range); z++) {
                if (world.getChunkProvider().getLoadedChunk(x, z) == null) {
                    return false;
                }
            }
        }
        return true;
    }

    // Running now on the animal's server, so it will get to the animal: it has ticked within the last RUNNING_TICKS
    // with the chunks around it loaded.
    boolean running(EntityAnimal animal) {
        return !isInvalid() && world != null && animal.world.getMinecraftServer() == world.getMinecraftServer()
                && lastTick >= world.getTotalWorldTime() - RUNNING_TICKS;
    }

    // The block placed somewhere else may hold a different kind of tile; only a new block replaces this one.
    @Override
    public boolean shouldRefresh(World world, BlockPos pos, IBlockState oldState, IBlockState newState) {
        return oldState.getBlock() != newState.getBlock();
    }

    @Override
    public void onLoad() {
        index();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        FeederIndex.remove(this);
    }

    @Override
    public void onChunkUnload() {
        super.onChunkUnload();
        FeederIndex.remove(this);
    }

    private void index() {
        if (world != null && !world.isRemote && !isInvalid()) {
            FeederIndex.add(this);
        }
    }

    // The server decides; the client's copy takes anything and is corrected by it.
    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return world == null || world.isRemote || FeederFoods.accepts(world, kind(), stack);
    }

    @Override
    public int[] getSlotsForFace(EnumFacing side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, EnumFacing side) {
        return isItemValidForSlot(slot, stack);
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, EnumFacing side) {
        return false;
    }

    // Pipes reach it the way hoppers do: in from any side, and never out.
    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return (T) (facing == null ? new InsertOnly(this) : new SidedInvWrapper(this, facing));
        }
        return super.getCapability(capability, facing);
    }

    // Without a side, as some mods ask: the same rules as every side.
    private static final class InsertOnly extends InvWrapper {
        InsertOnly(FeederTile feeder) {
            super(feeder);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }
    }

    @Override
    public int getSizeInventory() {
        return SLOTS;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getStackInSlot(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack decrStackSize(int slot, int count) {
        ItemStack taken = ItemStackHelper.getAndSplit(items, slot, count);
        if (!taken.isEmpty()) {
            markDirty();
        }
        return taken;
    }

    @Override
    public ItemStack removeStackFromSlot(int slot) {
        return ItemStackHelper.getAndRemove(items, slot);
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getInventoryStackLimit()) {
            stack.setCount(getInventoryStackLimit());
        }
        markDirty();
    }

    @Override
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return world != null && world.getTileEntity(pos) == this
                && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public int getField(int id) {
        if (world != null && world.isRemote) {
            return id == ANIMALS ? clientAnimals : clientDays;
        }
        int animals = herd.size();
        return id == ANIMALS ? animals : food() / Math.max(1, animals);
    }

    @Override
    public void setField(int id, int value) {
        if (id == ANIMALS) {
            clientAnimals = value;
        } else if (id == DAYS) {
            clientDays = value;
        }
    }

    @Override
    public int getFieldCount() {
        return 2;
    }

    @Override
    public void clear() {
        items.clear();
        markDirty();
    }

    @Override
    public String getName() {
        return "tile." + Constants.MOD_ID + "." + kind().id() + ".name";
    }

    @Override
    public boolean hasCustomName() {
        return false;
    }

    @Override
    public ITextComponent getDisplayName() {
        return new TextComponentTranslation(getName());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemStackHelper.loadAllItems(tag, items);
        List<UUID> ids = new ArrayList<>();
        NBTTagList saved = tag.getTagList("herd", NBT.TAG_STRING);
        for (int i = 0; i < saved.tagCount(); i++) {
            try {
                ids.add(UUID.fromString(saved.getStringTagAt(i)));
            } catch (IllegalArgumentException ignored) {
                // Not an id: left out, and found again with the rest of the herd within the minute.
            }
        }
        herd.set(ids);
        settledDay = tag.hasKey("settledDay", NBT.TAG_LONG) ? tag.getLong("settledDay") : NEVER;
        liveDay = tag.hasKey("liveDay", NBT.TAG_LONG) ? tag.getLong("liveDay") : NEVER;
        fill = tag.getInteger("fill");
        placed = false;
        index();
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        ItemStackHelper.saveAllItems(tag, items);
        NBTTagList saved = new NBTTagList();
        for (UUID id : herd.members()) {
            saved.appendTag(new NBTTagString(id.toString()));
        }
        tag.setTag("herd", saved);
        tag.setLong("settledDay", settledDay);
        tag.setLong("liveDay", liveDay);
        tag.setInteger("fill", fill);
        return tag;
    }

    // The client only needs how full it looks; the window sends the food itself.
    @Override
    public NBTTagCompound getUpdateTag() {
        NBTTagCompound tag = super.getUpdateTag();
        tag.setInteger("fill", fill);
        return tag;
    }

    @Override
    public void handleUpdateTag(NBTTagCompound tag) {
        fill = tag.getInteger("fill");
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        fill = packet.getNbtCompound().getInteger("fill");
        if (world != null) {
            world.markBlockRangeForRenderUpdate(pos, pos);
        }
    }
}
