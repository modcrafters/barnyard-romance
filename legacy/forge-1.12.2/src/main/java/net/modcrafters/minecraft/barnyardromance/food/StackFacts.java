package net.modcrafters.minecraft.barnyardromance.food;

import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.item.Item;
import net.minecraft.item.ItemFood;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.oredict.OreDictionary;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalInt;

// The held item as the food rules see it on 1.12.2: tags come from the tag table, by the item's id, metadata and ore
// dictionary names; an item's own id matches whatever its metadata.
final class StackFacts implements ItemFacts {
    private final EntityAnimal animal;
    private final ItemStack stack;
    private final TagTable tags;
    private List<String> oreNames;

    StackFacts(EntityAnimal animal, ItemStack stack, TagTable tags) {
        this.animal = animal;
        this.stack = stack;
        this.tags = tags;
    }

    static String id(Item item) {
        ResourceLocation name = item.getRegistryName();
        return name == null ? "" : name.toString();
    }

    @Override
    public boolean matches(ItemMatch match) {
        if (stack.isEmpty()) {
            return false;
        }
        String id = id(stack.getItem());
        return match.tag() ? tags.matches(match.id(), id, stack.getMetadata(), oreNames()) : match.id().equals(id);
    }

    private List<String> oreNames() {
        if (oreNames == null) {
            oreNames = new ArrayList<>();
            for (int ore : OreDictionary.getOreIDs(stack)) {
                oreNames.add(OreDictionary.getOreName(ore));
            }
        }
        return oreNames;
    }

    @Override
    public boolean vanillaFood() {
        return !stack.isEmpty() && animal.isBreedingItem(stack);
    }

    @Override
    public OptionalInt nutrition() {
        return stack.getItem() instanceof ItemFood ? OptionalInt.of(((ItemFood) stack.getItem()).getHealAmount(stack)) : OptionalInt.empty();
    }
}
