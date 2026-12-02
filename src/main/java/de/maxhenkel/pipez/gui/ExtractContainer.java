package de.maxhenkel.pipez.gui;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.items.UpgradeItem;

public class ExtractContainer extends Container implements IPipeContainer {

    private final PipeLogicTileEntity pipe;
    private final ForgeDirection side;
    private final int index;

    public ExtractContainer(InventoryPlayer playerInventory, PipeLogicTileEntity pipe, ForgeDirection side, int index) {
        this.pipe = pipe;
        this.side = side;
        this.index = index;

        addSlotToContainer(new UpgradeSlot(pipe.getUpgradeInventory(), side.ordinal(), 9, 81));

        // Player inventory (offset +30 -> y = 114..168, hotbar y = 172)
        int invOffset = 30;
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

    @Override
    public boolean canInteractWith(EntityPlayer player) {
        return !pipe.isInvalid() && pipe.isExtracting(side)
            && player.getDistanceSq(pipe.xCoord + 0.5D, pipe.yCoord + 0.5D, pipe.zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public ItemStack transferStackInSlot(EntityPlayer player, int slotIndex) {
        ItemStack result = null;
        Slot slot = (Slot) inventorySlots.get(slotIndex);
        if (slot != null && slot.getHasStack()) {
            ItemStack slotStack = slot.getStack();
            result = slotStack.copy();
            if (slotIndex == 0) {
                if (!mergeItemStack(slotStack, 1, 37, true)) {
                    return null;
                }
            } else if (slotStack.getItem() instanceof UpgradeItem) {
                if (!mergeItemStack(slotStack, 0, 1, false)) {
                    return null;
                }
            } else if (slotIndex >= 1 && slotIndex < 28) {
                if (!mergeItemStack(slotStack, 28, 37, false)) {
                    return null;
                }
            } else if (slotIndex >= 28 && slotIndex < 37) {
                if (!mergeItemStack(slotStack, 1, 28, false)) {
                    return null;
                }
            }
            if (slotStack.stackSize == 0) {
                slot.putStack(null);
            } else {
                slot.onSlotChanged();
            }
            if (slotStack.stackSize == result.stackSize) {
                return null;
            }
            slot.onPickupFromSlot(player, slotStack);
        }
        return result;
    }
}
