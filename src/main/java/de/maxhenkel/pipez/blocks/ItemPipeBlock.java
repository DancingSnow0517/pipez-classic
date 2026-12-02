package de.maxhenkel.pipez.blocks;

import net.minecraft.inventory.IInventory;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.tileentity.ItemPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;

public class ItemPipeBlock extends PipeBlock {

    public ItemPipeBlock() {
        super("item_pipe");
    }

    @Override
    public boolean canConnectTo(IBlockAccess world, int x, int y, int z, ForgeDirection facing) {
        TileEntity te = world.getTileEntity(x + facing.offsetX, y + facing.offsetY, z + facing.offsetZ);
        return te instanceof IInventory && !(te instanceof PipeTileEntity);
    }

    @Override
    public TileEntity createTileEntity(World world, int metadata) {
        return new ItemPipeTileEntity();
    }
}
