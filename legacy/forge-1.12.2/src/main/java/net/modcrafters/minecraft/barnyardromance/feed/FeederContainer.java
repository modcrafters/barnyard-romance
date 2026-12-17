package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.IContainerListener;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

// A feeding block's window, as the newer versions' FeederMenu: one chest row of food, a line saying how long it lasts,
// then the player's inventory. It is laid out like a one-row chest with a strip added under the row for that line. The
// days of food and the herd's size go to the client as window properties.
public class FeederContainer extends Container {
    public static final int ROW_Y = 18;
    public static final int LINE_Y = ROW_Y + 21;
    // The strip added under the row.
    public static final int EXTRA = 12;
    public static final int INVENTORY_Y = ROW_Y + 18 + 13 + EXTRA;
    public static final int WIDTH = 176;
    public static final int HEIGHT = 114 + 18 + EXTRA;
    private final FeederTile feeder;
    private final int[] sent = {-1, -1};

    public FeederContainer(InventoryPlayer inventory, FeederTile feeder) {
        this.feeder = feeder;
        for (int slot = 0; slot < FeederTile.SLOTS; slot++) {
            addSlotToContainer(new FoodSlot(feeder, slot, 8 + slot * 18, ROW_Y));
        }
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlotToContainer(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlotToContainer(new Slot(inventory, column, 8 + column * 18, INVENTORY_Y + 58));
        }
    }

    public int days() {
        return feeder.getField(FeederTile.DAYS);
    }

    public int animals() {
        return feeder.getField(FeederTile.ANIMALS);
    }

    // Every item in the food slots.
    public int food() {
        int food = 0;
        for (int slot = 0; slot < FeederTile.SLOTS; slot++) {
            food += inventorySlots.get(slot).getStack().getCount();
        }
        return food;
    }

    @Override
    public void addListener(IContainerListener listener) {
        super.addListener(listener);
        listener.sendAllWindowProperties(this, feeder);
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        for (int id = 0; id < sent.length; id++) {
            int value = feeder.getField(id);
            if (value != sent[id]) {
                for (IContainerListener listener : listeners) {
                    listener.sendWindowProperty(this, id, value);
                }
                sent[id] = value;
            }
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void updateProgressBar(int id, int data) {
        feeder.setField(id, data);
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return feeder.isUsableByPlayer(player);
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack moved = stack.copy();
        int food = FeederTile.SLOTS;
        if (index < food) {
            if (!mergeItemStack(stack, food, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!feeder.isItemValidForSlot(0, stack) || !mergeItemStack(stack, 0, food, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return moved;
    }

    // A food slot takes what the block takes.
    static class FoodSlot extends Slot {
        FoodSlot(IInventory feeder, int slot, int x, int y) {
            super(feeder, slot, x, y);
        }

        @Override
        public boolean isItemValid(ItemStack stack) {
            return inventory.isItemValidForSlot(getSlotIndex(), stack);
        }
    }
}
