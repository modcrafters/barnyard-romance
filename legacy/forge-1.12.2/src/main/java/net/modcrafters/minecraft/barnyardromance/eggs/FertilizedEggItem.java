package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.SoundEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.stats.StatList;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.SoundCategory;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeClasses;
import net.modcrafters.minecraft.barnyardromance.core.animal.SizeRanges;
import net.modcrafters.minecraft.barnyardromance.core.config.SizeSettings;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import net.modcrafters.minecraft.hearthlib.text.Text;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// An egg laid in a nesting box while a fed rooster was near, as on the newer versions. While it stays in the box it
// remembers both parents for the chick (EggData), so it never stacks. Taken out it goes wild (WildEggs): it forgets them
// and stacks with other wild eggs of its kind. Thrown, either sometimes hatches into a poor chick (ThrownEggs).
public class FertilizedEggItem extends Item {
    public FertilizedEggItem() {
        setMaxStackSize(WildEggs.STACK);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, "fertilized_egg");
        setUnlocalizedName(Constants.MOD_ID + ".fertilized_egg");
    }

    public static ItemStack create(EggData data) {
        ItemStack stack = new ItemStack(EggsContent.FERTILIZED_EGG);
        EggStacks.setData(stack, data);
        return stack;
    }

    // A box egg is one of a kind; wild eggs stack.
    @Override
    public int getItemStackLimit(ItemStack stack) {
        return EggStacks.data(stack) != null ? 1 : WildEggs.STACK;
    }

    @Override
    @SuppressWarnings("deprecation")
    public String getItemStackDisplayName(ItemStack stack) {
        return net.minecraft.util.text.translation.I18n.translateToLocal(WildEggs.wild(stack)
                ? "item.barnyard_romance.fertilized_egg.wild" : "item.barnyard_romance.fertilized_egg.name");
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack held = player.getHeldItem(hand);
        ItemStack thrown = held.copy();
        thrown.setCount(1);
        if (!player.capabilities.isCreativeMode) {
            held.shrink(1);
        }
        world.playSound(null, player.posX, player.posY, player.posZ, SoundEvents.ENTITY_EGG_THROW, SoundCategory.PLAYERS,
                0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        if (!world.isRemote) {
            ThrownFertilizedEgg egg = new ThrownFertilizedEgg(world, player, thrown);
            egg.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, 1.5F, 1.0F);
            world.spawnEntity(egg);
        }
        player.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, held);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        for (Text line : lines(stack)) {
            tooltip.add(TextFormatting.GRAY + TextComponents.of(line).getFormattedText());
        }
    }

    // Whose egg it is, then for a box egg its time, its parents and what taking it out does; for a wild egg its time
    // while in a box and that its parents are unknown.
    public static List<Text> lines(ItemStack stack) {
        EggData data = EggStacks.data(stack);
        WildEgg wild = EggStacks.wild(stack);
        List<Text> lines = new ArrayList<>();
        if (data == null && wild == null) {
            return lines;
        }
        String speciesId = data != null ? data.species() : wild.species();
        String name = EntityList.getTranslationName(new ResourceLocation(speciesId));
        if (name != null) {
            lines.add(Text.of("item.barnyard_romance.fertilized_egg.species", Text.of("entity." + name + ".name")));
        }
        if (data != null) {
            SizeSettings size = SizeRanges.orCurrent(data.sizeRange(), data.species());
            lines.add(Text.of("item.barnyard_romance.fertilized_egg.time", Growth.clock(data.remainingTicks())));
            lines.add(Text.of("item.barnyard_romance.fertilized_egg.parents",
                    SizeClasses.of(Sex.FEMALE, data.motherScale(), size).name(),
                    SizeClasses.of(Sex.MALE, data.fatherScale(), size).name()));
            lines.add(Text.of("item.barnyard_romance.fertilized_egg.taking_out"));
            return lines;
        }
        WildEggs.remainingTicks(stack).ifPresent(ticks -> lines.add(Text.of("item.barnyard_romance.fertilized_egg.time", Growth.clock(ticks))));
        lines.add(Text.of("item.barnyard_romance.fertilized_egg.parents_unknown"));
        return lines;
    }
}
