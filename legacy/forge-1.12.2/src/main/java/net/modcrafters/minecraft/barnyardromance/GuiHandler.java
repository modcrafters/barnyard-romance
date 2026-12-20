package net.modcrafters.minecraft.barnyardromance;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.network.IGuiHandler;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxContainer;
import net.modcrafters.minecraft.barnyardromance.eggs.NestingBoxTile;
import net.modcrafters.minecraft.barnyardromance.feed.FeederContainer;
import net.modcrafters.minecraft.barnyardromance.feed.FeederTile;
import net.modcrafters.minecraft.barnyardromance.pail.PailContainer;
import org.jspecify.annotations.Nullable;

// Opens the mod's windows: the container on the server, the screen through the proxy on the client.
public final class GuiHandler implements IGuiHandler {
    @Override
    public @Nullable Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity entity = world.getTileEntity(new BlockPos(x, y, z));
        if (id == GuiIds.NESTING_BOX && entity instanceof NestingBoxTile) {
            return new NestingBoxContainer(player.inventory, (NestingBoxTile) entity);
        }
        if (id == GuiIds.FEEDER && entity instanceof FeederTile) {
            return new FeederContainer(player.inventory, (FeederTile) entity);
        }
        if (id == GuiIds.PAIL) {
            return new PailContainer(player, EnumHand.values()[x]);
        }
        return null;
    }

    @Override
    public @Nullable Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return BarnyardRomanceForge.proxy.clientGui(id, player, world, new BlockPos(x, y, z));
    }
}
