package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.jspecify.annotations.Nullable;

// A fertilized egg's data in its stack's NBT, under barnyard_romance: "egg" for a box egg (EggData), "wild" for a wild
// one (WildEgg). The newer versions keep these as item components.
public final class EggStacks {
    private static final String EGG = "egg";
    private static final String WILD = "wild";

    private EggStacks() {
    }

    public static boolean isFertilized(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() == EggsContent.FERTILIZED_EGG;
    }

    public static @Nullable EggData data(ItemStack stack) {
        NBTTagCompound mod = mod(stack);
        return mod != null && mod.hasKey(EGG, 10) ? EggData.read(mod.getCompoundTag(EGG)) : null;
    }

    public static @Nullable WildEgg wild(ItemStack stack) {
        NBTTagCompound mod = mod(stack);
        return mod != null && mod.hasKey(WILD, 10) ? WildEgg.read(mod.getCompoundTag(WILD)) : null;
    }

    public static void setData(ItemStack stack, EggData data) {
        NBTTagCompound mod = stack.getOrCreateSubCompound(Constants.MOD_ID);
        mod.removeTag(WILD);
        mod.setTag(EGG, data.write());
    }

    public static void setWild(ItemStack stack, WildEgg wild) {
        NBTTagCompound mod = stack.getOrCreateSubCompound(Constants.MOD_ID);
        mod.removeTag(EGG);
        mod.setTag(WILD, wild.write());
    }

    private static @Nullable NBTTagCompound mod(ItemStack stack) {
        return isFertilized(stack) ? stack.getSubCompound(Constants.MOD_ID) : null;
    }
}
