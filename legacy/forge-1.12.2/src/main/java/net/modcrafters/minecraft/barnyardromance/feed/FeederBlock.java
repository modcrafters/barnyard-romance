package net.modcrafters.minecraft.barnyardromance.feed;

import net.minecraft.block.Block;
import net.minecraft.block.BlockHorizontal;
import net.minecraft.block.SoundType;
import net.minecraft.block.material.MapColor;
import net.minecraft.block.material.Material;
import net.minecraft.block.properties.PropertyDirection;
import net.minecraft.block.properties.PropertyInteger;
import net.minecraft.block.state.BlockFaceShape;
import net.minecraft.block.state.IBlockState;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.InventoryHelper;
import net.minecraft.pathfinding.PathNodeType;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockRenderLayer;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.Mirror;
import net.minecraft.util.Rotation;
import net.minecraft.util.math.AxisAlignedBB;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.ChunkCache;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraft.world.chunk.Chunk;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import net.modcrafters.minecraft.barnyardromance.BarnyardRomanceForge;
import net.modcrafters.minecraft.barnyardromance.GuiIds;
import net.modcrafters.minecraft.barnyardromance.core.Constants;
import net.modcrafters.minecraft.barnyardromance.core.registry.BarnyardTab;
import org.jspecify.annotations.Nullable;

// A Bird Feeder, Trough, Feeder, Manger or Pet Bowl, as the newer versions' FeederBlock: a store of plain food for the
// animals of its kind. A right click opens it; breaking it drops what's inside. Only the facing is in the metadata; how
// full it looks comes from its tile (getActualState). 1.12.2 makes a block's states before its fields are set, so each
// set of properties has its own class (MangerBlock, BirdFeederBlock, FacingFeederBlock).
public abstract class FeederBlock extends Block {
    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyInteger FOOD_LEVEL = PropertyInteger.create("food_level", 0, FeederFill.LEVELS);
    public static final PropertyInteger HAY_LEVEL = PropertyInteger.create("hay_level", 0, FeederFill.LEVELS);
    // The outline follows each model. The Trough is narrower across its facing; the Manger's slight overhang is left out.
    private static final AxisAlignedBB BIRD_FEEDER = box(0.0, 0.0, 0.0, 16.0, 8.125, 16.0);
    private static final AxisAlignedBB TROUGH_NORTH_SOUTH = box(0.0, 0.0, 2.0, 16.0, 11.375, 14.0);
    private static final AxisAlignedBB TROUGH_EAST_WEST = box(2.0, 0.0, 0.0, 14.0, 11.375, 16.0);
    private static final AxisAlignedBB FEEDER = box(0.0, 0.0, 0.0, 16.0, 14.875, 16.0);
    private static final AxisAlignedBB MANGER = box(0.0, 0.0, 0.0, 16.0, 16.0, 16.0);
    private static final AxisAlignedBB PET_BOWL = box(1.5, 0.0, 1.5, 14.5, 5.625, 14.5);
    // The tall ones are as high as a fence, so livestock walking off from a meal (or crowding in for one) can't jump up
    // onto them. The low ones are as their models: a chicken may hop onto its feeder and you can step over a bowl.
    private static final AxisAlignedBB FENCE_HIGH = box(0.0, 0.0, 0.0, 16.0, 24.0, 16.0);

    private final FeederKind kind;

    protected FeederBlock(FeederKind kind, Material material, SoundType sound) {
        super(material);
        this.kind = kind;
        setHardness(2.0F);
        setSoundType(sound);
        setCreativeTab(BarnyardTab.TAB);
        setRegistryName(Constants.MOD_ID, kind.id());
        setUnlocalizedName(Constants.MOD_ID + "." + kind.id());
    }

    private static AxisAlignedBB box(double x1, double y1, double z1, double x2, double y2, double z2) {
        return new AxisAlignedBB(x1 / 16.0, y1 / 16.0, z1 / 16.0, x2 / 16.0, y2 / 16.0, z2 / 16.0);
    }

    public FeederKind kind() {
        return kind;
    }

    // The property that shows how full it is: the Manger's hay, the others' food.
    protected abstract PropertyInteger level();

