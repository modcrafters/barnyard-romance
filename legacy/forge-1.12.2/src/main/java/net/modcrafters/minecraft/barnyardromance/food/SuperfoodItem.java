package net.modcrafters.minecraft.barnyardromance.food;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.item.EnumRarity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// A superfood: uncommon, with the newer versions' lore lines, who it's for (.use) and what it does (.effect), in their
// purple italics. What it does when fed comes from its food file, as on the newer versions.
public class SuperfoodItem extends Item {
    private final List<String> loreKeys;

    public SuperfoodItem(String id) {
        this(id, true);
    }

    // A superfood whose effect line depends on the config writes it itself.
    public SuperfoodItem(String id, boolean effectLine) {
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, id);
        setUnlocalizedName(Constants.MOD_ID + "." + id);
        String key = "item." + Constants.MOD_ID + "." + id;
        List<String> keys = new ArrayList<>();
        keys.add(key + ".use");
        if (effectLine) {
            keys.add(key + ".effect");
        }
        loreKeys = Collections.unmodifiableList(keys);
    }

    public List<String> loreKeys() {
        return loreKeys;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        return EnumRarity.UNCOMMON;
    }

    @Override
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        for (String key : loreKeys) {
            tooltip.add(TextFormatting.DARK_PURPLE + "" + TextFormatting.ITALIC + I18n.format(key));
        }
    }
}
