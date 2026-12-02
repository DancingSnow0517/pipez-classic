package de.maxhenkel.pipez.gui;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.Slot;
import net.minecraft.item.ItemStack;

import de.maxhenkel.pipez.items.UpgradeItem;

public class UpgradeSlot extends Slot {

    public UpgradeSlot(IInventory inventory, int slotIndex, int x, int y) {
        super(inventory, slotIndex, x, y);
    }

    @Override
    public boolean isItemValid(ItemStack stack) {
        return stack != null && stack.getItem() instanceof UpgradeItem;
    }

    @Override
    public int getSlotStackLimit() {
        return 1;
    }
}
