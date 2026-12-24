package net.modcrafters.minecraft.barnyardromance.eggs;

import net.minecraft.world.item.ItemStack;
//? if >=1.20.5 {
import com.mojang.serialization.Codec;
//?} else
//import net.minecraft.util.ExtraCodecs;
import net.modcrafters.minecraft.barnyardromance.core.AnimalPhase;
import net.modcrafters.minecraft.barnyardromance.core.Feature;
import net.modcrafters.minecraft.barnyardromance.core.FeatureRegistrar;
import net.modcrafters.minecraft.hearthlib.data.AttachmentKey;
import net.modcrafters.minecraft.barnyardromance.eggs.api.EggsApi;
import net.modcrafters.minecraft.barnyardromance.eggs.api.Laying;

import java.util.List;

public final class EggsFeature implements Feature {
    // A hen's eggs for the day: when each is due and how many she has laid.
    public static final AttachmentKey<Laying> LAYING = new AttachmentKey<>("laying", Laying.CODEC, Laying.STREAM_CODEC,
            () -> Laying.NONE);
    // The eggs a hen is taking to a nesting box, saved so she still has them if she unloads on her way. Only the server
    // needs them. Item stacks can't be touched before the game is up, so their codec waits for its first use.
    public static final AttachmentKey<List<ItemStack>> CARRIED = new AttachmentKey<>("carried_eggs",
            //? if >=1.20.5 {
            Codec.lazyInitialized(() -> ItemStack.CODEC)
            //?} else
            //ExtraCodecs.lazyInitializedCodec(() -> ItemStack.CODEC)
                    .listOf().fieldOf("eggs").codec(), null, List::of);

    @Override
    public String name() {
        return "eggs";
    }

    @Override
    public void register(FeatureRegistrar registrar) {
        registrar.provide(EggsApi.class, new EggsApiImpl());
        registrar.attachment(LAYING);
        registrar.attachment(CARRIED);
        registrar.hook(AnimalPhase.SERVER_AI_STEP, "eggs.laying", EggLaying::serverTick);
        // Lambdas, so the holders (and the blocks and items in them) load only once the registries are open.
        registrar.content(sink -> {
            EggsComponents.register(sink);
            EggsItems.register(sink);
            EggsBlocks.register(sink);
        });
    }
}
