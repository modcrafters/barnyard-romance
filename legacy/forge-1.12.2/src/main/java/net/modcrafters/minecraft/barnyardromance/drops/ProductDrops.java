package net.modcrafters.minecraft.barnyardromance.drops;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.passive.EntitySheep;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.eventhandler.EventPriority;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.api.AgeStage;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.age.AgeController;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.animal.Species;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.Tracked;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonFactors;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// What a tracked animal drops, on death or from shearing, by its size, sex and age (core's SizedDrops), as on the newer
// versions. Deaths go through Forge's drops event, first of all its listeners, so what other mods add there isn't sized.
public final class ProductDrops {
    private static final String SIZED_DROPS = Constants.MOD_ID + ":sized_drops";

    private ProductDrops() {
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void dropped(LivingDropsEvent event) {
        if (!(event.getEntityLiving() instanceof EntityAnimal) || event.getEntityLiving().world.isRemote) {
            return;
        }
        EntityAnimal animal = (EntityAnimal) event.getEntityLiving();
        try {
            List<EntityItem> sized = new ArrayList<>();
            for (EntityItem drop : event.getDrops()) {
                resize(animal, drop, sized);
            }
            event.getDrops().clear();
            event.getDrops().addAll(sized);
        } catch (RuntimeException exception) {
            Constants.LOG.error("Failed to size a {}'s drops, leaving them to vanilla", Species.id(animal), exception);
        }
    }

    // One dropped stack at its new count, as several when it outgrows a stack and as none at zero.
    private static void resize(EntityAnimal animal, EntityItem drop, List<EntityItem> sized) {
        ItemStack stack = drop.getItem();
        int count = count(animal, stack, stack.getCount());
        if (count == stack.getCount()) {
            sized.add(drop);
            return;
        }
        for (int size : DropStacks.sizes(count, stack.getMaxStackSize())) {
            ItemStack part = stack.copy();
            part.setCount(size);
            EntityItem item = new EntityItem(drop.world, drop.posX, drop.posY, drop.posZ, part);
            item.setDefaultPickupDelay();
            sized.add(item);
        }
    }

    // A shearing's wool: vanilla's count by the sheep's size, then the season's share. Call once per shearing, as it also
    // remembers a spring one.
    public static int wool(EntitySheep sheep, int vanilla) {
        int sized = count(sheep, new ItemStack(Blocks.WOOL), vanilla);
        double factor = SeasonFactors.shearWool(sheep);
        return factor == 1.0 ? sized : Yield.round(sized * factor, sheep.getRNG().nextDouble());
    }

    // How many of a stack's item this animal drops where vanilla drops `vanilla`.
    public static int count(EntityAnimal animal, ItemStack stack, int vanilla) {
        Optional<AnimalTraits> tracked = Tracked.traits(animal);
        if (!tracked.isPresent() || stack.isEmpty()) {
            return vanilla;
        }
        AnimalTraits traits = tracked.get();
        return SizedDrops.count(BarnyardConfig.current(), Species.id(animal), traits.sex(), traits.scale(),
                AgeController.stage(animal, traits) == AgeStage.OLD, id(stack.getItem()), () -> FoodData.inTag(SIZED_DROPS, stack),
                vanilla, animal.getRNG()::nextDouble);
    }

    private static String id(Item item) {
        ResourceLocation name = item.getRegistryName();
        return name == null ? "" : name.toString();
    }
}
