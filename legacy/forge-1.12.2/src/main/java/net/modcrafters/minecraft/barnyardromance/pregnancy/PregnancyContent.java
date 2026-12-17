package net.modcrafters.minecraft.barnyardromance.pregnancy;

import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.food.SuperfoodItem;

// The pregnancy slice's superfoods, Breeder's Mash and Golden Bran, registered in Forge's registry event.
public final class PregnancyContent {
    public static Item BREEDERS_MASH;
    public static Item GOLDEN_BRAN;

    private PregnancyContent() {
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        BREEDERS_MASH = new SuperfoodItem("breeders_mash");
        GOLDEN_BRAN = new SuperfoodItem("golden_bran");
        event.getRegistry().registerAll(BREEDERS_MASH, GOLDEN_BRAN);
    }
}
