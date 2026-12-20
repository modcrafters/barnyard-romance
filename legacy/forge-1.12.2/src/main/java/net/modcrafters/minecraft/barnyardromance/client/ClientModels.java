package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.renderer.block.model.ModelResourceLocation;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ColorHandlerEvent;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.TextureStitchEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsContent;
import net.modcrafters.minecraft.barnyardromance.feed.FeedContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.milk.MilkContent;
import net.modcrafters.minecraft.barnyardromance.pail.MetalPail;
import net.modcrafters.minecraft.barnyardromance.pail.MilkFluids;
import net.modcrafters.minecraft.barnyardromance.pail.PailContent;
import net.modcrafters.minecraft.barnyardromance.pail.PailTints;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyContent;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonContent;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourContent;

// The items' models: the newer versions' item model files, which 1.12.2 finds under models/item by name.
public final class ClientModels {
    private ClientModels() {
    }

    @SubscribeEvent
    public static void models(ModelRegistryEvent event) {
        inventory(EggsContent.FERTILIZED_EGG);
        inventory(EggsContent.NESTING_BOX_ITEM);
        inventory(HerdContent.HERD_BOOK);
        inventory(HerdContent.HERD_STICK);
        for (Item item : FeedContent.ITEMS.values()) {
            inventory(item);
        }
        inventory(PregnancyContent.BREEDERS_MASH);
        inventory(PregnancyContent.GOLDEN_BRAN);
        inventory(MilkContent.DAIRY_MASH);
        inventory(VigourContent.STUD_MASH);
        inventory(SeasonContent.WARMING_TONIC);
        inventory(MilkContent.SHEEP_MILK_BUCKET);
        inventory(PailContent.WOODEN_PAIL);
        inventory(PailContent.COPPER_PAIL);
        inventory(PailContent.IRON_PAIL);
    }

    // The metal pails' grey textures take their metal's tint on the first layer: the stack's own (MetalPail), or the
    // variant's.
    @SubscribeEvent
    public static void colours(ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler((stack, layer) -> layer == 0 ? MetalPail.tint(stack, PailTints.COPPER) : PailTints.NONE, PailContent.COPPER_PAIL);
        event.getItemColors().registerItemColorHandler((stack, layer) -> layer == 0 ? MetalPail.tint(stack, PailTints.IRON) : PailTints.NONE, PailContent.IRON_PAIL);
    }

    // Until the tonic has its own picture it's a vanilla potion bottle holding something honey-coloured.
    @SubscribeEvent
    public static void tonicColour(ColorHandlerEvent.Item event) {
        event.getItemColors().registerItemColorHandler((stack, layer) -> layer == 0 ? 0xE8961E : -1, SeasonContent.WARMING_TONIC);
    }

    // The milks have no block, so nothing else asks for their texture.
    @SubscribeEvent
    public static void sprites(TextureStitchEvent.Pre event) {
        event.getMap().registerSprite(MilkFluids.STILL_TEXTURE);
        event.getMap().registerSprite(MilkFluids.FLOW_TEXTURE);
    }

    private static void inventory(Item item) {
        ModelLoader.setCustomModelResourceLocation(item, 0, new ModelResourceLocation(item.getRegistryName(), "inventory"));
    }
}
