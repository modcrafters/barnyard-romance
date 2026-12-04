package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.item.ItemBlock;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.EntityEntry;
import net.minecraftforge.fml.common.registry.EntityEntryBuilder;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.oredict.OreDictionary;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

// The egg slice's block, items, tile entity and thrown egg, made and registered in Forge's registry events.
public final class EggsContent {
    public static Block NESTING_BOX;
    public static Item NESTING_BOX_ITEM;
    public static Item FERTILIZED_EGG;

    private EggsContent() {
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> event) {
        NESTING_BOX = new NestingBoxBlock();
        event.getRegistry().register(NESTING_BOX);
        GameRegistry.registerTileEntity(NestingBoxTile.class, new ResourceLocation(Constants.MOD_ID, "nesting_box"));
    }

    // A fertilized egg is an egg in recipes, as the newer versions tag it, under the ore names vanilla's and Pam's eggs
    // use.
    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        FERTILIZED_EGG = new FertilizedEggItem();
        NESTING_BOX_ITEM = new ItemBlock(NESTING_BOX).setRegistryName(NESTING_BOX.getRegistryName());
        event.getRegistry().registerAll(FERTILIZED_EGG, NESTING_BOX_ITEM);
        OreDictionary.registerOre("egg", FERTILIZED_EGG);
        OreDictionary.registerOre("listAllegg", FERTILIZED_EGG);
    }

    @SubscribeEvent
    public static void entities(RegistryEvent.Register<EntityEntry> event) {
        event.getRegistry().register(EntityEntryBuilder.create()
                .entity(ThrownFertilizedEgg.class)
                .id(new ResourceLocation(Constants.MOD_ID, "fertilized_egg"), 0)
                .name(Constants.MOD_ID + ".fertilized_egg")
                .tracker(64, 10, true)
                .build());
    }
}
