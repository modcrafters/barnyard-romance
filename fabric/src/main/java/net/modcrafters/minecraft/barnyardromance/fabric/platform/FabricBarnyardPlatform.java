package net.modcrafters.minecraft.barnyardromance.fabric.platform;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.platform.BarnyardPlatform;
import net.modcrafters.minecraft.barnyardromance.pail.MilkFluid;

import java.util.function.Supplier;

public class FabricBarnyardPlatform implements BarnyardPlatform {
    @Override
    public Fluid milkFluid(String path, Supplier<Item> bucket, int colour) {
        Fluid milk = new MilkFluid(bucket, colour) {
        };
        String key = "fluid." + Constants.MOD_ID + "." + path;
        FluidVariantAttributes.register(milk, new FluidVariantAttributeHandler() {
            @Override
            public Component getName(FluidVariant variant) {
                return Component.translatable(key);
            }
        });
        return milk;
    }
}
