package de.maxhenkel.pipez.blocks.tileentity.types;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.utils.InventoryUtils;
import de.maxhenkel.pipez.utils.NbtCompareUtils;

public class ItemPipeType extends PipeType<ItemStack> {

    public static final ItemPipeType INSTANCE = new ItemPipeType();

    @Override
    public String getKey() {
        return "Item";
    }

    @Override
    public boolean canInsert(PipeTileEntity.Connection connection) {
        return connection.getItemInventory() != null;
    }

    @Override
    public Filter<?, ItemStack> createFilter() {
        return new ItemFilter();
    }

    @Override
    public UpgradeTileEntity.Distribution getDefaultDistribution() {
        return UpgradeTileEntity.Distribution.NEAREST;
    }

    @Override
    public String getTranslationKey() {
        return "tooltip.pipez.item";
    }

    @Override
    public ItemStack getIcon() {
        return new ItemStack(ModBlocks.ITEM_PIPE);
    }

    @Override
    public String getTransferText(@Nullable Upgrade upgrade) {
        return StatCollector.translateToLocalFormatted("tooltip.pipez.rate.item", getRate(upgrade), getSpeed(upgrade));
    }

    @Override
    public void tick(PipeLogicTileEntity tileEntity) {
        long worldTime = tileEntity.getWorldObj()
            .getTotalWorldTime();
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (worldTime % getSpeed(tileEntity, side) != 0) {
                continue;
            }
            if (!tileEntity.isExtracting(side)) {
                continue;
            }
            if (!tileEntity.shouldWork(side, this)) {
                continue;
            }
            PipeTileEntity.Connection extractingConnection = tileEntity.getExtractingConnection(side);
            if (extractingConnection == null) {
                continue;
            }
            IInventory source = extractingConnection.getItemInventory();
            if (source == null) {
                continue;
            }

            List<PipeTileEntity.Connection> connections = tileEntity.getSortedConnections(side, this);
            if (tileEntity.getDistribution(side, this) == UpgradeTileEntity.Distribution.ROUND_ROBIN) {
                insertEqually(tileEntity, side, extractingConnection.getDirection(), connections, source);
            } else {
                insertOrdered(tileEntity, side, extractingConnection.getDirection(), connections, source);
            }
        }
    }

    protected void insertEqually(PipeLogicTileEntity tileEntity, ForgeDirection side, ForgeDirection sourceSide,
        List<PipeTileEntity.Connection> connections, IInventory source) {
        if (connections.isEmpty()) {
            return;
        }
        int itemsToTransfer = getRate(tileEntity, side);
        boolean[] inventoriesFull = new boolean[connections.size()];
        int p = tileEntity.getRoundRobinIndex(side, this) % connections.size();
        boolean blacklist = tileEntity.getFilterMode(side, this) == UpgradeTileEntity.FilterMode.BLACKLIST;
        List<Filter<?, ?>> filters = tileEntity.getFilters(side, this);

        while (itemsToTransfer > 0 && hasNotInserted(inventoriesFull)) {
            PipeTileEntity.Connection connection = connections.get(p);
            IInventory destination = connection.getItemInventory();
            boolean hasInserted = false;
            if (destination != null && !inventoriesFull[p]
                && !InventoryUtils.isFull(destination, connection.getDirection())) {
                int moved = InventoryUtils.moveItems(
                    source,
                    sourceSide,
                    destination,
                    connection.getDirection(),
                    stack -> canInsert(connection, stack, filters) != blacklist,
                    1);
                if (moved > 0) {
                    hasInserted = true;
                    itemsToTransfer -= moved;
                }
            }
            if (!hasInserted) {
                inventoriesFull[p] = true;
            }
            p = (p + 1) % connections.size();
        }

        tileEntity.setRoundRobinIndex(side, this, p);
    }

    protected void insertOrdered(PipeLogicTileEntity tileEntity, ForgeDirection side, ForgeDirection sourceSide,
        List<PipeTileEntity.Connection> connections, IInventory source) {
        int itemsToTransfer = getRate(tileEntity, side);
        boolean blacklist = tileEntity.getFilterMode(side, this) == UpgradeTileEntity.FilterMode.BLACKLIST;
        List<Filter<?, ?>> filters = tileEntity.getFilters(side, this);

        for (PipeTileEntity.Connection connection : connections) {
            IInventory destination = connection.getItemInventory();
            if (destination == null || InventoryUtils.isFull(destination, connection.getDirection())) {
                continue;
            }
            int moved = InventoryUtils.moveItems(
                source,
                sourceSide,
                destination,
                connection.getDirection(),
                stack -> canInsert(connection, stack, filters) != blacklist,
                itemsToTransfer);
            itemsToTransfer -= moved;
            if (itemsToTransfer <= 0) {
                break;
            }
        }
    }

    @SuppressWarnings("unchecked")
    private boolean canInsert(PipeTileEntity.Connection connection, ItemStack stack, List<Filter<?, ?>> filters) {
        List<Filter<?, ItemStack>> inverted = new ArrayList<>();
        List<Filter<?, ItemStack>> regular = new ArrayList<>();
        for (Filter<?, ?> raw : filters) {
            Filter<?, ItemStack> f = (Filter<?, ItemStack>) raw;
            if (!matchesConnection(connection, f)) {
                continue;
            }
            if (f.isInvert()) {
                inverted.add(f);
            } else {
                regular.add(f);
            }
        }
        for (Filter<?, ItemStack> filter : inverted) {
            if (matches(filter, stack)) {
                return false;
            }
        }
        if (regular.isEmpty()) {
            return true;
        }
        for (Filter<?, ItemStack> filter : regular) {
            if (matches(filter, stack)) {
                return true;
            }
        }
        return false;
    }

    private boolean matches(Filter<?, ItemStack> filter, ItemStack stack) {
        NBTTagCompound metadata = filter.getMetadata();
        if (metadata == null) {
            return filter.getTag() == null || filter.getTag()
                .contains(stack);
        }
        NBTTagCompound stackNBT = stack.getTagCompound();
        if (filter.isExactMetadata()) {
            NBTTagCompound compareTarget = stackNBT != null ? stackNBT : new NBTTagCompound();
            if (NbtCompareUtils.deepExactCompare(metadata, compareTarget)) {
                return filter.getTag() == null || filter.getTag()
                    .contains(stack);
            }
            return false;
        } else {
            if (stackNBT == null || stackNBT.hasNoTags()) {
                return metadata.hasNoTags();
            }
            if (!NbtCompareUtils.deepFuzzyCompare(metadata, stackNBT)) {
                return false;
            }
            return filter.getTag() == null || filter.getTag()
                .contains(stack);
        }
    }

    private boolean hasNotInserted(boolean[] inventoriesFull) {
        for (boolean b : inventoriesFull) {
            if (!b) {
                return true;
            }
        }
        return false;
    }

    public int getSpeed(PipeLogicTileEntity tileEntity, ForgeDirection direction) {
        return getSpeed(tileEntity.getUpgrade(direction));
    }

    public int getSpeed(@Nullable Upgrade upgrade) {
        if (upgrade == null) {
            return PipezMod.SERVER_CONFIG.itemPipeSpeed;
        }
        switch (upgrade) {
            case BASIC:
                return PipezMod.SERVER_CONFIG.itemPipeSpeedBasic;
            case IMPROVED:
                return PipezMod.SERVER_CONFIG.itemPipeSpeedImproved;
            case ADVANCED:
                return PipezMod.SERVER_CONFIG.itemPipeSpeedAdvanced;
            case ULTIMATE:
                return PipezMod.SERVER_CONFIG.itemPipeSpeedUltimate;
            case INFINITY:
            default:
                return 1;
        }
    }

    @Override
    public int getRate(@Nullable Upgrade upgrade) {
        if (upgrade == null) {
            return PipezMod.SERVER_CONFIG.itemPipeAmount;
        }
        switch (upgrade) {
            case BASIC:
                return PipezMod.SERVER_CONFIG.itemPipeAmountBasic;
            case IMPROVED:
                return PipezMod.SERVER_CONFIG.itemPipeAmountImproved;
            case ADVANCED:
                return PipezMod.SERVER_CONFIG.itemPipeAmountAdvanced;
            case ULTIMATE:
                return PipezMod.SERVER_CONFIG.itemPipeAmountUltimate;
            case INFINITY:
            default:
                return Integer.MAX_VALUE;
        }
    }
}
