package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.inventory.ItemStackHelper;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.network.NetworkManager;
import net.minecraft.network.play.server.SPacketUpdateTileEntity;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ITickable;
import net.minecraft.util.NonNullList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.util.Constants.NBT;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.hearthlib.world.WorldClock;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.UUID;

// Sixteen nests, as the newer versions' NestingBoxBlockEntity. A fertilized egg has a nest to itself and the box counts
// it down to hatching; plain eggs pile up in a nest to their stack size. Players may put fertilized eggs back but never
// plain ones, and hoppers may only take plain eggs out. A fertilized egg that leaves the box, any way at all, goes wild;
// one put back starts a fresh countdown and hatches a chick with no parents.
public class NestingBoxTile extends TileEntity implements ISidedInventory, ITickable {
    public static final int SLOTS = 16;
    private static final int[] ALL_SLOTS = new int[SLOTS];
    // The countdowns are brought up to date once a second.
    private static final int COUNT_EVERY = 20;
    private static final long NEVER = Long.MIN_VALUE;

    static {
        for (int slot = 0; slot < SLOTS; slot++) {
            ALL_SLOTS[slot] = slot;
        }
    }

    private NonNullList<ItemStack> items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
    private @Nullable NestOccupant occupant;
    // The game time and overworld clock time the countdowns were last brought up to date, saved so they catch up after
    // an unload.
    private long lastCounted = NEVER;
    private long lastClock = NEVER;
    // Eggs whose chick couldn't be made, say because its animal's mod is gone. They stay in their nests.
    private final Set<ItemStack> stuck = Collections.newSetFromMap(new IdentityHashMap<>());
    // Set when the box was removed with a hen who couldn't come out: she's in the box it dropped (see beforeRemoved).
    private boolean droppedWithHen;
    // The client's copy of the sitting hen's nest plus one, sent by the window.
    private int clientSitting;

    // The nest an egg would go in, or -1 when there's no room: a pile of the same plain egg with room, else an empty
    // nest. The nest of a hen sitting in the box is hers.
    public int canPlaceEgg(ItemStack egg) {
        if (!EggStacks.isFertilized(egg)) {
            for (int slot = 0; slot < SLOTS; slot++) {
                ItemStack pile = items.get(slot);
                if (!reserved(slot) && !pile.isEmpty() && same(pile, egg) && pile.getCount() < pile.getMaxStackSize()) {
                    return slot;
                }
            }
        }
        for (int slot = 0; slot < SLOTS; slot++) {
            if (!reserved(slot) && items.get(slot).isEmpty()) {
                return slot;
            }
        }
        return -1;
    }

    private static boolean same(ItemStack a, ItemStack b) {
        return ItemStack.areItemsEqual(a, b) && ItemStack.areItemStackTagsEqual(a, b);
    }

    public boolean occupied() {
        return occupant != null;
    }

    public @Nullable NestOccupant occupant() {
        return occupant;
    }

    private boolean reserved(int slot) {
        return occupant != null && occupant.slot() == slot;
    }

    // The hen leaves the world to sit in the box, saved whole, and comes back out with all her eggs laid. She sits
    // longer for more eggs (EggRules.sitTicks). Her nest is the one her first egg goes in.
    public boolean enter(EntityAnimal hen, List<ItemStack> eggs, long now) {
        if (eggs.isEmpty() || occupant != null || world == null || world.isRemote || !LayInNestTask.walks(hen)) {
            return false;
        }
        int slot = canPlaceEgg(eggs.get(0));
        if (slot < 0) {
            return false;
        }
        NBTTagCompound saved = new NBTTagCompound();
        if (!hen.writeToNBTOptional(saved)) {
            return false;
        }
        NestingBoxes.entered(hen.getUniqueID());
        hen.setDead();
        List<ItemStack> single = new ArrayList<>();
        for (ItemStack egg : eggs) {
            ItemStack one = egg.copy();
            one.setCount(1);
            single.add(one);
        }
        occupant = new NestOccupant(saved, single, now + EggRules.sitTicks(eggs.size()), slot, hen.getUniqueID());
        sendToClients();
        return true;
    }

