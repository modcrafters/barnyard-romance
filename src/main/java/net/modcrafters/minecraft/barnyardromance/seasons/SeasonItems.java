package net.modcrafters.minecraft.barnyardromance.seasons;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardRegistrations;
import net.modcrafters.minecraft.barnyardromance.core.registry.ItemProperties;

// The Warming Tonic. The item is made when this class loads, which is while the registries are open (see register).
public final class SeasonItems {
    public static final ResourceKey<Item> WARMING_TONIC_ID = ResourceKey.create(
            Registries.ITEM,
            Identifier.fromNamespaceAndPath(Constants.MOD_ID, "warming_tonic")
    );
    public static final Item WARMING_TONIC = new Item(ItemProperties.superfood(WARMING_TONIC_ID));

    private SeasonItems() {
    }

    static void register(BarnyardRegistrations.Sink sink) {
        sink.register(Registries.ITEM, WARMING_TONIC_ID.identifier(), () -> WARMING_TONIC);
        sink.register(Registries.RECIPE_SERIALIZER, BottledRecipe.ID, () -> BottledRecipe.SERIALIZER);
    }
}
