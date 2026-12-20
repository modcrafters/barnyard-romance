package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.block.Block;
import net.minecraft.item.Item;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.modcrafters.minecraft.barnyardromance.core.Constants;

import java.util.EnumMap;
import java.util.Map;

// The five feeding blocks and their items, made and registered in Forge's registry events. All five share one tile,
// barnyard_romance:feeding_block, as they share one block entity on the newer versions.
public final class FeedContent {
    public static final Map<FeederKind, FeederBlock> BLOCKS = new EnumMap<>(FeederKind.class);
    public static final Map<FeederKind, Item> ITEMS = new EnumMap<>(FeederKind.class);

    private FeedContent() {
    }

    @SubscribeEvent
    public static void blocks(RegistryEvent.Register<Block> event) {
        for (FeederKind kind : FeederKind.values()) {
            FeederBlock block = block(kind);
            BLOCKS.put(kind, block);
            event.getRegistry().register(block);
        }
        GameRegistry.registerTileEntity(FeederTile.class, new ResourceLocation(Constants.MOD_ID, "feeding_block"));
    }

    @SubscribeEvent
    public static void items(RegistryEvent.Register<Item> event) {
        for (FeederKind kind : FeederKind.values()) {
            Item item = new FeederBlockItem(BLOCKS.get(kind));
            ITEMS.put(kind, item);
            event.getRegistry().register(item);
        }
    }

    private static FeederBlock block(FeederKind kind) {
        switch (kind) {
            case MANGER:
                return new MangerBlock();
            case BIRD_FEEDER:
                return new BirdFeederBlock();
            default:
                return new FacingFeederBlock(kind);
        }
    }
}
