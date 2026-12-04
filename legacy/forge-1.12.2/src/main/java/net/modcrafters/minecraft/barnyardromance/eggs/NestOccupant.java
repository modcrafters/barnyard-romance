package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.Constants.NBT;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

// A hen sitting in a nesting box, as on the newer versions: her whole saved self (like a bee in a hive), the eggs she'll
// leave, the game time she comes out and the nest she has.
public final class NestOccupant {
    private final NBTTagCompound hen;
    private final List<ItemStack> eggs;
    private final long exitAt;
    private final int slot;
    private final UUID id;

    public NestOccupant(NBTTagCompound hen, List<ItemStack> eggs, long exitAt, int slot, UUID id) {
        this.hen = hen;
        this.eggs = Collections.unmodifiableList(new ArrayList<>(eggs));
        this.exitAt = exitAt;
        this.slot = slot;
        this.id = id;
    }

    public NBTTagCompound hen() {
        return hen;
    }

    public List<ItemStack> eggs() {
        return eggs;
    }

    public long exitAt() {
        return exitAt;
    }

    public int slot() {
        return slot;
    }

    public UUID id() {
        return id;
    }

    public NestOccupant withExitAt(long tick) {
        return new NestOccupant(hen, eggs, tick, slot, id);
    }

    public NBTTagCompound write() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("hen", hen);
        NBTTagList list = new NBTTagList();
        for (ItemStack egg : eggs) {
            list.appendTag(egg.writeToNBT(new NBTTagCompound()));
        }
        tag.setTag("eggs", list);
        tag.setLong("exitAt", exitAt);
        tag.setInteger("slot", slot);
        tag.setUniqueId("id", id);
        return tag;
    }

    public static @Nullable NestOccupant read(NBTTagCompound tag) {
        if (!tag.hasKey("hen", NBT.TAG_COMPOUND) || !tag.hasUniqueId("id")) {
            return null;
        }
        List<ItemStack> eggs = new ArrayList<>();
        NBTTagList list = tag.getTagList("eggs", NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            ItemStack egg = new ItemStack(list.getCompoundTagAt(i));
            if (!egg.isEmpty()) {
                eggs.add(egg);
            }
        }
        return new NestOccupant(tag.getCompoundTag("hen"), eggs, tag.getLong("exitAt"), tag.getInteger("slot"), tag.getUniqueId("id"));
    }
}
