package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

// Use it on a familiar animal to add it to this book (HerdEvents); use it in the air to open it. A book with a herd
// shows a short mark of its id, which its copies share (HerdBookCopyRecipe). The id is in the stack's NBT.
public class HerdBookItem extends Item {
    private static final String TAG = Constants.MOD_ID;
    private static final String KEY = "herd_book";

    public HerdBookItem() {
        setMaxStackSize(1);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, "herd_book");
        setUnlocalizedName(Constants.MOD_ID + ".herd_book");
    }

    public static @Nullable UUID bookId(ItemStack stack) {
        if (stack.isEmpty() || !(stack.getItem() instanceof HerdBookItem) || !stack.hasTagCompound()) {
            return null;
        }
        NBTTagCompound tag = stack.getTagCompound().getCompoundTag(TAG);
        if (!tag.hasKey(KEY, 8)) {
            return null;
        }
        try {
            return UUID.fromString(tag.getString(KEY));
        } catch (IllegalArgumentException bad) {
            return null;
        }
    }

    public static void setBookId(ItemStack stack, UUID id) {
        if (!stack.hasTagCompound()) {
            stack.setTagCompound(new NBTTagCompound());
        }
        NBTTagCompound tag = stack.getTagCompound();
        NBTTagCompound mod = tag.getCompoundTag(TAG);
        mod.setString(KEY, id.toString());
        tag.setTag(TAG, mod);
    }

    public static String mark(UUID id) {
        return id.toString().substring(0, 6).toUpperCase(Locale.ROOT);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> lines, ITooltipFlag flag) {
        UUID id = bookId(stack);
        if (id != null) {
            lines.add(TextFormatting.GRAY + net.minecraft.client.resources.I18n.format("item.barnyard_romance.herd_book.herd", mark(id)));
        }
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (player instanceof EntityPlayerMP) {
            HerdBooks.show((EntityPlayerMP) player, stack, true, null);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, stack);
    }

    // A right click on an animal with the book: add it, or open the book at its page.
    public static void use(EntityPlayer player, EnumHand hand, EntityAnimal animal) {
        if (!(player instanceof EntityPlayerMP)) {
            return;
        }
        ItemStack held = player.getHeldItem(hand);
        switch (HerdBooks.register(held, animal)) {
            case ADDED:
                BarnyardAdvancements.registered(animal, player);
                player.sendStatusMessage(new TextComponentTranslation("message.barnyard_romance.herd_book.added", animal.getDisplayName()), true);
                HerdBooks.show((EntityPlayerMP) player, held, true, animal.getUniqueID());
                break;
            case ALREADY:
                HerdBooks.show((EntityPlayerMP) player, held, true, animal.getUniqueID());
                break;
            case NOT_FAMILIAR:
                player.sendStatusMessage(new TextComponentTranslation("message.barnyard_romance.herd_book.not_familiar", animal.getDisplayName()), true);
                break;
            default:
                player.sendStatusMessage(new TextComponentTranslation("message.barnyard_romance.herd_book.not_tracked", animal.getDisplayName()), true);
                break;
        }
    }
}
