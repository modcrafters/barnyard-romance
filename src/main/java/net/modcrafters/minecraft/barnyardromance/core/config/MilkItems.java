package net.modcrafters.minecraft.barnyardromance.core.config;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

import java.util.Set;

// Which held items the config's milk lists name. The lists themselves are plain ids (MilkEntry, in core); this is where
// an id or a #tag meets a real item.
public final class MilkItems {
    private MilkItems() {
    }

    // Whether the held item milks some species: milkingItems names its id, or a #tag it's in.
    public static boolean isMilkingItem(BarnyardConfig config, ItemStack held) {
        if (held.isEmpty()) {
            return false;
        }
        Set<String> items = config.milkingItems();
        if (items.contains(BuiltInRegistries.ITEM.getKey(held.getItem()).toString())) {
            return true;
        }
        for (String item : items) {
            if (inTag(item, held)) {
                return true;
            }
        }
        return false;
    }

    // Whether the entry's bucket is # and an item tag the held item is in.
    public static boolean namesTagOf(MilkEntry entry, ItemStack held) {
        return inTag(entry.bucket(), held);
    }

    // Whether this milk list bucket is # and an item tag the held item is in. A tag id that doesn't parse holds nothing.
    static boolean inTag(String bucket, ItemStack held) {
        if (!bucket.startsWith(MilkEntry.TAG_PREFIX)) {
            return false;
        }
        Identifier id = Identifier.tryParse(bucket.substring(MilkEntry.TAG_PREFIX.length()));
        return id != null && held.is(TagKey.create(Registries.ITEM, id));
    }
}
