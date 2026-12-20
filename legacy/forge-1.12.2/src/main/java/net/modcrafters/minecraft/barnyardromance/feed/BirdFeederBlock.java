package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.block.SoundType;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockStateContainer;

// The Bird Feeder: round, so it doesn't face anywhere, and its seeds show how full it is.
public class BirdFeederBlock extends FeederBlock {
    public BirdFeederBlock() {
        super(FeederKind.BIRD_FEEDER, Material.WOOD, SoundType.WOOD);
        setDefaultState(blockState.getBaseState().withProperty(FOOD_LEVEL, 0));
    }

    @Override
    protected PropertyInteger level() {
        return FOOD_LEVEL;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FOOD_LEVEL);
    }
}
