package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

// The pail window's slot. It takes one fluid container that pours with the pail and pours it the moment it goes in,
// however it goes in: a click, a shift-click, a drag or a hotbar key all end in putStack. Only the server pours; the
// client's copy shows what the server sends back.
public class PailSlot extends Slot {
    private final PailContainer container;

    PailSlot(PailContainer container, IInventory inventory, int index, int x, int y) {
        super(inventory, index, x, y);
        this.container = container;
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return container.trades(stack);
    }

    // One at a time, so a stack of empty containers moves in one by one and the rest stay with the player.
    @Override
    public int getSlotStackLimit() {
        return 1;
    }

    @Override
    public void putStack(ItemStack stack) {
        super.putStack(container.isServer() ? container.trade(stack) : stack);
    }
}
