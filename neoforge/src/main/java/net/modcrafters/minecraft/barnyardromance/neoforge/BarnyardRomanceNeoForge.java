package net.modcrafters.minecraft.barnyardromance.neoforge;

import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardRegistrations;
import net.modcrafters.minecraft.barnyardromance.BarnyardRomance;
import net.modcrafters.minecraft.barnyardromance.core.AnimalTicks;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.advancement.BarnyardAdvancements;
import net.modcrafters.minecraft.barnyardromance.command.BarnyardCommands;
import net.modcrafters.minecraft.barnyardromance.food.FoodReloadListeners;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBookPayloads;
//? if <1.21.6
//import net.modcrafters.minecraft.barnyardromance.client.HerdBookClient;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsBlocks;
import net.modcrafters.minecraft.barnyardromance.feed.FeedBlocks;
import net.modcrafters.minecraft.barnyardromance.neoforge.client.BarnyardRomanceNeoForgeClient;
import net.modcrafters.minecraft.barnyardromance.neoforge.data.NeoForgeAnimalData;
import net.modcrafters.minecraft.barnyardromance.neoforge.platform.NeoForgeBarnyardPlatform;
import net.minecraft.resources.Identifier;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.api.distmarker.Dist;
import net.modcrafters.minecraft.barnyardromance.api.neoforge.NeoForgeBridge;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
//? if >=1.21.2 {
import net.neoforged.neoforge.event.AddServerReloadListenersEvent;
//?} else
//import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.minecraft.core.Holder;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.modcrafters.minecraft.barnyardromance.neoforge.pail.MilkBucketFluidHandler;
import net.modcrafters.minecraft.barnyardromance.neoforge.pail.PailFluidHandler;
import net.modcrafters.minecraft.barnyardromance.pail.MilkFluids;
import net.modcrafters.minecraft.barnyardromance.pail.PailItems;
import java.util.List;
//? if >=1.21.9 {
import net.neoforged.neoforge.transfer.item.WorldlyContainerWrapper;
//?} else
//import net.neoforged.neoforge.items.wrapper.SidedInvWrapper;

