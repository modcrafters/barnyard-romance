package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;
import net.minecraft.util.EnumFacing;

// The Trough, the Feeder and the Pet Bowl: each faces the way it was placed, and its food shows how full it is. The
// Pet Bowl is brick; the others are wood.
public class FacingFeederBlock extends FeederBlock {
    public FacingFeederBlock(FeederKind kind) {
        super(kind, kind == FeederKind.PET_BOWL ? Material.ROCK : Material.WOOD, kind == FeederKind.PET_BOWL ? SoundType.STONE : SoundType.WOOD);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(FOOD_LEVEL, 0));
    }

    @Override
    protected PropertyInteger level() {
        return FOOD_LEVEL;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, FOOD_LEVEL);
    }
}
