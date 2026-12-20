package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.world.WorldServer;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.FMLCommonHandler;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLServerStartedEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;

// The scenario runner for the 1.12.2 build: a mod of its own that runs only in ./gradlew runScenarios and never ships
// (the build's checkReleaseJar keeps it out of the release jar). Once the dedicated server has started, it plays every
// scenario listed in Scenarios and stops the server with the result.
@Mod(modid = "barnyard_romance_scenarios", name = "Barnyard Romance scenarios", useMetadata = true,
        acceptedMinecraftVersions = "[1.12.2]", dependencies = "required-after:barnyard_romance", serverSideOnly = true)
public final class ScenarioMod {
    private ScenarioRunner runner;

    @Mod.EventHandler
    public void serverStarted(FMLServerStartedEvent event) {
        WorldServer world = FMLCommonHandler.instance().getMinecraftServerInstance().getWorld(0);
        // Nothing moves the clock or spawns but the scenarios themselves.
        world.getGameRules().setOrCreateGameRule("doDaylightCycle", "false");
        world.getGameRules().setOrCreateGameRule("doMobSpawning", "false");
        world.getGameRules().setOrCreateGameRule("doWeatherCycle", "false");
        SeasonScenarios.noSeasonByDefault();
        runner = new ScenarioRunner(world, ScenarioRunner.select(Scenarios.CLASSES));
        MinecraftForge.EVENT_BUS.register(this);
    }

    @SubscribeEvent
    public void serverTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && runner != null) {
            runner.tick();
        }
    }
}
