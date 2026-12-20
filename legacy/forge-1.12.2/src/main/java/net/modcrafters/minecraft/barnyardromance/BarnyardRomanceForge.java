package net.modcrafters.minecraft.barnyardromance;

import net.minecraft.launchwrapper.Launch;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.event.FMLServerStoppedEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.modcrafters.minecraft.barnyardromance.advancement.AdvancementEvents;
import net.modcrafters.minecraft.barnyardromance.breeding.TraitEvents;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.drops.ProductDrops;
import net.modcrafters.minecraft.barnyardromance.eggs.EggEvents;
import net.modcrafters.minecraft.barnyardromance.eggs.EggSlices;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsContent;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityEvents;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices;
import net.modcrafters.minecraft.barnyardromance.feed.FeedContent;
import net.modcrafters.minecraft.barnyardromance.feed.FeedEvents;
import net.modcrafters.minecraft.barnyardromance.feed.FeederGroups;
import net.modcrafters.minecraft.barnyardromance.food.FoodData;
import net.modcrafters.minecraft.barnyardromance.herd.HerdContent;
import net.modcrafters.minecraft.barnyardromance.herd.HerdEvents;
import net.modcrafters.minecraft.barnyardromance.milk.MilkContent;
import net.modcrafters.minecraft.barnyardromance.milk.MilkSlices;
import net.modcrafters.minecraft.barnyardromance.network.Channel;
import net.modcrafters.minecraft.barnyardromance.pail.MilkFluids;
import net.modcrafters.minecraft.barnyardromance.pail.PailContent;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyContent;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancyEvents;
import net.modcrafters.minecraft.barnyardromance.pregnancy.PregnancySlices;
import net.modcrafters.minecraft.barnyardromance.seasons.SeasonContent;
import net.modcrafters.minecraft.barnyardromance.shear.ShearActions;
import net.modcrafters.minecraft.barnyardromance.shear.ShearSlices;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourContent;
import net.modcrafters.minecraft.barnyardromance.vigour.VigourSlices;
import net.modcrafters.minecraft.hearthlib.compat.SeasonMods;
import net.modcrafters.minecraft.hearthlib.util.ServerScoped;

import java.nio.file.Path;

// Barnyard Romance on Minecraft 1.12.2. This class wires every part of the mod, in order; the client's own wiring is
// in ClientProxy, which a dedicated server never loads.
@Mod(modid = Constants.MOD_ID, name = Constants.MOD_NAME, useMetadata = true, acceptedMinecraftVersions = "[1.12.2]",
        dependencies = "after:" + SeasonMods.SERENE_SEASONS)
public final class BarnyardRomanceForge {
    @SidedProxy(clientSide = "net.modcrafters.minecraft.barnyardromance.client.ClientProxy",
            serverSide = "net.modcrafters.minecraft.barnyardromance.CommonProxy")
    public static CommonProxy proxy;
    @Mod.Instance(Constants.MOD_ID)
    public static BarnyardRomanceForge instance;

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        Path configDir = event.getModConfigurationDirectory().toPath();
        // 1.12.2 draws size through its own render hook, so, as on 1.20.1, the server can turn it off.
        BarnyardConfig.offerVisibleSize(true);
        BarnyardConfig.load(configDir.resolve("barnyard_romance.json"));
        FoodData.load(configDir.resolve(Constants.MOD_ID));
        FeederGroups.load(configDir.resolve(Constants.MOD_ID));
        PackRecipes.load(configDir.resolve(Constants.MOD_ID));
        Channel.register();
        FamiliaritySlices.register();
        PregnancySlices.register();
        EggSlices.register();
        MilkSlices.register();
        ShearSlices.register();
        VigourSlices.register();
        SeasonContent.preInit();
        MilkFluids.register();
        AnimalDataCapability.register();
        MinecraftForge.EVENT_BUS.register(AnimalDataCapability.class);
        MinecraftForge.EVENT_BUS.register(TraitEvents.class);
        MinecraftForge.EVENT_BUS.register(FamiliarityEvents.class);
        MinecraftForge.EVENT_BUS.register(PregnancyEvents.class);
        MinecraftForge.EVENT_BUS.register(EggsContent.class);
        MinecraftForge.EVENT_BUS.register(EggEvents.class);
        MinecraftForge.EVENT_BUS.register(FeedContent.class);
        MinecraftForge.EVENT_BUS.register(FeedEvents.class);
        MinecraftForge.EVENT_BUS.register(PregnancyContent.class);
        MinecraftForge.EVENT_BUS.register(MilkContent.class);
        MinecraftForge.EVENT_BUS.register(PailContent.class);
        MinecraftForge.EVENT_BUS.register(VigourContent.class);
        MinecraftForge.EVENT_BUS.register(SeasonContent.class);
        MinecraftForge.EVENT_BUS.register(ProductDrops.class);
        MinecraftForge.EVENT_BUS.register(HerdContent.class);
        MinecraftForge.EVENT_BUS.register(PackRecipes.class);
        MinecraftForge.EVENT_BUS.register(HerdEvents.class);
        MinecraftForge.EVENT_BUS.register(AdvancementEvents.class);
        ShearActions.registerDispenser();
        NetworkRegistry.INSTANCE.registerGuiHandler(this, new GuiHandler());
        proxy.preInit(configDir);
        Constants.LOG.info("Barnyard Romance common init on {} ({})", "Forge", environmentName());
    }

    // What the mod keeps about a world's animals in memory goes with the server.
    @Mod.EventHandler
    public void serverStopped(FMLServerStoppedEvent event) {
        ServerScoped.clearAll();
    }

    private static String environmentName() {
        Object deobfuscated = Launch.blackboard.get("fml.deobfuscatedEnvironment");
        return Boolean.TRUE.equals(deobfuscated) ? "development" : "production";
    }
}
