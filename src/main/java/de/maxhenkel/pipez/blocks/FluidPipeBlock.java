package de.maxhenkel.pipez.blocks;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.IFluidHandler;

import de.maxhenkel.pipez.blocks.tileentity.FluidPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;

public class FluidPipeBlock extends PipeBlock {

    public FluidPipeBlock() {
        super("fluid_pipe");
    }

    @Override
    public boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        TileEntity te = world.getTileEntity(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        return te instanceof IFluidHandler && !(te instanceof PipeTileEntity);
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new FluidPipeTileEntity();
    }
}
