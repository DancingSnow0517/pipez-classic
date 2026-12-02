package de.maxhenkel.pipez.recipes;

import javax.annotation.Nullable;

import net.minecraft.inventory.InventoryCrafting;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;

import de.maxhenkel.pipez.items.UpgradeItem;

public class ClearNbtRecipe implements IRecipe {

    @Nullable
    private ItemStack findUpgrade(InventoryCrafting inv) {
        ItemStack found = null;
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack stack = inv.getStackInSlot(i);
            if (stack == null) {
                continue;
            }
            if (stack.getItem() instanceof UpgradeItem && hasConfigTag(stack)) {
                if (found != null) {
                    return null;
                }
                found = stack;
            } else {
                return null;
            }
        }
        return found;
    }

    public static boolean hasConfigTag(ItemStack stack) {
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null) {
            return false;
        }
        for (String key : UpgradeItem.CONFIG_KEYS) {
            if (tag.hasKey(key)) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        return findUpgrade(inv) != null;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        ItemStack source = findUpgrade(inv);
        if (source == null) {
            return null;
        }
        ItemStack copy = source.copy();
        copy.stackSize = 1;
        NBTTagCompound tag = copy.getTagCompound();
        if (tag != null) {
            for (String key : UpgradeItem.CONFIG_KEYS) {
                tag.removeTag(key);
            }
            if (tag.hasNoTags()) {
                copy.setTagCompound(null);
            }
        }
        return copy;
    }

    @Override
    public int getRecipeSize() {
        return 1;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return null;
    }
}
