package net.modcrafters.minecraft.barnyardromance.milk;

import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.food.SuperfoodItem;
import net.modcrafters.minecraft.hearthlib.text.TextComponents;
import org.jspecify.annotations.Nullable;

import java.util.List;

// Dairy Mash says how long the milk it starts lasts, from the config (milkKeepsFlowingTicks), in the lore's style,
// before its "Feed to a dry female" line, as on the newer versions.
public class DairyMashItem extends SuperfoodItem {
    public DairyMashItem() {
        super("dairy_mash", false);
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        tooltip.add(TextFormatting.DARK_PURPLE + "" + TextFormatting.ITALIC
                + TextComponents.of(MilkRules.dairyMashEffect(BarnyardConfig.current().tuning().milkKeepsFlowingTicks())).getFormattedText());
        super.addInformation(stack, world, tooltip, flag);
    }
}
