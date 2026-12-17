package net.modcrafters.minecraft.barnyardromance.vigour;

import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.food.SuperfoodItem;

// Stud Mash, registered in Forge's registry event.
public final class VigourContent {
    public static Item STUD_MASH;

    private VigourContent() {
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        STUD_MASH = new SuperfoodItem("stud_mash");
        event.getRegistry().register(STUD_MASH);
    }
}
