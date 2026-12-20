package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.util.EnumFacing;

// The Manger: it faces the way it was placed, and its hay shows how full it is.
public class MangerBlock extends FeederBlock {
    public MangerBlock() {
        super(FeederKind.MANGER, Material.WOOD, SoundType.WOOD);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(HAY_LEVEL, 0));
    }

    @Override
    protected PropertyInteger level() {
        return HAY_LEVEL;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, HAY_LEVEL);
    }
}
