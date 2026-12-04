package de.maxhenkel.pipez.blocks;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.IIcon;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import com.cleanroommc.modularui.factory.GuiFactories;
import com.gtnewhorizon.gtnhlib.capability.Capabilities;
import com.gtnewhorizon.gtnhlib.capability.item.ItemSink;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import de.maxhenkel.pipez.CommonProxy;
import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.ModCreativeTabs;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.blocks.tileentity.EnergyPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.EuPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.FluidPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.ItemPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UniversalPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.items.UpgradeItem;
import de.maxhenkel.pipez.items.WrenchItem;
import de.maxhenkel.pipez.utils.GregTechUtils;
import de.maxhenkel.pipez.utils.RfUtils;

public class PipeBlock extends Block {

    public static final int ITEM = 0;
    public static final int FLUID = 1;
    public static final int ENERGY = 2;
    public static final int UNIVERSAL = 3;
    public static final int EU_START = 4;
    public static final int VARIANT_COUNT = EU_START + EuTier.values().length;

    public static final int VARIANT_MASK = 0x1F;
    public static final int HAS_DATA_BIT = 0x20;

    private static final String[] VARIANT_NAMES = buildVariantNames();

    public static final double CORE_MIN = 5.0D / 16.0D;
    public static final double CORE_MAX = 11.0D / 16.0D;
    public static final double EXTRACT_MIN = 4.0D / 16.0D;
    public static final double EXTRACT_MAX = 12.0D / 16.0D;
    public static final double EXTRACT_THICK = 1.0D / 16.0D;

    public static final AxisAlignedBB BOX_CORE = AxisAlignedBB
        .getBoundingBox(CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX, CORE_MAX);

    public static final AxisAlignedBB[] BOX_ARMS = new AxisAlignedBB[6];
    public static final AxisAlignedBB[] BOX_EXTRACTS = new AxisAlignedBB[6];
    public static final AxisAlignedBB[] BOX_ARM_COMBINED_EXTRACT = new AxisAlignedBB[6];

    static {
        // DOWN (0): y 0..5/16
        BOX_ARMS[ForgeDirection.DOWN.ordinal()] = AxisAlignedBB
            .getBoundingBox(CORE_MIN, 0.0D, CORE_MIN, CORE_MAX, CORE_MIN, CORE_MAX);
        BOX_EXTRACTS[ForgeDirection.DOWN.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, 0.0D, EXTRACT_MIN, EXTRACT_MAX, EXTRACT_THICK, EXTRACT_MAX);
        BOX_ARM_COMBINED_EXTRACT[ForgeDirection.DOWN.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, 0.0D, EXTRACT_MIN, EXTRACT_MAX, CORE_MIN, EXTRACT_MAX);

        // UP (1): y 11/16..1
        BOX_ARMS[ForgeDirection.UP.ordinal()] = AxisAlignedBB
            .getBoundingBox(CORE_MIN, CORE_MAX, CORE_MIN, CORE_MAX, 1.0D, CORE_MAX);
        BOX_EXTRACTS[ForgeDirection.UP.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, 1.0D - EXTRACT_THICK, EXTRACT_MIN, EXTRACT_MAX, 1.0D, EXTRACT_MAX);
        BOX_ARM_COMBINED_EXTRACT[ForgeDirection.UP.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, CORE_MAX, EXTRACT_MIN, EXTRACT_MAX, 1.0D, EXTRACT_MAX);

        // NORTH (2): z 0..5/16
        BOX_ARMS[ForgeDirection.NORTH.ordinal()] = AxisAlignedBB
            .getBoundingBox(CORE_MIN, CORE_MIN, 0.0D, CORE_MAX, CORE_MAX, CORE_MIN);
        BOX_EXTRACTS[ForgeDirection.NORTH.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, EXTRACT_MIN, 0.0D, EXTRACT_MAX, EXTRACT_MAX, EXTRACT_THICK);
        BOX_ARM_COMBINED_EXTRACT[ForgeDirection.NORTH.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, EXTRACT_MIN, 0.0D, EXTRACT_MAX, EXTRACT_MAX, CORE_MIN);

        // SOUTH (3): z 11/16..1
        BOX_ARMS[ForgeDirection.SOUTH.ordinal()] = AxisAlignedBB
            .getBoundingBox(CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX, CORE_MAX, 1.0D);
        BOX_EXTRACTS[ForgeDirection.SOUTH.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, EXTRACT_MIN, 1.0D - EXTRACT_THICK, EXTRACT_MAX, EXTRACT_MAX, 1.0D);
        BOX_ARM_COMBINED_EXTRACT[ForgeDirection.SOUTH.ordinal()] = AxisAlignedBB
            .getBoundingBox(EXTRACT_MIN, EXTRACT_MIN, CORE_MAX, EXTRACT_MAX, EXTRACT_MAX, 1.0D);

        // WEST (4): x 0..5/16
        BOX_ARMS[ForgeDirection.WEST.ordinal()] = AxisAlignedBB
            .getBoundingBox(0.0D, CORE_MIN, CORE_MIN, CORE_MIN, CORE_MAX, CORE_MAX);
        BOX_EXTRACTS[ForgeDirection.WEST.ordinal()] = AxisAlignedBB
            .getBoundingBox(0.0D, EXTRACT_MIN, EXTRACT_MIN, EXTRACT_THICK, EXTRACT_MAX, EXTRACT_MAX);
        BOX_ARM_COMBINED_EXTRACT[ForgeDirection.WEST.ordinal()] = AxisAlignedBB
            .getBoundingBox(0.0D, EXTRACT_MIN, EXTRACT_MIN, CORE_MIN, EXTRACT_MAX, EXTRACT_MAX);

        // EAST (5): x 11/16..1
        BOX_ARMS[ForgeDirection.EAST.ordinal()] = AxisAlignedBB
            .getBoundingBox(CORE_MAX, CORE_MIN, CORE_MIN, 1.0D, CORE_MAX, CORE_MAX);
        BOX_EXTRACTS[ForgeDirection.EAST.ordinal()] = AxisAlignedBB
            .getBoundingBox(1.0D - EXTRACT_THICK, EXTRACT_MIN, EXTRACT_MIN, 1.0D, EXTRACT_MAX, EXTRACT_MAX);
        BOX_ARM_COMBINED_EXTRACT[ForgeDirection.EAST.ordinal()] = AxisAlignedBB
            .getBoundingBox(CORE_MAX, EXTRACT_MIN, EXTRACT_MIN, 1.0D, EXTRACT_MAX, EXTRACT_MAX);
    }

