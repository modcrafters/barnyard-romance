package net.modcrafters.minecraft.barnyardromance.milk;

import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.oredict.OreDictionary;

// Milk's items: Dairy Mash, and the milk sheep give, registered in Forge's registry event. The sheep milk bucket is
// listAllmilk in the ore dictionary, as Pam's HarvestCraft names milk, so recipes taking any milk take it.
public final class MilkContent {
    public static Item DAIRY_MASH;
    public static Item SHEEP_MILK_BUCKET;

    private MilkContent() {
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        DAIRY_MASH = new DairyMashItem();
        SHEEP_MILK_BUCKET = new SheepMilkBucketItem();
        event.getRegistry().registerAll(DAIRY_MASH, SHEEP_MILK_BUCKET);
        OreDictionary.registerOre("listAllmilk", SHEEP_MILK_BUCKET);
    }
}
