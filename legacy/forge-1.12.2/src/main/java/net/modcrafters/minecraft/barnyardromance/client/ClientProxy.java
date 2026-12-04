package net.modcrafters.minecraft.barnyardromance.client;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraftforge.common.MinecraftForge;
import net.modcrafters.minecraft.barnyardromance.CommonProxy;
import net.modcrafters.minecraft.barnyardromance.core.animal.BodySize;
import net.modcrafters.minecraft.barnyardromance.core.config.ClientConfig;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalData;
import net.modcrafters.minecraft.barnyardromance.core.data.AnimalDataCapability;
import net.modcrafters.minecraft.barnyardromance.network.AnimalSyncMessage;

import java.nio.file.Path;

// The client's wiring, loaded only on a client.
public final class ClientProxy extends CommonProxy {
    @Override
    public void preInit(Path configDir) {
        super.preInit(configDir);
        ClientConfig.load(configDir.resolve("barnyard_romance-client.json"));
        MinecraftForge.EVENT_BUS.register(SizeRenderer.class);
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
