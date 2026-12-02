package de.maxhenkel.pipez.blocks;

import net.minecraft.block.Block;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.blocks.tileentity.EuPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.utils.EuUtils;

public class EuPipeBlock extends PipeBlock {

    private final EuTier tier;

    public EuPipeBlock(EuTier tier) {
        super(tier.getBlockName());
        this.tier = tier;
    }

    public EuTier getTier() {
        return tier;
    }

    @Override
    public boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        TileEntity te = world.getTileEntity(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        if (te == null || te instanceof PipeTileEntity) {
            return false;
        }
        return EuUtils.canConnectEu(te, facing.getOpposite());
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new EuPipeTileEntity();
    }

    @Override
    public void onBlockAdded(World world, int x, int y, int z) {
        super.onBlockAdded(world, x, y, z);
        syncCableNeighborState(world, x, y, z);
        EuUtils.notifyGtCableUpdate(world, x, y, z);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        super.breakBlock(world, x, y, z, block, meta);
        EuUtils.notifyGtCableUpdate(world, x, y, z);
    }

    @Override
    public void onNeighborBlockChange(World world, int x, int y, int z, Block neighbor) {
        super.onNeighborBlockChange(world, x, y, z, neighbor);
        syncCableNeighborState(world, x, y, z);
    }

    @Override
    public void onNeighborChange(IBlockAccess world, int x, int y, int z, int tileX, int tileY, int tileZ) {
        super.onNeighborChange(world, x, y, z, tileX, tileY, tileZ);
        if (world instanceof World) {
            syncCableNeighborState((World) world, x, y, z);
        }
    }

    @Override
    public void setExtracting(World world, int x, int y, int z, ForgeDirection side, boolean extracting) {
        super.setExtracting(world, x, y, z, side, extracting);
        EuUtils.notifyGtCableUpdate(world, x, y, z);
    }

    @Override
    public void setDisconnected(World world, int x, int y, int z, ForgeDirection side, boolean disconnected) {
        super.setDisconnected(world, x, y, z, side, disconnected);
        EuUtils.notifyGtCableUpdate(world, x, y, z);
    }

    private void syncCableNeighborState(World world, int x, int y, int z) {
        if (world == null || world.isRemote) {
            return;
        }
        boolean hasCable = EuUtils.hasAdjacentGtCable(world, x, y, z);
        int meta = world.getBlockMetadata(x, y, z);
        if (hasCable && meta == 0) {
            setHasData(world, x, y, z, true);
            EuUtils.notifyGtCableUpdate(world, x, y, z);
        } else if (!hasCable && meta != 0) {
            PipeTileEntity te = getTileEntity(world, x, y, z);
            if (te != null && !te.hasReasonToStay()) {
                setHasData(world, x, y, z, false);
            }
        }
    }
}
