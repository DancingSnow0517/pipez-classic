package de.maxhenkel.pipez.blocks;

import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UniversalPipeTileEntity;
import de.maxhenkel.pipez.utils.RfUtils;

public class UniversalPipeBlock extends PipeBlock {

    public UniversalPipeBlock() {
        super("universal_pipe");
    }

    @Override
    public boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        TileEntity te = world.getTileEntity(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        if (te == null || te instanceof PipeTileEntity) {
            return false;
        }
        return te instanceof IInventory || te instanceof IFluidHandler
            || RfUtils.canConnectEnergy(te, facing.getOpposite());
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new UniversalPipeTileEntity();
    }
}
