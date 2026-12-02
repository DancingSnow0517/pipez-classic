package de.maxhenkel.pipez.blocks.tileentity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.tileentity.configuration.DistributionCache;
import de.maxhenkel.pipez.blocks.tileentity.configuration.FilterCache;
import de.maxhenkel.pipez.blocks.tileentity.configuration.FilterModeCache;
import de.maxhenkel.pipez.blocks.tileentity.configuration.RedstoneModeCache;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.items.UpgradeItem;

public abstract class UpgradeTileEntity extends PipeTileEntity {

    protected final ItemStack[] upgradeInventory;
    protected final IInventory inventory;

    protected RedstoneModeCache redstoneModes;
    protected DistributionCache distributions;
    protected FilterModeCache filterModes;
    protected FilterCache filters;

    public UpgradeTileEntity() {
        super();
        upgradeInventory = new ItemStack[6];
        inventory = new UpgradeInventory();
        initCaches();
    }

    public void initCaches() {
        redstoneModes = new RedstoneModeCache(
            () -> upgradeInventory,
            PipeType::getDefaultRedstoneMode,
            this::invalidateAllCaches);
        distributions = new DistributionCache(
            () -> upgradeInventory,
            PipeType::getDefaultDistribution,
            this::invalidateAllCaches);
        filterModes = new FilterModeCache(
            () -> upgradeInventory,
            PipeType::getDefaultFilterMode,
            this::invalidateAllCaches);
        filters = new FilterCache(() -> upgradeInventory, this::invalidateAllCaches);
    }

    public void invalidateAllCaches() {
        redstoneModes.invalidate();
        distributions.invalidate();
        filterModes.invalidate();
        filters.invalidate();
        markDirty();
        syncData();
    }

    @Nullable
    public ItemStack setUpgradeItem(ForgeDirection side, @Nullable ItemStack upgrade) {
        if (side == ForgeDirection.UNKNOWN) {
            return null;
        }
        ItemStack old = upgradeInventory[side.ordinal()];
        upgradeInventory[side.ordinal()] = upgrade;
        invalidateAllCaches();
        return old;
    }

    @Nullable
    public ItemStack getUpgradeItem(ForgeDirection side) {
        if (side == ForgeDirection.UNKNOWN) {
            return null;
        }
        return upgradeInventory[side.ordinal()];
    }

    public RedstoneMode getRedstoneMode(ForgeDirection side, PipeType<?> pipeType) {
        return redstoneModes.getValue(side, pipeType);
    }

    public void setRedstoneMode(ForgeDirection side, PipeType<?> pipeType, RedstoneMode redstoneMode) {
        redstoneModes.setValue(side, pipeType, redstoneMode);
    }

    public Distribution getDistribution(ForgeDirection side, PipeType<?> pipeType) {
        return distributions.getValue(side, pipeType);
    }

    public void setDistribution(ForgeDirection side, PipeType<?> pipeType, Distribution distribution) {
        distributions.setValue(side, pipeType, distribution);
    }

    public FilterMode getFilterMode(ForgeDirection side, PipeType<?> pipeType) {
        return filterModes.getValue(side, pipeType);
    }

    public void setFilterMode(ForgeDirection side, PipeType<?> pipeType, FilterMode filterMode) {
        filterModes.setValue(side, pipeType, filterMode);
    }

    public List<Filter<?, ?>> getFilters(ForgeDirection side, PipeType<?> pipeType) {
        return filters.getValue(side, pipeType);
    }

    public void setFilters(ForgeDirection side, PipeType<?> pipeType, List<Filter<?, ?>> filterList) {
        filters.setValue(side, pipeType, filterList);
    }

    @Override
    public void setExtracting(ForgeDirection side, boolean extracting) {
        super.setExtracting(side, extracting);
        if (!extracting && side != ForgeDirection.UNKNOWN) {
            ItemStack stack = upgradeInventory[side.ordinal()];
            upgradeInventory[side.ordinal()] = null;
            if (stack != null && worldObj != null && !worldObj.isRemote) {
                dropItemStack(stack);
            }
            invalidateAllCaches();
        }
    }

    public void dropAllUpgrades() {
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (int i = 0; i < upgradeInventory.length; i++) {
            ItemStack stack = upgradeInventory[i];
            if (stack != null) {
                upgradeInventory[i] = null;
                dropItemStack(stack);
            }
        }
    }

    private void dropItemStack(ItemStack stack) {
        EntityItem entityItem = new EntityItem(worldObj, xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D, stack);
        worldObj.spawnEntityInWorld(entityItem);
    }

