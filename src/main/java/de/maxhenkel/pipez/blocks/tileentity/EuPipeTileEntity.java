package de.maxhenkel.pipez.blocks.tileentity;

import net.minecraft.block.Block;

import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.blocks.EuPipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.types.EuPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.utils.EuUtils;

public class EuPipeTileEntity extends PipeLogicTileEntity {

    public EuPipeTileEntity() {
        super(new PipeType<?>[] { EuPipeType.INSTANCE });
    }

    public EuTier getTier() {
        Block block = getBlockType();
        if (block instanceof EuPipeBlock) {
            return ((EuPipeBlock) block).getTier();
        }
        return EuTier.LV;
    }

    @Override
    public boolean hasReasonToStay() {
        return super.hasReasonToStay()
            || (worldObj != null && EuUtils.hasAdjacentGtCable(worldObj, xCoord, yCoord, zCoord));
    }
}
