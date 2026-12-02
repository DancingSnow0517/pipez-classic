package de.maxhenkel.pipez.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;

public class FilterContainer extends Container implements IPipeContainer {

    private final PipeLogicTileEntity pipe;
    private final ForgeDirection side;
    private final int index;
    private Filter<?, ?> filter;

    public FilterContainer(InventoryPlayer playerInventory, PipeLogicTileEntity pipe, ForgeDirection side, int index,
        Filter<?, ?> filter) {
        this.pipe = pipe;
        this.side = side;
        this.index = index;
        this.filter = filter;

        // Player inventory (offset +56 -> y = 140..194, hotbar y = 198)
        int invOffset = 56;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(
                    new Slot(playerInventory, col + row * 9 + 9, 8 + col * 18, 84 + invOffset + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(playerInventory, col, 8 + col * 18, 142 + invOffset));
        }
    }

    @Override
    public PipeLogicTileEntity getPipe() {
        return pipe;
    }

    @Override
    public ForgeDirection getSide() {
        return side;
    }

    public int getIndex() {
        return index;
    }

    public Filter<?, ?> getFilter() {
        return filter;
    }

    public void setFilter(Filter<?, ?> filter) {
        this.filter = filter;
    }

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !pipe.isInvalid() && pipe.isExtracting(side)
            && player.getDistanceSq(pipe.xCoord + 0.5D, pipe.yCoord + 0.5D, pipe.zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slotIndex) {
        return null;
    }
}
