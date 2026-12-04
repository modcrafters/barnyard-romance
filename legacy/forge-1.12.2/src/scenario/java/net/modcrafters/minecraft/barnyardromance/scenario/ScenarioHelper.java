package net.modcrafters.minecraft.barnyardromance.scenario;

import com.mojang.authlib.GameProfile;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;

import java.util.Objects;
import java.util.UUID;

// What a scenario uses: its plot, the world, players, waits and checks. Positions are relative to the plot's floor
// corner, with y 0 on the ground, as GameTestHelper's are to its structure on the newer versions.
public final class ScenarioHelper {
    private final ScenarioRun run;
    private final WorldServer world;
    private final BlockPos origin;
    private final int size;
    private int players;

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
        players++;
        String name = "scenario" + players;
        FakePlayer player = FakePlayerFactory.get(world, new GameProfile(UUID.nameUUIDFromBytes(name.getBytes()), name));
        player.setLocationAndAngles(origin.getX() + size / 2.0, origin.getY(), origin.getZ() + size / 2.0, 0.0F, 0.0F);
        player.inventory.clear();
        return player;
    }

    // Puts stack in the player's main hand, then right-clicks target with it, as a player would.
    public EnumActionResult rightClick(EntityPlayer player, Entity target, ItemStack stack) {
        player.setHeldItem(EnumHand.MAIN_HAND, stack);
        return player.interactOn(target, EnumHand.MAIN_HAND);
    }

    public void setDayTime(long time) {
        world.setWorldTime(time);
    }

    public void runAfter(int ticks, Runnable action) {
        run.runAfter(ticks, action);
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