@Mod(Constants.MOD_ID)
public class BarnyardRomanceNeoForge {
    public BarnyardRomanceNeoForge(IEventBus modBus) {
        // Installs the features first: the attachments and registry content come from them.
        BarnyardRomance.init();
        // The public API's events are NeoForge events too.
        NeoForgeBridge.register();
        NeoForgeAnimalData.register(modBus);
        SpeciesTrackedCondition.register(modBus);
        ConfigEnabledCondition.register(modBus);
        // Cow milk in pails is NeoForge's own milk fluid, which is off unless a mod asks for it.
        NeoForgeMod.enableMilkFluid();
        NeoForgeBarnyardPlatform.FLUID_TYPES.register(modBus);
        modBus.addListener(BarnyardRomanceNeoForge::registerContent);
        modBus.addListener(BarnyardRomanceNeoForge::addToCreativeTabs);
        modBus.addListener(BarnyardRomanceNeoForge::registerPayloads);
        modBus.addListener(BarnyardRomanceNeoForge::registerCapabilities);
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(BarnyardRomance::setup));
        //? if >=1.21.9 {
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
        //?} else
        //if (FMLEnvironment.dist == Dist.CLIENT) {
            BarnyardRomanceNeoForgeClient.register(modBus);
        }
        NeoForge.EVENT_BUS.addListener(BarnyardRomanceNeoForge::onEntityJoin);
        NeoForge.EVENT_BUS.addListener(BarnyardRomanceNeoForge::onEntityLeave);
        NeoForge.EVENT_BUS.addListener(BarnyardRomanceNeoForge::onServerTick);
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> BarnyardRomance.serverStopped());
        NeoForge.EVENT_BUS.addListener((PlayerEvent.PlayerLoggedInEvent event) -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                BarnyardAdvancements.loggedIn(player);
            }
        });
        NeoForge.EVENT_BUS.addListener(BarnyardRomanceNeoForge::onRegisterCommands);
        NeoForge.EVENT_BUS.addListener(BarnyardRomanceNeoForge::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> FoodData.tagsReloaded());
    }

    // Each RegisterEvent keeps the entries for its own registry.
    private static void registerContent(RegisterEvent event) {
        BarnyardRegistrations.registerAll(new BarnyardRegistrations.Sink() {
            @Override
            public <T> void register(ResourceKey<? extends Registry<T>> registry, Identifier id, Supplier<? extends T> value) {
                event.register(registry, id, value::get);
            }
        }, () -> BarnyardTab.titled(CreativeModeTab.builder())
                .displayItems((parameters, output) -> BarnyardTab.contents().forEach(output::accept))
                .build());
    }

    // Pipes from other mods reach the feeding blocks and nesting boxes through the item capability, which follows the
    // block's own rules for each side: food in and nothing out of a feeding block, only plain eggs out of a nesting box.
    // The wrappers let a caller with no side take items out, but that's still automation, so it counts as coming from
    // above.
    private static void registerCapabilities(RegisterCapabilitiesEvent event) {
        //? if >=1.21.9 {
        event.registerBlockEntity(Capabilities.Item.BLOCK, FeedBlocks.FEEDER_ENTITY,
                (feeder, side) -> new WorldlyContainerWrapper(feeder, side == null ? Direction.UP : side));
        event.registerBlockEntity(Capabilities.Item.BLOCK, EggsBlocks.NESTING_BOX_ENTITY,
                (box, side) -> new WorldlyContainerWrapper(box, side == null ? Direction.UP : side));
        //?} else {
        /*event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, FeedBlocks.FEEDER_ENTITY,
                (feeder, side) -> new SidedInvWrapper(feeder, side == null ? Direction.UP : side));
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, EggsBlocks.NESTING_BOX_ENTITY,
                (box, side) -> new SidedInvWrapper(box, side == null ? Direction.UP : side));
        *///?}
        registerFluidCapabilities(event);
    }

    // Tanks and pipes from other mods fill and drain pails, and empty the goat and sheep milk buckets. NeoForge's own
    // handler already covers vanilla's milk bucket, as the mod switches its milk on, and filling an empty bucket.
    private static void registerFluidCapabilities(RegisterCapabilitiesEvent event) {
        Item[] pails = {PailItems.WOODEN_PAIL, PailItems.COPPER_PAIL, PailItems.IRON_PAIL};
        //? if >=1.21.9 {
        event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new PailFluidHandler(access), pails);
        //?} else
        //event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new PailFluidHandler(stack), pails);
        for (Holder<Fluid> milk : List.of(MilkFluids.GOAT, MilkFluids.SHEEP)) {
            Item bucket = milk.value().getBucket();
            //? if >=1.21.9 {
            event.registerItem(Capabilities.Fluid.ITEM, (stack, access) -> new MilkBucketFluidHandler(access, bucket, milk.value()), bucket);
            //?} else
            //event.registerItem(Capabilities.FluidHandler.ITEM, (stack, context) -> new MilkBucketFluidHandler(stack, bucket, milk.value()), bucket);
        }
    }

    // From 1.21.6 on, the client registers its own handler for ShowBook (see BarnyardRomanceNeoForgeClient).
    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        //? if >=1.21.6 {
        registrar.playToClient(HerdBookPayloads.ShowBook.TYPE, HerdBookPayloads.ShowBook.STREAM_CODEC);
        //?} else
        //registrar.playToClient(HerdBookPayloads.ShowBook.TYPE, HerdBookPayloads.ShowBook.STREAM_CODEC, (payload, context) -> HerdBookClient.show(payload));
        registrar.playToServer(HerdBookPayloads.RemoveFromBook.TYPE, HerdBookPayloads.RemoveFromBook.STREAM_CODEC,
                (payload, context) -> HerdBooks.removeRequested(context.player(), payload));
    }

    private static void addToCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == BarnyardTab.FOOD_AND_DRINKS) {
            BarnyardTab.foodAndDrinks().forEach(event::accept);
        }
    }

    private static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Animal animal)) {
            return;
        }
        AnimalTicks.joined(animal);
    }

    private static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Animal animal)) {
            return;
        }
        HerdBooks.leftLevel(animal, animal.getRemovalReason());
    }

    private static void onServerTick(ServerTickEvent.Post event) {
        HerdBooks.tick(event.getServer(), event.getServer().getTickCount());
    }

    //? if >=1.21.2 {
    private static void onAddReloadListeners(AddServerReloadListenersEvent event) {
        event.addListener(FoodReloadListeners.DIETS_ID, FoodReloadListeners.diets());
        event.addListener(FoodReloadListeners.FOODS_ID, FoodReloadListeners.foods());
    }
    //?} else {
    /*private static void onAddReloadListeners(AddReloadListenerEvent event) {
        event.addListener(FoodReloadListeners.diets());
        event.addListener(FoodReloadListeners.foods());
    }
    *///?}

    private static void onRegisterCommands(RegisterCommandsEvent event) {
        BarnyardCommands.register(event.getDispatcher());
    }
}