    private boolean tall() {
        return kind == FeederKind.MANGER || kind == FeederKind.FEEDER;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        // As vanilla's flower pot reads its tile: the renderer's chunk cache mustn't make one.
        TileEntity entity = world instanceof ChunkCache ? ((ChunkCache) world).getTileEntity(pos, Chunk.EnumCreateEntityType.CHECK)
                : world.getTileEntity(pos);
        int fill = entity instanceof FeederTile ? ((FeederTile) entity).fill() : 0;
        return state.withProperty(level(), Math.max(0, Math.min(FeederFill.LEVELS, fill)));
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public TileEntity createTileEntity(World world, IBlockState state) {
        return new FeederTile();
    }

    @Override
    public boolean onBlockActivated(World world, BlockPos pos, IBlockState state, EntityPlayer player, EnumHand hand, EnumFacing side,
                                    float hitX, float hitY, float hitZ) {
        if (!world.isRemote && world.getTileEntity(pos) instanceof FeederTile) {
            player.openGui(BarnyardRomanceForge.instance, GuiIds.FEEDER, world, pos.getX(), pos.getY(), pos.getZ());
        }
        return true;
    }

    @Override
    public void breakBlock(World world, BlockPos pos, IBlockState state) {
        TileEntity entity = world.getTileEntity(pos);
        if (entity instanceof FeederTile) {
            InventoryHelper.dropInventoryItems(world, pos, (FeederTile) entity);
            world.updateComparatorOutputLevel(pos, this);
        }
        super.breakBlock(world, pos, state);
    }

    // A comparator reads how full it is, as it reads a chest: a farm can be told when a block runs low.
    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState state, World world, BlockPos pos) {
        return Container.calcRedstone(world.getTileEntity(pos));
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        switch (kind) {
            case BIRD_FEEDER:
                return BIRD_FEEDER;
            case TROUGH:
                return state.getPropertyKeys().contains(FACING) && state.getValue(FACING).getAxis() == EnumFacing.Axis.X
                        ? TROUGH_EAST_WEST : TROUGH_NORTH_SOUTH;
            case FEEDER:
                return FEEDER;
            case PET_BOWL:
                return PET_BOWL;
            default:
                return MANGER;
        }
    }

    @Override
    public @Nullable AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        return tall() ? FENCE_HIGH : getBoundingBox(state, world, pos);
    }

    // As high as a fence, so a path never climbs onto one, as none climbs onto a fence.
    @Override
    public @Nullable PathNodeType getAiPathNodeType(IBlockState state, IBlockAccess world, BlockPos pos, @Nullable EntityLiving entity) {
        return tall() ? PathNodeType.FENCE : super.getAiPathNodeType(state, world, pos, entity);
    }

    @Override
    public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) {
        return kind == FeederKind.PET_BOWL ? MapColor.RED : MapColor.WOOD;
    }

    // Placed facing the player, for those that face.
    @Override
    public IBlockState getStateForPlacement(World world, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
                                            EntityLivingBase placer) {
        IBlockState state = getDefaultState();
        return state.getPropertyKeys().contains(FACING) ? state.withProperty(FACING, placer.getHorizontalFacing().getOpposite()) : state;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rotation) {
        return state.getPropertyKeys().contains(FACING) ? state.withProperty(FACING, rotation.rotate(state.getValue(FACING))) : state;
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirror) {
        return state.getPropertyKeys().contains(FACING) ? state.withRotation(mirror.toRotation(state.getValue(FACING))) : state;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        IBlockState state = getDefaultState();
        return state.getPropertyKeys().contains(FACING) ? state.withProperty(FACING, EnumFacing.getHorizontal(meta)) : state;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getPropertyKeys().contains(FACING) ? state.getValue(FACING).getHorizontalIndex() : 0;
    }

    // None of the models fills the block, so its neighbours draw their faces against it, and fences don't join it.
    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess world, IBlockState state, BlockPos pos, EnumFacing face) {
        return face == EnumFacing.DOWN ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public BlockRenderLayer getBlockLayer() {
        return BlockRenderLayer.CUTOUT;
    }
}
