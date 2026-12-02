package de.maxhenkel.pipez.blocks;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.AxisAlignedBB;
import net.minecraft.util.MovingObjectPosition;
import net.minecraft.util.Vec3;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.CommonProxy;
import de.maxhenkel.pipez.ModCreativeTabs;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.gui.PipezGuiHandler;
import de.maxhenkel.pipez.items.UpgradeItem;
import de.maxhenkel.pipez.items.WrenchItem;

public abstract class PipeBlock extends Block {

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

    protected PipeBlock(String name) {
        super(Material.iron);
        setHardness(0.5F);
        setResistance(5.0F);
        setStepSound(soundTypeMetal);
        setHarvestLevel("pickaxe", 0);
        setBlockName(PipezMod.MODID + "." + name);
        setBlockTextureName(PipezMod.MODID + ":" + name);
        setCreativeTab(ModCreativeTabs.TAB_PIPEZ);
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
        return metadata != 0;
    }

    @Nullable
    @Override
    public abstract TileEntity createTileEntity(World world, int metadata);

    @Nullable
    public PipeTileEntity getTileEntity(IBlockAccess world, int x, int y, int z) {
        if (world.getBlockMetadata(x, y, z) == 0) {
            return null;
        }
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof PipeTileEntity) {
            return (PipeTileEntity) te;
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
        int newMeta = hasData ? 1 : 0;
        if (world.getBlockMetadata(x, y, z) != newMeta) {
            world.setBlockMetadataWithNotify(x, y, z, newMeta, 3);
        }
        if (hasData) {
            if (world.getTileEntity(x, y, z) == null) {
                TileEntity te = createTileEntity(world, 1);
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

    public abstract boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing);

    public boolean isPipe(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        return world.getBlock(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ) == this;
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        PipeTileEntity.markPipesDirty(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof UpgradeTileEntity) {
            ((UpgradeTileEntity) te).dropAllUpgrades();
        }
        super.breakBlock(world, x, y, z, block, meta);
        PipeTileEntity.markPipesDirtyAround(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        super.onNeighborBlockChange(world, x, y, z, neighbor);
        PipeTileEntity.markPipesDirty(world, x, y, z);
        world.markBlockForUpdate(x, y, z);
    }

    @Override
    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        super.onNeighborChange(world, x, y, z, tileX, tileY, tileZ);
        if (world instanceof World) {
            PipeTileEntity.markPipesDirty((World) world, x, y, z);
            ((World) world).markBlockForUpdate(x, y, z);
        }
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
            int nx = x + side.offsetX;
            int ny = y + side.offsetY;
            int nz = z + side.offsetZ;
            if (world.getBlock(nx, ny, nz) != this) {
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
                if (world.getBlock(nx, ny, nz) != this) {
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
            if (!(te instanceof UpgradeTileEntity)) {
                return false;
            }
            UpgradeTileEntity upgradeTe = (UpgradeTileEntity) te;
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
            if (te instanceof PipeLogicTileEntity) {
                if (!world.isRemote) {
                    PipezGuiHandler.openExtractGui(player, (PipeLogicTileEntity) te, side, -1);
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
