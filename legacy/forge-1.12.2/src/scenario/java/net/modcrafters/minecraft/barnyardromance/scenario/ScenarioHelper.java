package net.modcrafters.minecraft.barnyardromance.scenario;

import com.mojang.authlib.GameProfile;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelOutboundHandlerAdapter;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.util.ReferenceCountUtil;
import net.minecraft.network.EnumPacketDirection;
import net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.NetworkManager;
import net.modcrafters.minecraft.barnyardromance.core.config.BarnyardConfig;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.management.PlayerInteractionManager;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.fml.common.FMLCommonHandler;

import java.util.Objects;
import java.util.List;
import java.util.UUID;
import java.util.function.BooleanSupplier;
import java.util.concurrent.atomic.AtomicInteger;

// What a scenario uses: its plot, the world, players, waits and checks. Positions are relative to the plot's floor
// corner, with y 0 on the ground, as GameTestHelper's are to its structure on the newer versions.
public final class ScenarioHelper {
    private final ScenarioRun run;
    private final WorldServer world;
    private final BlockPos origin;
    private final int size;
    // FakePlayerFactory keeps each fake player by name for good, so every one this run makes gets a new name, and none
    // carries a sneak or a held item from an earlier scenario.
    private static final AtomicInteger PLAYERS = new AtomicInteger();

    ScenarioHelper(ScenarioRun run, WorldServer world, BlockPos origin, int size) {
        this.run = run;
        this.world = world;
        this.origin = origin;
        this.size = size;
    }

    public WorldServer world() {
        return world;
    }

    public int plotSize() {
        return size;
    }

    public BlockPos pos(int x, int y, int z) {
        return origin.add(x, y, z);
    }

    // An entity of the type, standing at (x, z) in the plot, added to the world the way a spawn egg adds one.
    public <T extends Entity> T spawn(Class<T> type, double x, double z) {
        T entity;
        try {
            entity = type.getConstructor(World.class).newInstance(world);
        } catch (ReflectiveOperationException e) {
            throw new IllegalArgumentException("Can't make a " + type.getSimpleName(), e);
        }
        entity.setLocationAndAngles(origin.getX() + x, origin.getY(), origin.getZ() + z, 0.0F, 0.0F);
        if (!world.spawnEntity(entity)) {
            throw new AssertionError("The world refused to add " + type.getSimpleName());
        }
        return entity;
    }

    // A fake player of its own, standing in the plot's middle; each call makes another.
    public FakePlayer player() {
        String name = "scenario" + PLAYERS.incrementAndGet();
        FakePlayer player = FakePlayerFactory.get(world, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        player.setLocationAndAngles(origin.getX() + size / 2.0, origin.getY(), origin.getZ() + size / 2.0, 0.0F, 0.0F);
        player.inventory.clear();
        return player;
    }

    // A fake player that is in the world for the rest of the scenario, as a real one would be: needed wherever the game
    // looks a player up by their id, such as a pet finding its owner.
    public FakePlayer playerInWorld() {
        FakePlayer player = player();
        // Packets to it (particles, sounds near it) go nowhere instead of failing on a missing connection.
        new NetHandlerPlayServer(world.getMinecraftServer(), new NetworkManager(EnumPacketDirection.SERVERBOUND), player);
        world.playerEntities.add(player);
        run.cleanUp(() -> world.playerEntities.remove(player));
        return player;
    }

    // A real player, logged in the way the server does it, for the rest of the scenario: what the game gives only to real
    // players, such as an advancement, never reaches a fake one. What's sent to it goes nowhere.
    public EntityPlayerMP onlinePlayer(double x, double z) {
        UUID id = UUID.randomUUID();
        return logIn(new GameProfile(id, "p" + id.toString().substring(0, 8)), x, z);
    }

    public EntityPlayerMP logIn(GameProfile profile, double x, double z) {
        EntityPlayerMP player = new EntityPlayerMP(server(), world, profile, new PlayerInteractionManager(world));
        player.setLocationAndAngles(origin.getX() + x, origin.getY(), origin.getZ() + z, 0.0F, 0.0F);
        NetworkManager network = new NetworkManager(EnumPacketDirection.SERVERBOUND);
        new EmbeddedChannel(new ChannelOutboundHandlerAdapter() {
            @Override
            public void write(ChannelHandlerContext context, Object message, ChannelPromise promise) {
                ReferenceCountUtil.release(message);
                promise.setSuccess();
            }
        }, network);
        new NetHandlerPlayServer(server(), network, player);
        server().getPlayerList().playerLoggedIn(player);
        FMLCommonHandler.instance().firePlayerLoggedIn(player);
        cleanUp(() -> logOut(player));
        return player;
    }

    public void logOut(EntityPlayerMP player) {
        if (server().getPlayerList().getPlayers().contains(player)) {
            server().getPlayerList().playerLoggedOut(player);
        }
    }

    public MinecraftServer server() {
        return world.getMinecraftServer();
    }

    // Puts stack in the player's main hand, then right-clicks target with it, as a player would.
    public EnumActionResult rightClick(EntityPlayer player, Entity target, ItemStack stack) {
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        return player.interactOn(target, EnumHand.MAIN_HAND);
    }

    public void setDayTime(long time) {
        world.setWorldTime(time);
    }

    // Moves the overworld clock (which daily limits count by) for the rest of the scenario, and puts it back after.
    public void setClock(long time) {
        long before = world.getWorldTime();
        run.cleanUp(() -> world.setWorldTime(before));
        world.setWorldTime(time);
    }

    // Uses config for the rest of the scenario, and puts the one before back after.
    public void useConfig(String json) {
        BarnyardConfig before = BarnyardConfig.current();
        run.cleanUp(() -> BarnyardConfig.set(before));
        BarnyardConfig.set(BarnyardConfig.parse(json));
    }

    public void cleanUp(Runnable action) {
        run.cleanUp(action);
    }

    public void runAfter(int ticks, Runnable action) {
        run.runAfter(ticks, action);
    }

    // Runs action on the first tick ready holds (now, if it already does), checking once a tick.
    public void once(BooleanSupplier ready, Runnable action) {
        if (ready.getAsBoolean()) {
            action.run();
        } else {
            run.runAfter(1, () -> once(ready, action));
        }
    }

    // Every entity of the type in the plot, from below its floor to a few blocks above.
    public <T extends Entity> List<T> entities(Class<T> type) {
        return world.getEntitiesWithinAABB(type, new AxisAlignedBB(origin.add(-1, -2, -1), origin.add(size + 1, 6, size + 1)));
    }

    public void succeedWhen(Runnable check) {
        run.succeedWhen(check);
    }

    public void succeed() {
        run.succeed();
    }

    public void fail(String why) {
        throw new AssertionError(why);
    }

    public void check(boolean condition, String why) {
        if (!condition) {
            throw new AssertionError(why);
        }
    }

    public void checkEquals(Object expected, Object actual, String what) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError(what + ": expected " + expected + ", got " + actual);
        }
    }
}