    public IInventory getUpgradeInventory() {
        return inventory;
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        super.readFromNBT(tag);
        for (int i = 0; i < upgradeInventory.length; i++) {
            upgradeInventory[i] = null;
        }
        NBTTagList list = tag.getTagList("Upgrades", 10);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound slotTag = list.getCompoundTagAt(i);
            int slot = slotTag.getByte("Slot") & 255;
            if (slot < upgradeInventory.length) {
                upgradeInventory[slot] = ItemStack.loadItemStackFromNBT(slotTag);
            }
        }
        redstoneModes.invalidate();
        distributions.invalidate();
        filterModes.invalidate();
        filters.invalidate();
    }

    @Override
    public void writeToNBT(NBTTagCompound tag) {
        super.writeToNBT(tag);
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < upgradeInventory.length; i++) {
            if (upgradeInventory[i] != null) {
                NBTTagCompound slotTag = new NBTTagCompound();
                slotTag.setByte("Slot", (byte) i);
                upgradeInventory[i].writeToNBT(slotTag);
                list.appendTag(slotTag);
            }
        }
        tag.setTag("Upgrades", list);
    }

    @Nullable
    public Upgrade getUpgrade(ForgeDirection direction) {
        if (direction == ForgeDirection.UNKNOWN) {
            return null;
        }
        ItemStack stack = upgradeInventory[direction.ordinal()];
        if (stack == null || !(stack.getItem() instanceof UpgradeItem)) {
            return null;
        }
        return ((UpgradeItem) stack.getItem()).getTier();
    }

    public List<PipeTileEntity.Connection> getSortedConnections(ForgeDirection side, PipeType<?> pipeType) {
        Distribution distribution = getDistribution(side, pipeType);
        List<PipeTileEntity.Connection> list = new ArrayList<>(getConnections());
        switch (distribution) {
            case FURTHEST:
                list.sort((o1, o2) -> Integer.compare(o2.getDistance(), o1.getDistance()));
                return list;
            case RANDOM:
                Collections.shuffle(list);
                return list;
            case NEAREST:
            case ROUND_ROBIN:
            default:
                list.sort(Comparator.comparingInt(PipeTileEntity.Connection::getDistance));
                return list;
        }
    }

    private class UpgradeInventory implements IInventory {

        @Override
        public int getSizeInventory() {
            return upgradeInventory.length;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return slot >= 0 && slot < upgradeInventory.length ? upgradeInventory[slot] : null;
        }

        @Override
        public ItemStack decrStackSize(int slot, int count) {
            if (slot < 0 || slot >= upgradeInventory.length || upgradeInventory[slot] == null) {
                return null;
            }
            ItemStack result;
            if (upgradeInventory[slot].stackSize <= count) {
                result = upgradeInventory[slot];
                upgradeInventory[slot] = null;
            } else {
                result = upgradeInventory[slot].splitStack(count);
                if (upgradeInventory[slot].stackSize == 0) {
                    upgradeInventory[slot] = null;
                }
            }
            invalidateAllCaches();
            return result;
        }

        @Override
        public ItemStack getStackInSlotOnClosing(int slot) {
            return null;
        }

        @Override
        public void setInventorySlotContents(int slot, ItemStack stack) {
            if (slot < 0 || slot >= upgradeInventory.length) {
                return;
            }
            upgradeInventory[slot] = stack;
            if (stack != null && stack.stackSize > getInventoryStackLimit()) {
                stack.stackSize = getInventoryStackLimit();
            }
            invalidateAllCaches();
        }

        @Override
        public String getInventoryName() {
            return "pipez.upgrades";
        }

        @Override
        public boolean hasCustomInventoryName() {
            return false;
        }

        @Override
        public int getInventoryStackLimit() {
            return 1;
        }

        @Override
        public void markDirty() {
            invalidateAllCaches();
        }

        @Override
        public boolean isUseableByPlayer(EntityPlayer player) {
            return !isInvalid() && player.getDistanceSq(xCoord + 0.5D, yCoord + 0.5D, zCoord + 0.5D) <= 64.0D;
        }

        @Override
        public void openInventory() {}

        @Override
        public void closeInventory() {}

        @Override
        public boolean isItemValidForSlot(int slot, ItemStack stack) {
            return stack != null && stack.getItem() instanceof UpgradeItem;
        }
    }

    public enum Distribution {

        NEAREST("nearest"),
        FURTHEST("furthest"),
        ROUND_ROBIN("round_robin"),
        RANDOM("random");

        private final String name;

        Distribution(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public Distribution cycle() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public enum RedstoneMode {

        IGNORED("ignored"),
        OFF_WHEN_POWERED("off_when_powered"),
        ON_WHEN_POWERED("on_when_powered"),
        ALWAYS_OFF("always_off");

        private final String name;

        RedstoneMode(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public RedstoneMode cycle() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    public enum FilterMode {

        WHITELIST("whitelist"),
        BLACKLIST("blacklist");

        private final String name;

        FilterMode(String name) {
            this.name = name;
        }

        public String getName() {
            return name;
        }

        public FilterMode cycle() {
            return values()[(ordinal() + 1) % values().length];
        }
    }
}
