package de.maxhenkel.pipez.utils;

import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.inventory.IInventory;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.inventory.InventoryLargeChest;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.tileentity.TileEntityChest;
import net.minecraft.world.IBlockAccess;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;

public final class InventoryUtils {

    private static final int[] EMPTY_SLOTS = new int[0];
    private static final int MAX_CACHED_SLOTS = 256;
    private static final int[][] SEQUENTIAL_SLOT_CACHE = new int[MAX_CACHED_SLOTS + 1][];

    static {
        SEQUENTIAL_SLOT_CACHE[0] = EMPTY_SLOTS;
    }

    private InventoryUtils() {}

    @Nullable
    public static IInventory getInventory(IBlockAccess world, int x, int y, int z) {
        return fromTileEntity(world.getTileEntity(x, y, z));
    }

    @Nullable
    public static IInventory fromTileEntity(@Nullable TileEntity te) {
        if (!(te instanceof IInventory) || te instanceof PipeTileEntity) {
            return null;
        }
        if (te instanceof TileEntityChest) {
            return getChestInventory((TileEntityChest) te);
        }
        return (IInventory) te;
    }

    private static IInventory getChestInventory(TileEntityChest chest) {
        if (chest.getWorldObj() != null) {
            chest.checkForAdjacentChests();
        }
        if (chest.adjacentChestXNeg != null && !chest.adjacentChestXNeg.isInvalid()) {
            return new InventoryLargeChest("container.chestDouble", chest.adjacentChestXNeg, chest);
        }
        if (chest.adjacentChestXPos != null && !chest.adjacentChestXPos.isInvalid()) {
            return new InventoryLargeChest("container.chestDouble", chest, chest.adjacentChestXPos);
        }
        if (chest.adjacentChestZNeg != null && !chest.adjacentChestZNeg.isInvalid()) {
            return new InventoryLargeChest("container.chestDouble", chest.adjacentChestZNeg, chest);
        }
        if (chest.adjacentChestZPos != null && !chest.adjacentChestZPos.isInvalid()) {
            return new InventoryLargeChest("container.chestDouble", chest, chest.adjacentChestZPos);
        }
        return chest;
    }

    public static int[] getAccessibleSlots(IInventory inv, ForgeDirection side) {
        if (inv instanceof ISidedInventory) {
            int[] slots = ((ISidedInventory) inv).getAccessibleSlotsFromSide(side.ordinal());
            return slots != null ? slots : EMPTY_SLOTS;
        }
        int size = inv.getSizeInventory();
        if (size <= 0) {
            return EMPTY_SLOTS;
        }
        if (size <= MAX_CACHED_SLOTS) {
            int[] cached = SEQUENTIAL_SLOT_CACHE[size];
            if (cached == null) {
                cached = new int[size];
                for (int i = 0; i < size; i++) {
                    cached[i] = i;
                }
                SEQUENTIAL_SLOT_CACHE[size] = cached;
            }
            return cached;
        }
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
        return isFull(inv, getAccessibleSlots(inv, side));
    }