    // Her time is up: she comes out, her first egg goes in her nest and the rest wherever they fit; any that don't are
    // left in front of the box. If she can't be brought back she stays in, and tries again a quarter of an hour later.
    public void finishSitting() {
        if (occupant == null || world == null || world.isRemote) {
            return;
        }
        NestOccupant done = occupant;
        if (!release(done)) {
            occupant = done.withExitAt(world.getTotalWorldTime() + EggRules.sitTicks(1));
            markDirty();
            return;
        }
        occupant = null;
        Vec3d front = exitPos();
        for (int i = 0; i < done.eggs().size(); i++) {
            ItemStack egg = done.eggs().get(i);
            if (!(i == 0 && intoNest(done.slot(), egg)) && !placeEgg(egg)) {
                InventoryHelper.spawnItemStack(world, front.x, front.y, front.z, WildEggs.taint(egg.copy()));
            }
        }
        sendToClients();
    }

    private boolean intoNest(int slot, ItemStack egg) {
        ItemStack pile = items.get(slot);
        if (pile.isEmpty()) {
            items.set(slot, egg.copy());
            markDirty();
            return true;
        }
        if (same(pile, egg) && pile.getCount() < pile.getMaxStackSize()) {
            pile.grow(1);
            markDirty();
            return true;
        }
        return false;
    }

    // Brings her back into the world in front of the hole. Another entity with her id (a box copied with its hen) would
    // stop her joining, so she takes a new one then. Her own old self, gone into the box this very tick, is still in the
    // world until the tick ends (1.12.2 removes the dead then), so it is taken out now.
    private boolean release(NestOccupant hen) {
        Entity entity = EntityList.createEntityFromNBT(hen.hen(), world);
        if (entity == null) {
            Constants.LOG.error("Couldn't bring back the {} sitting in the nesting box at {}; she stays in it", hen.hen().getString("id"), pos);
            return false;
        }
        Vec3d at = exitPos();
        entity.setLocationAndAngles(at.x, at.y, at.z, entity.rotationYaw, 0.0F);
        if (entity instanceof EntityAnimal) {
            EggLaying.resume((EntityAnimal) entity);
        }
        Entity existing = world instanceof WorldServer ? ((WorldServer) world).getEntityFromUuid(entity.getUniqueID()) : null;
        if (existing != null && existing.isDead) {
            world.removeEntityDangerously(existing);
        } else if (existing != null) {
            Constants.LOG.warn("Something else already has the id of the hen in the nesting box at {}, so she comes out with a new one", pos);
            entity.setUniqueId(UUID.randomUUID());
        }
        if (!world.spawnEntity(entity)) {
            Constants.LOG.error("Couldn't put the hen from the nesting box at {} back in the world; she stays in it", pos);
            return false;
        }
        NestingBoxes.left(hen.id());
        return true;
    }

    public boolean placeEgg(ItemStack egg) {
        int slot = canPlaceEgg(egg);
        if (slot < 0) {
            return false;
        }
        ItemStack pile = items.get(slot);
        if (pile.isEmpty()) {
            ItemStack one = egg.copy();
            one.setCount(1);
            items.set(slot, one);
        } else {
            pile.grow(1);
        }
        markDirty();
        if (egg.getCount() > 1) {
            ItemStack rest = egg.copy();
            rest.shrink(1);
            return placeEgg(rest);
        }
        return true;
    }

