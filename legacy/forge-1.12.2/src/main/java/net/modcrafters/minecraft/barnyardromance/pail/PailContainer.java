package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryBasic;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumHand;
import net.minecraft.util.SoundCategory;
import org.jspecify.annotations.Nullable;

import java.util.Optional;

// The pail window: one slot that pours between the pail in the player's hand and a fluid container, a Pour out
// button, then the player's inventory and hotbar. The pail isn't copied into the window: the container reads and writes
// the stack in the hand, so the window closes as soon as that stack leaves the hand.
public class PailContainer extends Container {
    public static final int BUCKET_SLOT = 0;
    // The Pour out button's id, sent as an enchanting table's button is.
    public static final int POUR_OUT = 0;

    private final EntityPlayer player;
    private final EnumHand hand;
    private final InventoryBasic bucket = new InventoryBasic("pail", false, 1);
    // The very stack the window opened on, on the server. The client's copy has none and reads the hand, which the
    // server keeps in step.
    private final @Nullable ItemStack opened;

    public PailContainer(EntityPlayer player, EnumHand hand) {
        this.player = player;
        this.hand = hand;
        this.opened = player.world.isRemote ? null : player.getHeldItem(hand);
        addSlotToContainer(new PailSlot(this, bucket, 0, PailLayout.SLOT_X, PailLayout.SLOT_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlotToContainer(new Slot(player.inventory, column + row * 9 + 9, 8 + column * 18, PailLayout.INVENTORY_Y + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlotToContainer(new Slot(player.inventory, column, 8 + column * 18, PailLayout.INVENTORY_Y + 58));
        }
    }

    public EnumHand hand() {
        return hand;
    }

    boolean isServer() {
        return !player.world.isRemote;
    }

    // The pail the window works on, or EMPTY once the one it opened on has left the hand.
    public ItemStack pail() {
        ItemStack held = player.getHeldItem(hand);
        return opened == null || held == opened ? held : ItemStack.EMPTY;
    }

    // Picking the pail up with the cursor leaves the same stack object in the hand with nothing in it, so an empty
    // stack counts as gone too.
    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return opened == null || (player.getHeldItem(hand) == opened && !opened.isEmpty());
    }

    // Whether one of this container would pour with the pail. The pail itself never goes in: it would pour into a copy
    // of itself, and taking it out of the hand closes the window.
    boolean trades(ItemStack stack) {
        ItemStack pail = pail();
        return stack != pail && PailPouring.pour(stack, pail).isPresent();
    }

    // Pours between a container put in the slot and the pail. In creative the pail still changes, but the container
    // comes back as it went in. Anything that doesn't pour comes back as it was. The pail changes in place, so it stays
    // the stack in the hand.
    ItemStack trade(ItemStack stack) {
        if (stack.getCount() != 1) {
            return stack;
        }
        Optional<PailPouring.Poured> poured = PailPouring.pour(stack, pail());
        if (!poured.isPresent()) {
            return stack;
        }
        PailItem.setContents(pail(), poured.get().pail());
        return player.capabilities.isCreativeMode ? stack : poured.get().container();
    }

    // Pour out: the pail is emptied on the spot, whatever it holds, even a fluid nothing accepts any more.
    @Override
    public boolean enchantItem(EntityPlayer player, int id) {
        ItemStack pail = pail();
        if (id != POUR_OUT || PailItem.contents(pail).isEmpty()) {
            return false;
        }
        PailItem.setContents(pail, PailContents.EMPTY);
        if (!player.world.isRemote) {
            player.world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ITEM_BUCKET_EMPTY, SoundCategory.PLAYERS, 1.0F, 1.0F);
        }
        return true;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int index) {
        Slot slot = inventorySlots.get(index);
        if (slot == null || !slot.getHasStack()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getStack();
        ItemStack moved = stack.copy();
        if (index == BUCKET_SLOT) {
            if (!mergeItemStack(stack, BUCKET_SLOT + 1, inventorySlots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (inventorySlots.get(BUCKET_SLOT).getHasStack() || !mergeItemStack(stack, BUCKET_SLOT, BUCKET_SLOT + 1, false)) {
            // 1.12.2's merge would stack more onto a bucket the slot already holds, past its limit of one.
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.putStack(ItemStack.EMPTY);
        } else {
            slot.onSlotChanged();
        }
        return moved;
    }

    // The container in the slot goes back to the player, or on the ground. The server does this; the client's copy
    // hears about it from the server.
    @Override
    public void onContainerClosed(EntityPlayer player) {
        super.onContainerClosed(player);
        if (!player.world.isRemote) {
            clearContainer(player, player.world, bucket);
        }
    }
}
