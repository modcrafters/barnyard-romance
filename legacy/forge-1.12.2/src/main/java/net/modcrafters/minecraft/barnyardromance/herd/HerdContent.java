package net.modcrafters.minecraft.barnyardromance.herd;

import net.minecraft.item.Item;
import net.minecraft.item.crafting.IRecipe;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

// The herd slice's items and the copy recipe, made and registered in Forge's registry events.
public final class HerdContent {
    public static Item HERD_BOOK;
    public static Item HERD_STICK;

    private HerdContent() {
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        HERD_BOOK = new HerdBookItem();
        HERD_STICK = new HerdStick();
        event.getRegistry().registerAll(HERD_BOOK, HERD_STICK);
    }

    @SubscribeEvent
    public static void recipes(RegistryEvent.Register<IRecipe> event) {
        event.getRegistry().register(new HerdBookCopyRecipe());
    }
}
