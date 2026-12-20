package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.client.resources.I18n;
import net.minecraft.client.util.ITooltipFlag;
import net.minecraft.entity.EntityList;
import net.minecraft.item.ItemBlock;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextFormatting;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

// A feeding block's item, whose tooltip names the animals it feeds, as the newer versions' FeederTooltip: "Feeds: Cow,
// Sheep, …", a few to a line so a long list stays narrow. Only animals 1.12.2 has are named. Species turned off in the
// config still show: a client can't see a server's config.
public class FeederBlockItem extends ItemBlock {
    public static final String KEY = "item.barnyard_romance.feeding_block.feeds";
    static final int NAMES_PER_LINE = 4;
    private final FeederKind kind;

    public FeederBlockItem(FeederBlock block) {
        super(block);
        this.kind = block.kind();
        setRegistryName(block.getRegistryName());
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void addInformation(ItemStack stack, @Nullable World world, List<String> tooltip, ITooltipFlag flag) {
        List<String> names = new ArrayList<>();
        for (String key : nameKeys(kind)) {
            names.add(I18n.format(key));
        }
        List<String> lines = lines(names);
        if (!lines.isEmpty()) {
            lines.set(0, I18n.format(KEY, lines.get(0)));
        }
        for (String line : lines) {
            tooltip.add(TextFormatting.GRAY + line);
        }
    }

    public FeederKind kind() {
        return kind;
    }

    // The name keys of the animals in the block's group, in the group's order: only those registered, so another mod's
    // animals show only while it's installed.
    public static List<String> nameKeys(FeederKind kind) {
        List<String> keys = new ArrayList<>();
        for (String id : FeederGroups.species(kind)) {
            ResourceLocation name = new ResourceLocation(id);
            String translation = EntityList.getClass(name) == null ? null : EntityList.getTranslationName(name);
            if (translation != null) {
                keys.add("entity." + translation + ".name");
            }
        }
        return keys;
    }

    // The names, NAMES_PER_LINE to a line. Every line but the last ends with a comma, as the list runs on to the next.
    static List<String> lines(List<String> names) {
        List<String> lines = new ArrayList<>();
        for (int from = 0; from < names.size(); from += NAMES_PER_LINE) {
            int to = Math.min(from + NAMES_PER_LINE, names.size());
            StringBuilder row = new StringBuilder();
            for (int i = from; i < to; i++) {
                if (i > from) {
                    row.append(", ");
                }
                row.append(names.get(i));
            }
            if (to < names.size()) {
                row.append(",");
            }
            lines.add(row.toString());
        }
        return lines;
    }
}