    public static boolean isFull(IInventory inv, int[] slots) {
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

    public static int countExtractableItems(IInventory source, ForgeDirection sourceSide, int[] sourceSlots,
        int limit) {
        if (limit <= 0 || sourceSlots.length == 0) {
            return 0;
        }
        int total = 0;
        for (int srcSlot : sourceSlots) {
            ItemStack stack = source.getStackInSlot(srcSlot);
            if (stack == null || stack.stackSize <= 0) {
                continue;
            }
            if (!canExtract(source, srcSlot, stack, sourceSide)) {
                continue;
            }
            if (stack.stackSize >= limit - total) {
                return limit;
            }
            total += stack.stackSize;
        }
        return total;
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
     * Marks an inventory dirty unless its slot mutation methods already call {@link IInventory#markDirty()}.
     */
    public static void markDirtyIfNeeded(IInventory inv) {
        Class<?> cls = inv.getClass();
        if (cls == TileEntityChest.class || cls == InventoryLargeChest.class) {
            return;
        }
        inv.markDirty();
    }

    /**
     * Moves up to {@code maxAmount} items matching {@code predicate} from {@code source} to {@code destination}.
     *
     * @return total number of items actually moved
     */
    public static int moveItems(IInventory source, ForgeDirection sourceSide, IInventory destination,
        ForgeDirection destSide, @Nullable Predicate<ItemStack> predicate, int maxAmount) {
        if (maxAmount <= 0) {
            return 0;
        }
        int[] sourceSlots = getAccessibleSlots(source, sourceSide);
        int[] destSlots = getAccessibleSlots(destination, destSide);
        int moved = moveItemsNoDirty(
            source,
            sourceSide,
            sourceSlots,
            destination,
            destSide,
            destSlots,
            predicate,
            maxAmount);
        if (moved > 0) {
            markDirtyIfNeeded(source);
            markDirtyIfNeeded(destination);
        }
        return moved;
    }

    /**
     * Moves up to {@code maxAmount} items using pre-fetched slot arrays without calling {@link IInventory#markDirty()}.
     * Callers that move items should invoke {@link #markDirtyIfNeeded(IInventory)} once per modified inventory.
     */
    public static int moveItemsNoDirty(IInventory source, ForgeDirection sourceSide, int[] sourceSlots,
        IInventory destination, ForgeDirection destSide, int[] destSlots, @Nullable Predicate<ItemStack> predicate,
        int maxAmount) {
        if (maxAmount <= 0 || sourceSlots.length == 0 || destSlots.length == 0) {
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
            if (predicate != null && !predicate.test(srcStack)) {
                continue;
            }

            int toMove = Math.min(remaining, srcStack.stackSize);
            int inserted = insertStack(destination, destSide, destSlots, srcStack, toMove);
            if (inserted > 0) {
                source.decrStackSize(srcSlot, inserted);
                remaining -= inserted;
                totalMoved += inserted;
            }
        }

        return totalMoved;
    }

    private static int insertStack(IInventory destination, ForgeDirection destSide, int[] destSlots, ItemStack template,
        int amount) {
        int remaining = amount;
        int invLimit = destination.getInventoryStackLimit();
        int maxStackSize = Math.min(template.getMaxStackSize(), invLimit);
        int firstEmptyIndex = -1;

        // Pass 1: merge into existing partial stacks while noting the first empty slot
        for (int i = 0; i < destSlots.length; i++) {
            int dstSlot = destSlots[i];
            ItemStack existing = destination.getStackInSlot(dstSlot);
            if (existing == null) {
                if (firstEmptyIndex < 0) {
                    firstEmptyIndex = i;
                }
                continue;
            }
            if (existing.stackSize >= maxStackSize) {
                continue;
            }
            if (!areStacksStackable(existing, template)) {
                continue;
            }
            if (!canInsert(destination, dstSlot, template, destSide)) {
                continue;
            }
            int canAdd = Math.min(remaining, maxStackSize - existing.stackSize);
            if (canAdd > 0) {
                existing.stackSize += canAdd;
                destination.setInventorySlotContents(dstSlot, existing);
                remaining -= canAdd;
                if (remaining <= 0) {
                    return amount;
                }
            }
        }

        // Pass 2: place into empty slots starting from the first empty slot found in Pass 1
        if (firstEmptyIndex >= 0) {
            for (int i = firstEmptyIndex; i < destSlots.length; i++) {
                int dstSlot = destSlots[i];
                ItemStack existing = destination.getStackInSlot(dstSlot);
                if (existing != null) {
                    continue;
                }
                if (!canInsert(destination, dstSlot, template, destSide)) {
                    continue;
                }
                int canPlace = Math.min(remaining, maxStackSize);
                if (canPlace > 0) {
                    ItemStack placed = template.copy();
                    placed.stackSize = canPlace;
                    destination.setInventorySlotContents(dstSlot, placed);
                    remaining -= canPlace;
                    if (remaining <= 0) {
                        return amount;
                    }
                }
            }
        }

        return amount - remaining;
    }
}