    @SideOnly(Side.CLIENT)
    private IIcon[] icons;

    public PipeBlock() {
        super(Material.iron);
        setHardness(0.5F);
        setResistance(5.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 0);
        setBlockName(PipezMod.MODID + ".pipe");
        setCreativeTab(ModCreativeTabs.TAB_PIPEZ);
    }

    private static String[] buildVariantNames() {
        String[] names = new String[VARIANT_COUNT];
        names[ITEM] = "item_pipe";
        names[FLUID] = "fluid_pipe";
        names[ENERGY] = "energy_pipe";
        names[UNIVERSAL] = "universal_pipe";
        EuTier[] tiers = EuTier.values();
        for (int i = 0; i < tiers.length; i++) {
            names[EU_START + i] = tiers[i].getBlockName();
        }
        return names;
    }

    public static int getVariant(int meta) {
        int variant = meta & VARIANT_MASK;
        return variant >= 0 && variant < VARIANT_COUNT ? variant : ITEM;
    }

    public static String getVariantName(int meta) {
        return VARIANT_NAMES[getVariant(meta)];
    }

    public static boolean isEuVariant(int meta) {
        int variant = getVariant(meta);
        return variant >= EU_START && variant < VARIANT_COUNT;
    }

    @Nullable
    public static EuTier getEuTier(int meta) {
        int variant = getVariant(meta);
        if (variant >= EU_START && variant < VARIANT_COUNT) {
            return EuTier.values()[variant - EU_START];
        }
        return null;
    }

    public static int getMetaForEuTier(EuTier tier) {
        return EU_START + tier.ordinal();
    }

    public static boolean hasDataTileEntity(int meta) {
        return isEuVariant(meta) || (meta & HAS_DATA_BIT) != 0;
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        icons = new IIcon[VARIANT_COUNT];
        for (int i = 0; i < VARIANT_COUNT; i++) {
            icons[i] = reg.registerIcon(PipezMod.MODID + ":" + VARIANT_NAMES[i]);
        }
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int side, int meta) {
        if (icons == null) {
            return null;
        }
        return icons[getVariant(meta)];
    }

