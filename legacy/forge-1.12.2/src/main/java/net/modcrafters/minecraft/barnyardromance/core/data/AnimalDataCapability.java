package net.modcrafters.minecraft.barnyardromance.core.data;

import net.minecraft.entity.Entity;
import net.minecraft.entity.passive.EntityAnimal;
import net.minecraft.nbt.NBTBase;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.CapabilityInject;
import net.minecraftforge.common.capabilities.CapabilityManager;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.event.AttachCapabilitiesEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import org.jspecify.annotations.Nullable;

// One capability on every animal holds all of the mod's data on it (AnimalData), saved under barnyard_romance:animal.
public final class AnimalDataCapability {
    private static final ResourceLocation KEY = new ResourceLocation(Constants.MOD_ID, "animal");

    @CapabilityInject(AnimalData.class)
    private static Capability<AnimalData> capability;

    private AnimalDataCapability() {
    }

    public static void register() {
        CapabilityManager.INSTANCE.register(AnimalData.class, new Capability.IStorage<AnimalData>() {
            @Override
            public NBTBase writeNBT(Capability<AnimalData> cap, AnimalData instance, EnumFacing side) {
                return instance.write();
            }

            @Override
            public void readNBT(Capability<AnimalData> cap, AnimalData instance, EnumFacing side, NBTBase nbt) {
                if (nbt instanceof NBTTagCompound) {
                    instance.read((NBTTagCompound) nbt);
                }
            }
        }, AnimalData::new);
    }

    // Every animal has one, on both sides.
    public static AnimalData get(EntityAnimal animal) {
        AnimalData data = animal.getCapability(capability, null);
        if (data == null) {
            throw new IllegalStateException(animal + " has no Barnyard Romance data");
        }
        return data;
    }

    @SubscribeEvent
    public static void attach(AttachCapabilitiesEvent<Entity> event) {
        if (event.getObject() instanceof EntityAnimal) {
            event.addCapability(KEY, new Provider());
        }
    }

    private static final class Provider implements ICapabilitySerializable<NBTTagCompound> {
        private final AnimalData data = new AnimalData();

        @Override
        public boolean hasCapability(Capability<?> cap, @Nullable EnumFacing facing) {
            return cap == capability;
        }

        @Override
        public <T> @Nullable T getCapability(Capability<T> cap, @Nullable EnumFacing facing) {
            return cap == capability ? capability.cast(data) : null;
        }

        @Override
        public NBTTagCompound serializeNBT() {
            return data.write();
        }

        @Override
        public void deserializeNBT(NBTTagCompound tag) {
            data.read(tag);
        }
    }
}
