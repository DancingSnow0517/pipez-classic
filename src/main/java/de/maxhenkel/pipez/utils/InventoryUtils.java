package de.maxhenkel.pipez.utils;

import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.block.Block;
import net.minecraft.block.BlockChest;
import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

public final class InventoryUtils {

    private InventoryUtils() {}

    @Nullable
    public static IInventory getInventory(IBlockAccess world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof IInventory)) {
            return null;
        }
        if (te instanceof TileEntityChest && world instanceof World) {
            Block block = world.getBlock(x, y, z);
            if (block instanceof BlockChest) {
                IInventory chestInv = getChestInventory((World) world, x, y, z, (TileEntityChest) te);
                if (chestInv != null) {
                    return chestInv;
                }
            }
        }
        return (IInventory) te;
    }

    private static IInventory getChestInventory(World world, int x, int y, int z, TileEntityChest chest) {
        Block block = world.getBlock(x, y, z);
        if (world.getBlock(x - 1, y, z) == block) {
            TileEntity other = world.getTileEntity(x - 1, y, z);
            if (other instanceof TileEntityChest) {
                return new InventoryLargeChest("container.chestDouble", (TileEntityChest) other, chest);
            }
        }
        if (world.getBlock(x + 1, y, z) == block) {
            TileEntity other = world.getTileEntity(x + 1, y, z);
            if (other instanceof TileEntityChest) {
                return new InventoryLargeChest("container.chestDouble", chest, (TileEntityChest) other);
            }
        }
        if (world.getBlock(x, y, z - 1) == block) {
            TileEntity other = world.getTileEntity(x, y, z - 1);
            if (other instanceof TileEntityChest) {
                return new InventoryLargeChest("container.chestDouble", (TileEntityChest) other, chest);
            }
        }
        if (world.getBlock(x, y, z + 1) == block) {
            TileEntity other = world.getTileEntity(x, y, z + 1);
            if (other instanceof TileEntityChest) {
                return new InventoryLargeChest("container.chestDouble", chest, (TileEntityChest) other);
            }
        }
        return chest;
    }

    public static int[] getAccessibleSlots(IInventory inv, ForgeDirection side) {
        if (inv instanceof ISidedInventory) {
            int[] slots = ((ISidedInventory) inv).getAccessibleSlotsFromSide(side.ordinal());
            return slots != null ? slots : new int[0];
        }
        int size = inv.getSizeInventory();
        int[] slots = new int[size];
        for (int i = 0; i < size; i++) {
            slots[i] = i;
        }
        return slots;
    }

    public static boolean canExtract(IInventory inv, int slot, ItemStack stack, ForgeDirection side) {
        if (inv instanceof ISidedInventory) {
            return ((ISidedInventory) inv).canExtractItem(slot, stack, side.ordinal());
        }
        return true;
    }

    public static boolean canInsert(IInventory inv, int slot, ItemStack stack, ForgeDirection side) {
        if (!inv.isItemValidForSlot(slot, stack)) {
            return false;
        }
        if (inv instanceof ISidedInventory) {
            return ((ISidedInventory) inv).canInsertItem(slot, stack, side.ordinal());
        }
        return true;
    }

    public static boolean isFull(IInventory inv, ForgeDirection side) {
        int[] slots = getAccessibleSlots(inv, side);
        int invLimit = inv.getInventoryStackLimit();
        for (int slot : slots) {
            ItemStack stack = inv.getStackInSlot(slot);
            if (stack == null) {
                return false;
            }
            if (stack.stackSize < Math.min(stack.getMaxStackSize(), invLimit)) {
                return false;
            }
        }
        return true;
    }

    public static boolean areStacksStackable(ItemStack a, ItemStack b) {
        if (a == null || b == null) {
            return false;
        }
        if (a.getItem() != b.getItem()) {
            return false;
        }
        if (a.getItemDamage() != b.getItemDamage()) {
            return false;
        }
        return ItemStack.areItemStackTagsEqual(a, b);
    }

    /**
     * Moves up to {@code maxAmount} items matching {@code predicate} from {@code source} to {@code destination}.
     *
     * @return total number of items actually moved
     */
    public static int moveItems(IInventory source, ForgeDirection sourceSide, IInventory destination,
        ForgeDirection destSide, Predicate<ItemStack> predicate, int maxAmount) {
        if (maxAmount <= 0) {
            return 0;
        }
        int[] sourceSlots = getAccessibleSlots(source, sourceSide);
        int[] destSlots = getAccessibleSlots(destination, destSide);
        if (sourceSlots.length == 0 || destSlots.length == 0) {
            return 0;
        }

        int remaining = maxAmount;
        int totalMoved = 0;

        for (int srcSlot : sourceSlots) {
            if (remaining <= 0) {
                break;
            }
            ItemStack srcStack = source.getStackInSlot(srcSlot);
            if (srcStack == null || srcStack.stackSize <= 0) {
                continue;
            }
            if (!canExtract(source, srcSlot, srcStack, sourceSide)) {
                continue;
            }
            if (!predicate.test(srcStack)) {
                continue;
            }

            int toMove = Math.min(remaining, srcStack.stackSize);
            ItemStack candidate = srcStack.copy();
            candidate.stackSize = toMove;

            int inserted = insertStack(destination, destSide, destSlots, candidate);
            if (inserted > 0) {
                source.decrStackSize(srcSlot, inserted);
                remaining -= inserted;
                totalMoved += inserted;
            }
        }

        if (totalMoved > 0) {
            source.markDirty();
            destination.markDirty();
        }
        return totalMoved;
    }

    private static int insertStack(IInventory destination, ForgeDirection destSide, int[] destSlots,
        ItemStack toInsert) {
        int originalAmount = toInsert.stackSize;
        int remaining = originalAmount;
        int invLimit = destination.getInventoryStackLimit();
        int maxStackSize = Math.min(toInsert.getMaxStackSize(), invLimit);

        // Pass 1: merge into existing partial stacks
        for (int dstSlot : destSlots) {
            if (remaining <= 0) {
                break;
            }
            ItemStack existing = destination.getStackInSlot(dstSlot);
            if (existing == null || existing.stackSize >= maxStackSize) {
                continue;
            }
            if (!areStacksStackable(existing, toInsert)) {
                continue;
            }
            if (!canInsert(destination, dstSlot, toInsert, destSide)) {
                continue;
            }
            int canAdd = Math.min(remaining, maxStackSize - existing.stackSize);
            if (canAdd > 0) {
                existing.stackSize += canAdd;
                destination.setInventorySlotContents(dstSlot, existing);
                remaining -= canAdd;
            }
        }

        // Pass 2: place into empty slots
        for (int dstSlot : destSlots) {
            if (remaining <= 0) {
                break;
            }
            ItemStack existing = destination.getStackInSlot(dstSlot);
            if (existing != null) {
                continue;
            }
            if (!canInsert(destination, dstSlot, toInsert, destSide)) {
                continue;
            }
            int canPlace = Math.min(remaining, maxStackSize);
            if (canPlace > 0) {
                ItemStack placed = toInsert.copy();
                placed.stackSize = canPlace;
                destination.setInventorySlotContents(dstSlot, placed);
                remaining -= canPlace;
            }
        }

        return originalAmount - remaining;
    }
}
