package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.item.Item;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.food.SuperfoodItem;
import net.modcrafters.minecraft.hearthlib.compat.SeasonMods;
import net.modcrafters.minecraft.hearthlib.warmth.LightWarmth;
import net.modcrafters.minecraft.hearthlib.warmth.Warmth;

// The Warming Tonic, registered in Forge's registry event, and where the seasons and the warmth come from.
public final class SeasonContent {
    public static Item WARMING_TONIC;

    private SeasonContent() {
    }

    public static void preInit() {
        SeasonSlices.register();
        SeasonMods.install();
        // Near a light is warm, as bright as the config says.
        Warmth.install(new LightWarmth(() -> BarnyardConfig.current().seasons().warmLight()));
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        WARMING_TONIC = new SuperfoodItem("warming_tonic");
        event.getRegistry().register(WARMING_TONIC);
    }
}
