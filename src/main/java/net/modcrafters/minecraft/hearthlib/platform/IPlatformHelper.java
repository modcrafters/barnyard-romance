package net.modcrafters.minecraft.hearthlib.platform;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;

import java.nio.file.Path;

// The loader basics: which loader this is, which mods it has, and the vanilla types whose constructors it opens up.
public interface IPlatformHelper {
    String getPlatformName();

    boolean isModLoaded(String modId);

    boolean isDevelopmentEnvironment();

    Path configDirectory();

    // A window type with no extra data to open it. Vanilla keeps MenuType's constructor private; both loaders open it.
    <T extends AbstractContainerMenu> MenuType<T> menuType(MenuFactory<T> factory);

    interface MenuFactory<T extends AbstractContainerMenu> {
        T create(int containerId, Inventory inventory);
    }

    // A block entity type for one or more blocks. 1.21.1's vanilla keeps the factory type package-private.
    <T extends BlockEntity> BlockEntityType<T> blockEntityType(BlockEntityFactory<T> factory, Block... blocks);

    interface BlockEntityFactory<T extends BlockEntity> {
        T create(BlockPos pos, BlockState state);
    }

    // A fluid's name as its loader gives it: NeoForge from the fluid type, Fabric from the fluid's attributes.
    Component fluidName(Fluid fluid);

    default String getEnvironmentName() {
        return isDevelopmentEnvironment() ? "development" : "production";
    }
}