    @Override
    @SideOnly(Side.CLIENT)
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void getSubBlocks(Item item, CreativeTabs tab, List list) {
        for (int i = 0; i < VARIANT_COUNT; i++) {
            list.add(new ItemStack(item, 1, i));
        }
    }

    @Override
    public int damageDropped(int meta) {
        return getVariant(meta);
    }

    @Override
    public int getDamageValue(World world, int x, int y, int z) {
        return getVariant(world.getBlockMetadata(x, y, z));
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return CommonProxy.pipeRenderId;
    }

    @Override
    public boolean hasTileEntity(int metadata) {
        return hasDataTileEntity(metadata);
    }

    @Nullable
    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        if (!hasTileEntity(metadata)) {
            return null;
        }
        int variant = getVariant(metadata);
        if (variant >= EU_START) {
            return new EuPipeTileEntity();
        }
        switch (variant) {
            case ITEM:
                return new ItemPipeTileEntity();
            case FLUID:
                return new FluidPipeTileEntity();
            case ENERGY:
                return new EnergyPipeTileEntity();
            case UNIVERSAL:
                return new UniversalPipeTileEntity();
            default:
                return new ItemPipeTileEntity();
        }
    }

    @Nullable
    public PipeTileEntity getTileEntity(IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        if (!hasTileEntity(meta)) {
            return null;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof PipeTileEntity pipeTe) {
            return pipeTe;
        }
        return null;
    }

    public boolean isExtracting(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        return pipe != null && pipe.isExtracting(side);
    }

    public boolean isDisconnected(IBlockAccess world, int x, int y, int z, ForgeDirection side) {
        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        return pipe != null && pipe.isDisconnected(side);
    }

    public void setHasData(World world, int x, int y, int z, boolean hasData) {
        int meta = world.getBlockMetadata(x, y, z);
        if (isEuVariant(meta)) {
            if (world.getTileEntity(x, y, z) == null) {
                TileEntity te = createTileEntity(world, meta);
                if (te != null) {
                    world.setTileEntity(x, y, z, te);
                }
            }
            world.markBlockForUpdate(x, y, z);
            return;
        }
        int variant = getVariant(meta);
        int newMeta = hasData ? (variant | HAS_DATA_BIT) : variant;
        if (meta != newMeta) {
            world.setBlockMetadataWithNotify(x, y, z, newMeta, 3);
        }
        if (hasData) {
            if (world.getTileEntity(x, y, z) == null) {
                TileEntity te = createTileEntity(world, newMeta);
                if (te != null) {
                    world.setTileEntity(x, y, z, te);
                }
            }
        } else {
            world.removeTileEntity(x, y, z);
        }
        world.markBlockForUpdate(x, y, z);
    }

    public void setExtracting(World world, int x, int y, int z, ForgeDirection side, boolean extracting) {
        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        if (pipe == null) {
            if (extracting) {
                setHasData(world, x, y, z, true);
                pipe = getTileEntity(world, x, y, z);
                if (pipe != null) {
                    pipe.setExtracting(side, true);
                }
            }
        } else {
            pipe.setExtracting(side, extracting);
            if (!pipe.hasReasonToStay()) {
                setHasData(world, x, y, z, false);
            }
        }
        world.markBlockForUpdate(x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, this);
        if (isEuVariant(world.getBlockMetadata(x, y, z))) {
            GregTechUtils.notifyGtCableUpdate(world, x, y, z);
        }
    }

    public void setDisconnected(World world, int x, int y, int z, ForgeDirection side, boolean disconnected) {
        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        if (pipe == null) {
            if (disconnected) {
                setHasData(world, x, y, z, true);
                pipe = getTileEntity(world, x, y, z);
                if (pipe != null) {
                    pipe.setDisconnected(side, true);
                }
            }
        } else {
            pipe.setDisconnected(side, disconnected);
            if (!pipe.hasReasonToStay()) {
                setHasData(world, x, y, z, false);
            }
        }
        world.markBlockForUpdate(x, y, z);
        world.notifyBlocksOfNeighborChange(x, y, z, this);
        if (isEuVariant(world.getBlockMetadata(x, y, z))) {
            GregTechUtils.notifyGtCableUpdate(world, x, y, z);
        }
    }

    public boolean isConnected(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        if (facing == ForgeDirection.UNKNOWN) {
            return false;
        }
        if (!isAbleToConnect(world, x, y, z, facing)) {
            return false;
        }
        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        if (pipe != null && pipe.isDisconnected(facing)) {
            return false;
        }
        PipeTileEntity other = getTileEntity(world, x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        return other == null || !other.isDisconnected(facing.getOpposite());
    }

    public boolean isAbleToConnect(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        return isPipe(world, x, y, z, facing) || canConnectTo(world, x, y, z, facing);
    }

    public boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        TileEntity te = world.getTileEntity(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        if (te == null || te instanceof PipeTileEntity) {
            return false;
        }
        ForgeDirection opposite = facing.getOpposite();
        int variant = getVariant(world.getBlockMetadata(x, y, z));
        if (variant >= EU_START) {
            return GregTechUtils.canConnectEu(te, opposite);
        }
        switch (variant) {
            case ITEM:
                return canConnectItem(te, opposite);
            case FLUID:
                return canConnectFluid(te, opposite);
            case ENERGY:
                return RfUtils.canConnectEnergy(te, opposite);
            case UNIVERSAL:
                return canConnectItem(te, opposite) || canConnectFluid(te, opposite)
                    || RfUtils.canConnectEnergy(te, opposite);
            default:
                return false;
        }
    }

    public static boolean canConnectItem(TileEntity te, ForgeDirection side) {
        if (te instanceof PipeTileEntity) {
            return false;
        }
        if (GregTechUtils.isGregTechTileEntity(te)) {
            return te instanceof IInventory && GregTechUtils.canConnectItem(te, side);
        }
        return te instanceof IInventory || Capabilities.getCapability(te, ItemSink.class, side) != null;
    }

    public static boolean canConnectFluid(TileEntity te, ForgeDirection side) {
        if (!(te instanceof IFluidHandler) || te instanceof PipeTileEntity) {
            return false;
        }
        if (GregTechUtils.isGregTechTileEntity(te)) {
            return GregTechUtils.canConnectFluid(te, side);
        }
        return true;
    }

    public boolean isPipe(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        int nx = x + facing.offsetX;
        int ny = y + facing.offsetY;
        int nz = z + facing.offsetZ;
        if (world.getBlock(nx, ny, nz) != this) {
            return false;
        }
        return getVariant(world.getBlockMetadata(x, y, z)) == getVariant(world.getBlockMetadata(nx, ny, nz));
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        PipeTileEntity.markPipesDirty(world, x, y, z);
        if (isEuVariant(world.getBlockMetadata(x, y, z))) {
            GregTechUtils.notifyGtCableUpdate(world, x, y, z);
        }
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof UpgradeTileEntity upgradeTe) {
            upgradeTe.dropAllUpgrades();
        }
        super.breakBlock(world, x, y, z, block, meta);
        PipeTileEntity.markPipesDirtyAround(world, x, y, z);
        if (isEuVariant(meta)) {
            GregTechUtils.notifyGtCableUpdate(world, x, y, z);
        }
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        super.onNeighborBlockChange(world, x, y, z, neighbor);
        PipeTileEntity.markPipesDirty(world, x, y, z);
        world.markBlockForUpdate(x, y, z);
    }

    public boolean onWrenchClicked(World world, int x, int y, int z, EntityPlayer player, int faceHit,
        @Nullable ForgeDirection side) {
        if (!player.isSneaking()) {
            return false;
        }
        if (world.isRemote) {
            return true;
        }
        if (side != null && side != ForgeDirection.UNKNOWN) {
            if (!isPipe(world, x, y, z, side)) {
                boolean extracting = isExtracting(world, x, y, z, side);
                if (extracting) {
                    setExtracting(world, x, y, z, side, false);
                    setDisconnected(world, x, y, z, side, true);
                } else {
                    setExtracting(world, x, y, z, side, true);
                    setDisconnected(world, x, y, z, side, false);
                }
            } else {
                setDisconnected(world, x, y, z, side, true);
            }
        } else {
            // Core clicked: reconnect faceHit side
            ForgeDirection reconnectSide = ForgeDirection.getOrientation(faceHit);
            if (reconnectSide != ForgeDirection.UNKNOWN) {
                int nx = x + reconnectSide.offsetX;
                int ny = y + reconnectSide.offsetY;
                int nz = z + reconnectSide.offsetZ;
                if (!isPipe(world, x, y, z, reconnectSide)) {
                    setExtracting(world, x, y, z, reconnectSide, false);
                    if (isAbleToConnect(world, x, y, z, reconnectSide)) {
                        setDisconnected(world, x, y, z, reconnectSide, false);
                    }
                } else {
                    setDisconnected(world, x, y, z, reconnectSide, false);
                    setDisconnected(world, nx, ny, nz, reconnectSide.getOpposite(), false);
                }
            }
        }

        PipeTileEntity.markPipesDirty(world, x, y, z);
        return true;
    }

    public boolean onPipeSideForceActivated(World world, int x, int y, int z, EntityPlayer player, int faceHit,
        @Nullable ForgeDirection side) {
        ItemStack heldItem = player.getHeldItem();
        if (WrenchItem.isWrench(heldItem)) {
            return onWrenchClicked(world, x, y, z, player, faceHit, side);
        }
        if (heldItem != null && heldItem.getItem() instanceof UpgradeItem
            && player.isSneaking()
            && side != null
            && side != ForgeDirection.UNKNOWN) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (!(te instanceof UpgradeTileEntity upgradeTe)) {
                return false;
            }
            if (!upgradeTe.isExtracting(side)) {
                return false;
            }
            if (world.isRemote) {
                return true;
            }
            ItemStack toInsert = heldItem.copy();
            toInsert.stackSize = 1;
            ItemStack oldUpgrade = upgradeTe.setUpgradeItem(side, toInsert);
            if (!player.capabilities.isCreativeMode) {
                heldItem.stackSize--;
                if (heldItem.stackSize <= 0) {
                    player.inventory.setInventorySlotContents(player.inventory.currentItem, oldUpgrade);
                } else if (oldUpgrade != null) {
                    if (!player.inventory.addItemStackToInventory(oldUpgrade)) {
                        player.dropPlayerItemWithRandomChoice(oldUpgrade, false);
                    }
                }
            } else if (oldUpgrade != null) {
                if (!player.inventory.addItemStackToInventory(oldUpgrade)) {
                    player.dropPlayerItemWithRandomChoice(oldUpgrade, false);
                }
            }
            player.inventoryContainer.detectAndSendChanges();
            return true;
        }
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int faceHit, float hitX,
        float hitY, float hitZ) {
        ForgeDirection side = getSelectionSide(world, x, y, z, hitX, hitY, hitZ);
        if (onPipeSideForceActivated(world, x, y, z, player, faceHit, side)) {
            return true;
        }
        if (side != null && side != ForgeDirection.UNKNOWN && isExtracting(world, x, y, z, side)) {
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof PipeLogicTileEntity pipeLogic) {
                if (!world.isRemote) {
                    GuiFactories.sidedTileEntity()
                        .open(player, pipeLogic, side);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
        double minX = CORE_MIN;
        double minY = CORE_MIN;
        double minZ = CORE_MIN;
        double maxX = CORE_MAX;
        double maxY = CORE_MAX;
        double maxZ = CORE_MAX;

        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (!isConnected(world, x, y, z, dir)) {
                continue;
            }
            AxisAlignedBB box = (pipe != null && pipe.isExtracting(dir)) ? BOX_ARM_COMBINED_EXTRACT[dir.ordinal()]
                : BOX_ARMS[dir.ordinal()];
            minX = Math.min(minX, box.minX);
            minY = Math.min(minY, box.minY);
            minZ = Math.min(minZ, box.minZ);
            maxX = Math.max(maxX, box.maxX);
            maxY = Math.max(maxY, box.maxY);
            maxZ = Math.max(maxZ, box.maxZ);
        }
        setBlockBounds((float) minX, (float) minY, (float) minZ, (float) maxX, (float) maxY, (float) maxZ);
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(
            (float) CORE_MIN,
            (float) CORE_MIN,
            (float) CORE_MIN,
            (float) CORE_MAX,
            (float) CORE_MAX,
            (float) CORE_MAX);
    }

    @Override
    @SuppressWarnings({ "unchecked", "rawtypes" })
    public void addCollisionBoxesToList(World world, int x, int y, int z, AxisAlignedBB mask, List list,
        Entity entity) {
        List<AxisAlignedBB> boxes = getActiveBoxes(world, x, y, z);
        for (AxisAlignedBB localBox : boxes) {
            AxisAlignedBB worldBox = localBox.getOffsetBoundingBox(x, y, z);
            if (mask.intersectsWith(worldBox)) {
                list.add(worldBox);
            }
        }
    }

    public List<AxisAlignedBB> getActiveBoxes(IBlockAccess world, int x, int y, int z) {
        List<AxisAlignedBB> boxes = new ArrayList<>(8);
        boxes.add(BOX_CORE);
        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (isConnected(world, x, y, z, dir)) {
                boxes.add(BOX_ARMS[dir.ordinal()]);
                if (pipe != null && pipe.isExtracting(dir)) {
                    boxes.add(BOX_EXTRACTS[dir.ordinal()]);
                }
            }
        }
        return boxes;
    }

    @Override
    public MovingObjectPosition collisionRayTrace(World world, int x, int y, int z, Vec3 start, Vec3 end) {
        Vec3 localStart = start.addVector(-x, -y, -z);
        Vec3 localEnd = end.addVector(-x, -y, -z);

        MovingObjectPosition closest = null;
        double closestDist = Double.MAX_VALUE;
        int closestSubHit = -1;

        MovingObjectPosition coreHit = BOX_CORE.calculateIntercept(localStart, localEnd);
        if (coreHit != null) {
            double d = coreHit.hitVec.squareDistanceTo(localStart);
            if (d < closestDist) {
                closestDist = d;
                closest = coreHit;
                closestSubHit = -1;
            }
        }

        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (!isConnected(world, x, y, z, dir)) {
                continue;
            }
            int ord = dir.ordinal();
            MovingObjectPosition armHit = BOX_ARMS[ord].calculateIntercept(localStart, localEnd);
            if (armHit != null) {
                double d = armHit.hitVec.squareDistanceTo(localStart);
                if (d < closestDist) {
                    closestDist = d;
                    closest = armHit;
                    closestSubHit = ord;
                }
            }
            if (pipe != null && pipe.isExtracting(dir)) {
                MovingObjectPosition extHit = BOX_EXTRACTS[ord].calculateIntercept(localStart, localEnd);
                if (extHit != null) {
                    double d = extHit.hitVec.squareDistanceTo(localStart);
                    if (d < closestDist) {
                        closestDist = d;
                        closest = extHit;
                        closestSubHit = ord;
                    }
                }
            }
        }

        if (closest == null) {
            return null;
        }
        MovingObjectPosition result = new MovingObjectPosition(
            x,
            y,
            z,
            closest.sideHit,
            closest.hitVec.addVector(x, y, z));
        result.subHit = closestSubHit;
        return result;
    }

    @Nullable
    public ForgeDirection getSelectionSide(IBlockAccess world, int x, int y, int z, double localX, double localY,
        double localZ) {
        ForgeDirection selected = null;
        double shortest = distanceSqToBox(BOX_CORE, localX, localY, localZ);

        PipeTileEntity pipe = getTileEntity(world, x, y, z);
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            if (!isConnected(world, x, y, z, dir)) {
                continue;
            }
            int ord = dir.ordinal();
            double d = distanceSqToBox(BOX_ARMS[ord], localX, localY, localZ);
            if (d < shortest) {
                shortest = d;
                selected = dir;
            }
            if (pipe != null && pipe.isExtracting(dir)) {
                double de = distanceSqToBox(BOX_EXTRACTS[ord], localX, localY, localZ);
                if (de < shortest) {
                    shortest = de;
                    selected = dir;
                }
            }
        }
        return selected;
    }

    @Nullable
    public ForgeDirection getSelectionSideFromHit(IBlockAccess world, int x, int y, int z,
        @Nullable MovingObjectPosition hit) {
        if (hit == null || hit.typeOfHit != MovingObjectPosition.MovingObjectType.BLOCK) {
            return null;
        }
        if (hit.subHit >= 0 && hit.subHit < 6) {
            return ForgeDirection.getOrientation(hit.subHit);
        }
        if (hit.hitVec != null) {
            return getSelectionSide(
                world,
                x,
                y,
                z,
                hit.hitVec.xCoord - x,
                hit.hitVec.yCoord - y,
                hit.hitVec.zCoord - z);
        }
        return null;
    }

    private static double distanceSqToBox(AxisAlignedBB box, double x, double y, double z) {
        double dx = clampDistance(x, box.minX, box.maxX);
        double dy = clampDistance(y, box.minY, box.maxY);
        double dz = clampDistance(z, box.minZ, box.maxZ);
        return dx * dx + dy * dy + dz * dz;
    }

    private static double clampDistance(double val, double min, double max) {
        if (val < min) {
            return min - val;
        }
        if (val > max) {
            return val - max;
        }
        return 0.0D;
    }
}
