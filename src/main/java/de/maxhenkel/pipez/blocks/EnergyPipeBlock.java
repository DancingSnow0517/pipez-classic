package de.maxhenkel.pipez.blocks;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.tileentity.EnergyPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.utils.RfUtils;

public class EnergyPipeBlock extends PipeBlock {

    public EnergyPipeBlock() {
        super("energy_pipe");
    }

    @Override
    public boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        TileEntity te = world.getTileEntity(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        if (te == null || te instanceof PipeTileEntity) {
            return false;
        }
        return RfUtils.canConnectEnergy(te, facing.getOpposite());
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new EnergyPipeTileEntity();
    }
}