    // Counts the fertilized eggs down, including the time the box was unloaded, and hatches those that are done.
    @Override
    public void update() {
        if (world == null || world.isRemote) {
            return;
        }
        long now = world.getTotalWorldTime();
        long clock = WorldClock.overworld(world);
        if (occupant != null && occupant.exitAt() <= now) {
            finishSitting();
        }
        if (lastCounted == NEVER) {
            lastCounted = now;
        }
        if (lastClock == NEVER) {
            lastClock = clock;
        }
        // Time skipped by sleeping or /time add moves the clock but not the game time, and a stopped daylight cycle
        // moves only the game time: whichever went further counts.
        long elapsed = Math.max(now - lastCounted, clock - lastClock);
        boolean counting = elapsed >= COUNT_EVERY;
        if (counting) {
            lastCounted = now;
            lastClock = clock;
        }
        Vec3d exit = null;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack egg = items.get(slot);
            WildEgg wild = EggStacks.wild(egg);
            if (wild != null) {
                countWild(slot, egg, wild, counting ? elapsed : 0L, now);
                continue;
            }
            EggData data = EggStacks.data(egg);
            if (data == null) {
                continue;
            }
            // An egg laid before size ranges were kept takes the species' range the first time a box sees it. An
            // excluded species' egg is left as it was saved.
            BarnyardConfig config = BarnyardConfig.current();
            boolean stamped = data.sizeRange() == null && config.speciesEnabled(data.species());
            EggData stored = stamped ? data.withSizeRange(config.sizeFor(data.species())) : data;
            EggData left = counting ? stored.counted(elapsed) : stored;
            if (left.remainingTicks() <= 0L) {
                if (stuck.contains(egg)) {
                    continue;
                }
                // A chick that hatched while the box was unloaded, or while the night was slept through, was born when
                // its time ran out.
                long overdue = counting ? Math.max(0L, elapsed - stored.remainingTicks()) : 0L;
                exit = exit == null ? exitPos() : exit;
                if (Hatching.hatch(world, left, exit.x, exit.y, exit.z, now - overdue).isPresent()) {
                    items.set(slot, ItemStack.EMPTY);
                } else {
                    EggStacks.setData(egg, left);
                    stuck.add(egg);
                }
                markDirty();
            } else if (counting || stamped) {
                EggStacks.setData(egg, left);
                markDirty();
            }
        }
    }

    // A wild egg starts its countdown the first time the box sees it, then counts down and hatches like the others.
    private void countWild(int slot, ItemStack egg, WildEgg wild, long elapsed, long now) {
        if (WildEggs.start(egg, world.rand)) {
            markDirty();
            return;
        }
        if (elapsed <= 0L && wild.remainingTicks() > 0L) {
            return;
        }
        WildEgg left = wild.counted(elapsed);
        if (left.remainingTicks() <= 0L) {
            if (stuck.contains(egg)) {
                return;
            }
            long overdue = Math.max(0L, elapsed - wild.remainingTicks());
            Vec3d exit = exitPos();
            if (Hatching.hatchWild(world, left, exit.x, exit.y, exit.z, now - overdue).isPresent()) {
                items.set(slot, ItemStack.EMPTY);
            } else {
                EggStacks.setWild(egg, left);
                stuck.add(egg);
            }
        } else {
            EggStacks.setWild(egg, left);
        }
        markDirty();
    }

    // In front of the hole if there's room, else on top of the box, else the nearest free spot close by.
    public Vec3d exitPos() {
        if (world == null) {
            return bottomCenter(pos.up());
        }
        IBlockState state = world.getBlockState(pos);
        EnumFacing facing = state.getBlock() instanceof NestingBoxBlock ? state.getValue(NestingBoxBlock.FACING) : EnumFacing.NORTH;
        BlockPos front = pos.offset(facing);
        if (free(front)) {
            return bottomCenter(front);
        }
        if (free(pos.up())) {
            return bottomCenter(pos.up());
        }
        BlockPos best = null;
        for (BlockPos candidate : BlockPos.getAllInBox(pos.add(-2, -1, -2), pos.add(2, 1, 2))) {
            if (free(candidate) && (best == null || candidate.distanceSq(pos) < best.distanceSq(pos))) {
                best = candidate.toImmutable();
            }
        }
        return bottomCenter(best == null ? pos.up() : best);
    }

    private boolean free(BlockPos at) {
        return world.getBlockState(at).getCollisionBoundingBox(world, at) == null;
    }

    private static Vec3d bottomCenter(BlockPos at) {
        return new Vec3d(at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
    }

    public static boolean allowedByHand(ItemStack stack) {
        return EggStacks.isFertilized(stack);
    }

    // Breaking the box drops the eggs a sitting hen was about to leave along with the rest, and lets her out. Every
    // fertilized egg comes out wild. If she can't be brought back, the box drops with her still in it, and she tries
    // again once it's placed.
    void beforeRemoved() {
        for (ItemStack egg : items) {
            WildEggs.taint(egg);
        }
        if (occupant != null && world != null && !world.isRemote) {
            NestOccupant hen = occupant;
            occupant = null;
            for (ItemStack egg : hen.eggs()) {
                InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, WildEggs.taint(egg.copy()));
            }
            if (!release(hen)) {
                droppedWithHen = true;
                NBTTagCompound tag = new NBTTagCompound();
                tag.setTag("occupant", new NestOccupant(hen.hen(), Collections.emptyList(), hen.exitAt(), hen.slot(), hen.id()).write());
                ItemStack box = new ItemStack(EggsContent.NESTING_BOX);
                box.setTagInfo("BlockEntityTag", tag);
                InventoryHelper.spawnItemStack(world, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, box);
            }
        }
    }

    // The box item with the hen in it is dropped apart from the block's own drops, which must not add a second box. They
    // may be worked out before the box is removed, so then this checks whether she could be brought back.
    boolean dropsWithHen() {
        return droppedWithHen || occupant != null && world != null && EntityList.createEntityFromNBT(occupant.hen(), world) == null;
    }

    private void sendToClients() {
        markDirty();
        if (world != null && !world.isRemote) {
            IBlockState state = world.getBlockState(pos);
            world.notifyBlockUpdate(pos, state, state, 2);
        }
    }

    private boolean server() {
        return world != null && !world.isRemote;
    }

    // Whatever leaves a nest by any way at all goes wild if it's a fertilized egg: taken by hand, swapped out with a
    // hotbar key, or replaced. The stack is changed in place, wherever it went. The client's copy is left alone.
    @Override
    public ItemStack decrStackSize(int slot, int count) {
        ItemStack taken = ItemStackHelper.getAndSplit(items, slot, count);
        if (!taken.isEmpty()) {
            markDirty();
        }
        return server() ? WildEggs.taint(taken) : taken;
    }

    @Override
    public ItemStack removeStackFromSlot(int slot) {
        ItemStack taken = ItemStackHelper.getAndRemove(items, slot);
        return server() ? WildEggs.taint(taken) : taken;
    }

    @Override
    public void setInventorySlotContents(int slot, ItemStack stack) {
        ItemStack old = items.get(slot);
        if (old != stack && server()) {
            WildEggs.taint(old);
        }
        items.set(slot, stack);
        if (stack.getCount() > getInventoryStackLimit()) {
            stack.setCount(getInventoryStackLimit());
        }
        markDirty();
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
    public int getInventoryStackLimit() {
        return 64;
    }

    @Override
    public boolean isUsableByPlayer(EntityPlayer player) {
        return world.getTileEntity(pos) == this && player.getDistanceSq(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public void openInventory(EntityPlayer player) {
    }

    @Override
    public void closeInventory(EntityPlayer player) {
    }

    @Override
    public boolean isItemValidForSlot(int slot, ItemStack stack) {
        return allowedByHand(stack);
    }

    // Field 0, for the window: 0 for an empty box, else the sitting hen's nest plus one.
    @Override
    public int getField(int id) {
        if (id != 0) {
            return 0;
        }
        return server() ? (occupant == null ? 0 : occupant.slot() + 1) : clientSitting;
    }

    @Override
    public void setField(int id, int value) {
        if (id == 0) {
            clientSitting = value;
        }
    }

    @Override
    public int getFieldCount() {
        return 1;
    }

    @Override
    public void clear() {
        items.clear();
    }

    @Override
    public String getName() {
        return "container.barnyard_romance.nesting_box";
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
    public int[] getSlotsForFace(EnumFacing side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canInsertItem(int slot, ItemStack stack, EnumFacing side) {
        return false;
    }

    @Override
    public boolean canExtractItem(int slot, ItemStack stack, EnumFacing side) {
        return !EggStacks.isFertilized(stack);
    }

    // Pipes reach it the way hoppers do: only plain eggs come out, from any side or none.
    @Override
    public boolean hasCapability(Capability<?> capability, @Nullable EnumFacing facing) {
        return capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY || super.hasCapability(capability, facing);
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> @Nullable T getCapability(Capability<T> capability, @Nullable EnumFacing facing) {
        if (capability == CapabilityItemHandler.ITEM_HANDLER_CAPABILITY) {
            return (T) new SidedInvWrapper(this, facing == null ? EnumFacing.UP : facing);
        }
        return super.getCapability(capability, facing);
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        items = NonNullList.withSize(SLOTS, ItemStack.EMPTY);
        ItemStackHelper.loadAllItems(tag, items);
        occupant = tag.hasKey("occupant", NBT.TAG_COMPOUND) ? NestOccupant.read(tag.getCompoundTag("occupant")) : null;
        lastCounted = tag.hasKey("lastCounted", NBT.TAG_LONG) ? tag.getLong("lastCounted") : NEVER;
        lastClock = tag.hasKey("lastClock", NBT.TAG_LONG) ? tag.getLong("lastClock") : NEVER;
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        ItemStackHelper.saveAllItems(tag, items);
        if (occupant != null) {
            tag.setTag("occupant", occupant.write());
        }
        tag.setLong("lastCounted", lastCounted);
        tag.setLong("lastClock", lastClock);
        return tag;
    }

    @Override
    public NBTTagCompound getUpdateTag() {
        return writeToNBT(new NBTTagCompound());
    }

    @Override
    public SPacketUpdateTileEntity getUpdatePacket() {
        return new SPacketUpdateTileEntity(pos, 0, getUpdateTag());
    }

    @Override
    public void onDataPacket(NetworkManager net, SPacketUpdateTileEntity packet) {
        readFromNBT(packet.getNbtCompound());
    }
}
