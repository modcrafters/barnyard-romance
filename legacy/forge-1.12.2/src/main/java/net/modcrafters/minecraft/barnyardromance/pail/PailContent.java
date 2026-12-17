package net.modcrafters.minecraft.barnyardromance.pail;

import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

// The three pails, registered in Forge's registry event. 1.12.2 has no copper of its own, so the Copper Pail's recipe
// takes ingotCopper from the ore dictionary: another mod's copper makes it, and without one it's still in the creative
// tab.
public final class PailContent {
    public static Item WOODEN_PAIL;
    public static Item COPPER_PAIL;
    public static Item IRON_PAIL;

    private PailContent() {
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        WOODEN_PAIL = new PailItem("wooden_pail", PailRules.WOODEN);
        COPPER_PAIL = new PailItem("copper_pail", PailRules.COPPER);
        IRON_PAIL = new PailItem("iron_pail", PailRules.IRON);
        event.getRegistry().registerAll(WOODEN_PAIL, COPPER_PAIL, IRON_PAIL);
    }
}
