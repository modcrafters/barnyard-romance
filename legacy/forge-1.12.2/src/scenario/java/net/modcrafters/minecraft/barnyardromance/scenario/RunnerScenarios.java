package net.modcrafters.minecraft.barnyardromance.scenario;

import net.minecraft.entity.passive.EntityCow;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.init.Blocks;

// The runner's own checks: plots, spawning, waits and the clock work on a real server.
public final class RunnerScenarios {
    private RunnerScenarios() {
    }

    @Scenario
    public static void aPlotIsFencedAndEmpty(ScenarioHelper helper) {
        helper.checkEquals(Blocks.OAK_FENCE, helper.world().getBlockState(helper.pos(-1, 0, -1)).getBlock(), "the plot's corner");
        helper.checkEquals(Blocks.AIR, helper.world().getBlockState(helper.pos(4, 0, 4)).getBlock(), "the plot's middle");
        helper.checkEquals(Blocks.GRASS, helper.world().getBlockState(helper.pos(4, -1, 4)).getBlock(), "the plot's floor");
        helper.checkEquals(Blocks.DIRT, helper.world().getBlockState(helper.pos(4, -2, 4)).getBlock(), "the superflat dirt under the plot");
        helper.succeed();
    }

    @Scenario
    public static void aSpawnedCowStaysInsideTheFence(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        helper.runAfter(100, () -> {
            helper.check(cow.isEntityAlive(), "the cow is alive, at y " + cow.posY + " (ground " + helper.pos(0, 0, 0).getY() + ")");
            double x = cow.posX - helper.pos(0, 0, 0).getX();
            double z = cow.posZ - helper.pos(0, 0, 0).getZ();
            helper.check(x > 0 && x < helper.plotSize() && z > 0 && z < helper.plotSize(), "the cow is in its plot, at " + x + ", " + z);
            helper.succeed();
        });
    }

    // An empty world stops ticking its entities after 300 ticks; the runner keeps them going for the whole run.
    @Scenario(timeoutTicks = 400)
    public static void animalsKeepLivingPastAnEmptyWorldsLimit(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        helper.runAfter(310, () -> {
            helper.check(cow.ticksExisted >= 300, "the cow has lived " + cow.ticksExisted + " ticks of 310");
            helper.succeed();
        });
    }

    @Scenario
    public static void setDayTimeMovesTheClock(ScenarioHelper helper) {
        helper.setClock(24000L * 3 + 6000L);
        helper.runAfter(1, () -> {
            helper.checkEquals(24000L * 3 + 6000L, helper.world().getWorldTime(), "the world time");
            helper.succeed();
        });
    }

    // A player who rode something stays filed in the world's chunks, in the way of the plot's later animals, unless the
    // plot's clearing takes them out.
    @Scenario
    public static void clearingAPlotTakesItsPlayersOut(ScenarioHelper helper) {
        EntityCow cow = helper.spawn(EntityCow.class, 4.5, 4.5);
        EntityPlayer player = helper.playerInWorld();
        player.startRiding(cow, true);
        helper.runAfter(3, () -> {
            player.dismountRidingEntity();
            helper.checkEquals(1, helper.entities(EntityPlayer.class).size(), "the players in the plot before it's cleared");
            new Plots(helper.world()).clear(helper.pos(0, 0, 0), helper.plotSize());
            helper.checkEquals(0, helper.entities(EntityPlayer.class).size(), "the players in the plot after it's cleared");
            helper.succeed();
        });
    }
}
