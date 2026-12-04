package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

// The nesting box window, as the newer versions' NestingBoxMenu: sixteen nests (NestSlot), then the player's inventory
// and hotbar. The sitting hen's nest goes to the client as window property 0.
public class NestingBoxContainer extends Container {
    private final NestingBoxTile box;
    private int sentSitting = -1;

    public NestingBoxContainer(InventoryPlayer inventory, NestingBoxTile box) {
        this.box = box;
        for (int slot = 0; slot < NestingBoxTile.SLOTS; slot++) {
            addSlotToContainer(new NestSlot(box, slot, NestingBoxLayout.nestX(slot), NestingBoxLayout.nestY(slot)));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlotToContainer(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, NestingBoxLayout.INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlotToContainer(new Slot(inventory, column, 8 + column * 18, NestingBoxLayout.HOTBAR_Y));
        }
    }

    // The nest a hen is sitting in right now, or -1.
    public int sittingSlot() {
        return box.getField(0) - 1;
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendAllWindowProperties(this, box);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        int sitting = box.getField(0);
        if (sitting != sentSitting) {
            for (IContainerListener listener : listeners) {
                listener.sendWindowProperty(this, 0, sitting);
            }
            sentSitting = sitting;
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int data) {
        box.setField(id, data);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return box.isUsableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack moved = stack.copy();
        int nests = NestingBoxTile.SLOTS;
        if (index < nests) {
            // A fertilized egg goes wild on the way out; one that finds no room stays in its nest as it was.
            ItemStack out = WildEggs.taint(stack.copy());
            if (!mergeItemStack(out, nests, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
            stack.setCount(out.getCount());
        } else if (!NestingBoxTile.allowedByHand(stack) || !mergeItemStack(stack, 0, nests, false)) {
            // Shift-clicking would otherwise top up a pile of plain eggs, which only hens may add to.
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return moved;
    }

    // A nest: by hand only a fertilized egg goes in, one to a nest, and never in the nest a hen is sitting in. It goes
    // in wild, so one carried straight from another box forgets its parents too, and its countdown starts afresh.
    class NestSlot extends Slot {
        NestSlot(NestingBoxTile box, int slot, int x, int y) {
            super(box, slot, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return NestingBoxTile.allowedByHand(stack) && !getHasStack() && sittingSlot() != getSlotIndex();
        }

        // Shift-clicking fills a nest up to this, and tops up a nest of wild eggs of the same kind: one egg to a nest.
        @Override
        public int getSlotStackLimit() {
            return 1;
        }

        // Only a player puts a stack here on the server (hens and hatching go straight to the box), so it goes in wild.
        // On the client this is the server's copy arriving, which is left as it is.
        @Override
        public void putStack(ItemStack stack) {
            if (box.getWorld() != null && !box.getWorld().isRemote) {
                WildEggs.taint(stack);
            }
            super.putStack(stack);
        }
    }
}
