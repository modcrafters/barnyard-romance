package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.common.capabilities.ICapabilityProvider;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.barnyardromance.BarnyardRomanceForge;
import net.modcrafters.minecraft.barnyardromance.GuiIds;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import org.jspecify.annotations.Nullable;

import java.util.List;

// A pail: stacks to one, holds one fluid up to its capacity in millilitres, and shows how full it is as its bar. Used
// where no animal takes it, it opens its window (PailContainer).
public class PailItem extends Item {
    private static final String CONTENTS = "Fluid";

    private final int capacity;

    public PailItem(String id, int capacity) {
        this.capacity = capacity;
        setMaxStackSize(1);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, id);
        setUnlocalizedName(Constants.MOD_ID + "." + id);
    }

    public int capacity() {
        return capacity;
    }

    // EMPTY when the pail has no tag, so a new pail needs no setup.
    public static PailContents contents(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        return tag == null ? PailContents.EMPTY : PailContents.read(tag.getCompoundTag(CONTENTS));
    }

    // An empty pail carries no tag, so it stacks and compares like a new one.
    public static void setContents(ItemStack stack, PailContents contents) {
        NBTTagCompound tag = stack.getTagCompound();
        if (contents.isEmpty()) {
            if (tag != null) {
                tag.removeTag(CONTENTS);
                if (tag.hasNoTags()) {
                    stack.setTagCompound(null);
                }
            }
            return;
        }
        if (tag == null) {
            tag = new NBTTagCompound();
            stack.setTagCompound(tag);
        }
        tag.setTag(CONTENTS, contents.write());
    }

    // A metal pail from a barnyard_romance:pail_shaped recipe is named after its material ("Lead Pail"). A name given
    // in an anvil still comes first, and clearing it brings this one back.
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        ResourceLocation material = MetalPail.material(stack);
        return material == null ? super.getItemStackDisplayName(stack) : MetalPail.name(material);
    }

    @Override
    public ICapabilityProvider initCapabilities(ItemStack stack, @Nullable NBTTagCompound nbt) {
        return new PailFluidHandler(stack);
    }

    @Override
    public boolean showDurabilityBar(ItemStack stack) {
        return !contents(stack).isEmpty();
    }

    // 1.12.2 draws the bar 13 * (1 - this) pixels wide.
    @Override
    public double getDurabilityForDisplay(ItemStack stack) {
        return 1.0 - (double) PailRules.barWidth(contents(stack).amount(), capacity) / PailRules.BAR_WIDTH;
    }

    @Override
    public int getRGBDurabilityForDisplay(ItemStack stack) {
        String fluid = contents(stack).fluid();
        return fluid == null ? 0xFFFFFF : PailFluids.colour(fluid);
    }

    // Milking runs before this, so an animal that takes the pail never gets here; a baby, a pig or the sky does.
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        if (!world.isRemote) {
            player.openGui(BarnyardRomanceForge.instance, GuiIds.PAIL, world, hand.ordinal(), 0, 0);
        }
        return new ActionResult<>(EnumActionResult.SUCCESS, player.getHeldItem(hand));
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(TextFormatting.GRAY + contentsLine(stack));
    }

    // "Sheep Milk 1500 / 5000 ml" or "Empty (5000 ml)", for the tooltip and the pail's window.
    @SideOnly(Side.CLIENT)
    public String contentsLine(ItemStack stack) {
        PailContents contents = contents(stack);
        String fluid = contents.fluid();
        return fluid == null
                ? I18n.format("item.barnyard_romance.pail.empty", capacity)
                : I18n.format("item.barnyard_romance.pail.contents", PailFluids.name(fluid).getFormattedText(), contents.amount(), capacity);
    }
}
