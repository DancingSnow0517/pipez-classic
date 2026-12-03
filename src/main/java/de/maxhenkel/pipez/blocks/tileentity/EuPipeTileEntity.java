package de.maxhenkel.pipez.blocks.tileentity;

import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.types.EuPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;

public class EuPipeTileEntity extends PipeLogicTileEntity {

    public EuPipeTileEntity() {
        super(new PipeType<?>[] { EuPipeType.INSTANCE });
    }

    @Override
    public boolean canUpdate() {
        return false;
    }

    public EuTier getTier() {
        EuTier tier = PipeBlock.getEuTier(getBlockMetadata());
        return tier != null ? tier : EuTier.LV;
    }

    @Override
    public boolean hasReasonToStay() {
        return true;
    }
}
