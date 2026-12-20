package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
import net.modcrafters.minecraft.barnyardromance.CommonProxy;
import net.modcrafters.minecraft.barnyardromance.GuiIds;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodySize;
import net.modcrafters.minecraft.barnyardromance.core.config.ClientConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalData;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.eggs.EggsContent;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxTile;
import net.modcrafters.minecraft.barnyardromance.eggs.ThrownFertilizedEgg;
import net.modcrafters.minecraft.barnyardromance.feed.FeederTile;
import net.modcrafters.minecraft.barnyardromance.network.AnimalSyncMessage;
import net.modcrafters.minecraft.barnyardromance.network.ShowBookMessage;
import net.modcrafters.minecraft.barnyardromance.pail.PailContainer;
import org.jspecify.annotations.Nullable;

import java.nio.file.Path;

// The client's wiring, loaded only on a client.
public final class ClientProxy extends CommonProxy {
    @Override
    public void preInit(Path configDir) {
        super.preInit(configDir);
        ClientConfig.load(configDir.resolve("barnyard_romance-client.json"));
        MinecraftForge.EVENT_BUS.register(SizeRenderer.class);
        MinecraftForge.EVENT_BUS.register(ClientModels.class);
        MinecraftForge.EVENT_BUS.register(AnimalCards.class);
        MinecraftForge.EVENT_BUS.register(HeartParticles.class);
        RenderingRegistry.registerEntityRenderingHandler(ThrownFertilizedEgg.class,
                manager -> new RenderSnowball<>(manager, EggsContent.FERTILIZED_EGG, Minecraft.getMinecraft().getRenderItem()));
    }

    @Override
    public @Nullable Object clientGui(int id, EntityPlayer player, World world, BlockPos pos) {
        TileEntity entity = world.getTileEntity(pos);
        if (id == GuiIds.NESTING_BOX && entity instanceof NestingBoxTile) {
            return new NestingBoxGui(player.inventory, (NestingBoxTile) entity);
        }
        if (id == GuiIds.FEEDER && entity instanceof FeederTile) {
            return new FeederGui(player.inventory, (FeederTile) entity);
        }
        if (id == GuiIds.PAIL) {
            return new PailGui(new PailContainer(player, EnumHand.values()[pos.getX()]));
        }
        return null;
    }

    // A book from the server: opened, or, as a reply, refreshed in place if it's still open.
    @Override
    public void showHerdBook(ShowBookMessage message) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.addScheduledTask(() -> {
            if (minecraft.currentScreen instanceof HerdBookGui) {
                ((HerdBookGui) minecraft.currentScreen).update(message);
            } else if (message.open()) {
                minecraft.displayGuiScreen(new HerdBookGui(message));
            }
        });
    }

    @Override
    public void receiveAnimalSync(AnimalSyncMessage message) {
        Minecraft minecraft = Minecraft.getMinecraft();
        minecraft.addScheduledTask(() -> {
            if (minecraft.world == null) {
                return;
            }
            Entity entity = minecraft.world.getEntityByID(message.entityId());
            if (entity instanceof EntityAnimal) {
                EntityAnimal animal = (EntityAnimal) entity;
                AnimalData data = AnimalDataCapability.get(animal);
                data.read(message.data());
                BodySize.keep(animal, data.appliedScale());
            }
        });
    }
}
