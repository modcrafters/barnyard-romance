package net.modcrafters.minecraft.barnyardromance.fabric.gametest;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.modcrafters.minecraft.barnyardromance.client.NestingBoxHen;
import net.modcrafters.minecraft.hearthlib.util.Jdk;
import net.modcrafters.minecraft.barnyardromance.eggs.EggData;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityCare;
import net.modcrafters.minecraft.barnyardromance.herd.HerdBooks;
import net.modcrafters.minecraft.barnyardromance.herd.HerdItems;
import net.modcrafters.minecraft.barnyardromance.eggs.FertilizedEggItem;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsBlocks;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxBlockEntity;
import net.modcrafters.minecraft.barnyardromance.core.platform.Services;
import net.modcrafters.minecraft.barnyardromance.core.animal.AnimalTraits;
import net.modcrafters.minecraft.barnyardromance.core.age.Growth;
import net.modcrafters.minecraft.barnyardromance.api.Sex;
import net.modcrafters.minecraft.barnyardromance.familiarity.FamiliarityState;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static net.modcrafters.minecraft.barnyardromance.familiarity.FamiliaritySlices.CARE;

// The nesting box in a real client: the block with a hen sitting in it, its window with eggs in the nests and her
// nest marked, the new items, and a rooster beside a hen.
public class NestingBoxClientGameTest implements FabricClientGameTest {
    @Override
    public void runTest(ClientGameTestContext context) {
        List<WeakReference<ClientLevel>> left = new ArrayList<>();
        try (TestSingleplayerContext world = context.worldBuilder().create()) {
            world.getConnection().waitForChunksRender();
            world.getServer().runCommand("time set day");
            world.getServer().runCommand("gamerule advance_time false");
            // Facing east and a little down, at a box three blocks ahead with its hole towards the camera.
            world.getServer().runCommand("tp @a 0.5 ~ 0.5 -90 25");
            world.getConnection().waitForClientboundPackets();
            world.getServer().runOnServer(server -> {
                ServerPlayer player = Jdk.first(server.getPlayerList().getPlayers());
                ServerLevel level = player.level();
                BlockPos at = player.blockPosition().east(3);
                level.setBlockAndUpdate(at, EggsBlocks.NESTING_BOX.defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.WEST));
                NestingBoxBlockEntity box = (NestingBoxBlockEntity) level.getBlockEntity(at);
                box.placeEgg(egg(20_000L));
                box.placeEgg(new ItemStack(Items.EGG, 3));
                box.placeEgg(egg(6_500L));
                box.placeEgg(new ItemStack(Items.BROWN_EGG, 16));
                box.enter(chicken(level, player, Sex.FEMALE, 0.85, 0.0), List.of(new ItemStack(Items.EGG)), level.getGameTime());
                player.getInventory().setItem(0, new ItemStack(EggsBlocks.NESTING_BOX_ITEM));
                player.getInventory().setItem(1, egg(12_000L));
            });
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(10);
            // She's drawn between her last and current turn every frame, so both must face out of the hole.
            String turned = context.computeOnClient(client -> {
                NestingBoxBlockEntity box = (NestingBoxBlockEntity) client.level.getBlockEntity(client.player.blockPosition().east(3));
                LivingEntity hen = (LivingEntity) NestingBoxHen.sitting(box);
                float out = Direction.WEST.toYRot();
                return hen.yBodyRotO == out && hen.yBodyRot == out && hen.yHeadRotO == out && hen.yHeadRot == out ? null
                        : "body " + hen.yBodyRotO + " to " + hen.yBodyRot + ", head " + hen.yHeadRotO + " to " + hen.yHeadRot;
            });
            if (turned != null) {
                throw new AssertionError("the hen in the box isn't facing out between frames: " + turned);
            }
            context.takeScreenshot("nesting_box_hen");
            left.add(context.computeOnClient(client -> new WeakReference<>(client.level)));
            world.getServer().runOnServer(server -> {
                ServerPlayer player = Jdk.first(server.getPlayerList().getPlayers());
                player.openMenu((NestingBoxBlockEntity) player.level().getBlockEntity(player.blockPosition().east(3)));
            });
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(5);
            context.takeScreenshot("nesting_box_window");
            context.setScreen(() -> null);
            world.getServer().runOnServer(server -> {
                ServerPlayer player = Jdk.first(server.getPlayerList().getPlayers());
                ServerLevel level = player.level();
                level.removeBlock(player.blockPosition().east(3), false);
                // Breaking the box let its hen out and dropped its eggs; clear them for the next picture.
                level.getEntities(EntityTypes.ITEM, item -> true).forEach(Entity::discard);
                level.getEntities(EntityTypes.CHICKEN, chicken -> true).forEach(Entity::discard);
                chicken(level, player, Sex.MALE, 1.25, 0.9);
                chicken(level, player, Sex.FEMALE, 0.75, -0.9);
            });
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(10);
            context.takeScreenshot("rooster_and_hen");
            // A hen still sitting in a box when the player leaves the world.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = Jdk.first(server.getPlayerList().getPlayers());
                ServerLevel level = player.level();
                BlockPos at = player.blockPosition().north(5);
                level.setBlockAndUpdate(at, EggsBlocks.NESTING_BOX.defaultBlockState());
                ((NestingBoxBlockEntity) level.getBlockEntity(at)).enter(chicken(level, player, Sex.FEMALE, 0.85, 0.0),
                        List.of(new ItemStack(Items.EGG)), level.getGameTime());
            });
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(5);
            // The herd book's egg icons: fertilized eggs, one egg fewer for an unfamiliar hen, and none for a hungry one.
            world.getServer().runOnServer(server -> {
                ServerPlayer player = Jdk.first(server.getPlayerList().getPlayers());
                ServerLevel level = player.level();
                level.setBlockAndUpdate(player.blockPosition().north(3), EggsBlocks.NESTING_BOX.defaultBlockState());
                ItemStack book = new ItemStack(HerdItems.HERD_BOOK);
                player.setItemInHand(InteractionHand.MAIN_HAND, book);
                level.getEntities(EntityTypes.CHICKEN, chicken -> true).forEach(chicken -> {
                    AnimalTraits traits = Services.DATA.get(chicken).orElseThrow();
                    Services.DATA.set(chicken, traits.with(CARE, traits.get(CARE).fed(traits.get(CARE).familiarity(), level.getOverworldClockTime())));
                    FamiliarityCare.markEaten(chicken);
                    chicken.setCustomName(Component.literal(traits.sex() == Sex.MALE ? "Big Red" : "Henrietta"));
                    HerdBooks.register(book, chicken);
                });
                Animal nugget = chicken(level, player, Sex.FEMALE, 0.75, 2.0);
                nugget.setCustomName(Component.literal("Nugget"));
                HerdBooks.register(book, nugget);
                HerdBooks.show(player, book);
            });
            world.getConnection().waitForClientboundPackets();
            context.waitTicks(5);
            context.takeScreenshot("herd_book_hens");
            boolean drawn = context.computeOnClient(client ->
                    NestingBoxHen.sitting((NestingBoxBlockEntity) client.level.getBlockEntity(client.player.blockPosition().north(5))) != null);
            if (!drawn) {
                throw new AssertionError("no hen to draw in the box that's left standing");
            }
        }
        // Minecraft's own renderer holds the last world until the next one is drawn.
        try (TestSingleplayerContext next = context.worldBuilder().create()) {
            next.getConnection().waitForChunksRender();
            assertForgotten(context, Jdk.first(left));
        }
    }

    // A world the player left must not be kept in memory by a hen or a head the mod drew in it.
    private static void assertForgotten(ClientGameTestContext context, WeakReference<ClientLevel> level) {
        for (int i = 0; i < 50 && level.get() != null; i++) {
            System.gc();
            context.waitTicks(2);
        }
        if (level.get() != null) {
            throw new AssertionError("the world the player left is still in memory");
        }
    }

    // A grown chicken three blocks ahead, a little to one side, still and turned towards the camera.
    private static Animal chicken(ServerLevel level, ServerPlayer player, Sex sex, double scale, double side) {
        Animal chicken = EntityTypes.CHICKEN.create(level, EntitySpawnReason.COMMAND);
        chicken.snapTo(player.getX() + 3.0, player.getY(), player.getZ() + side, 90.0F, 0.0F);
        chicken.setYHeadRot(90.0F);
        chicken.setYBodyRot(90.0F);
        chicken.setNoAi(true);
        level.addFreshEntity(chicken);
        Services.DATA.set(chicken, AnimalTraits.of(sex, scale).with(CARE, FamiliarityState.NONE.fed(0.5, -1L)));
        AttributeInstance size = chicken.getAttribute(Attributes.SCALE);
        if (size != null) {
            size.setBaseValue(scale);
        }
        return chicken;
    }

    private static ItemStack egg(long ticks) {
        return FertilizedEggItem.create(new EggData("minecraft:chicken", UUID.randomUUID(), UUID.randomUUID(), 0.9, Growth.wild(), 0.5, 0.5,
                1.2, Growth.wild(), 0.5, "", ticks, ticks));
    }
}
