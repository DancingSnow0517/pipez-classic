package de.maxhenkel.pipez.blocks.tileentity.types;

import java.util.List;
import java.util.function.Predicate;

import javax.annotation.Nullable;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.gtnhlib.capability.item.ItemSink;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.ItemFilter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.PipeBlock;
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
        return connection.getItemSink() != null || connection.getItemInventory() != null;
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
        return ModBlocks.createPipeStack(PipeBlock.ITEM, 1);
    }

    @Override
    public String getTransferText(@Nullable Upgrade upgrade) {
        return StatCollector.translateToLocalFormatted("tooltip.pipez.rate.item", getRate(upgrade), getSpeed(upgrade));
    }

    @Override
    public NBTTagCompound writeTransferTooltip(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        return createLocalizedTooltip(
            "tooltip.pipez.rate.item",
            TooltipArg.literal(getRate(upgrade)),
            TooltipArg.literal(getSpeed(upgrade)));
    }

    @Override
    public void tick(PipeLogicTileEntity tileEntity) {
        long worldTime = tileEntity.getWorldObj()
            .getTotalWorldTime();
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (!tileEntity.isExtracting(side)) {
                continue;
            }
            if (worldTime % getSpeed(tileEntity, side) != 0) {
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
        int connCount = connections.size();
        if (connCount == 0) {
            return;
        }
        int itemsToTransfer = getRate(tileEntity, side);
        if (itemsToTransfer <= 0) {
            return;
        }
        boolean blacklist = tileEntity.getFilterMode(side, this) == UpgradeTileEntity.FilterMode.BLACKLIST;
        List<Filter<?, ?>> filters = tileEntity.getFilters(side, this);
        boolean noFilters = filters.isEmpty();
        if (noFilters && blacklist) {
            return;
        }

        int[] sourceSlots = InventoryUtils.getAccessibleSlots(source, sourceSide);
        if (sourceSlots.length == 0) {
            return;
        }
        int availableInSource = InventoryUtils.countExtractableItems(source, sourceSide, sourceSlots, itemsToTransfer);
        if (availableInSource <= 0) {
            return;
        }
        // Prevent unbounded looping with Infinity upgrade on infinite sources + void sinks
        if (itemsToTransfer == Integer.MAX_VALUE) {
            itemsToTransfer = availableInSource;
        }

        ItemSink[] destSinks = new ItemSink[connCount];
        IInventory[] destInvs = new IInventory[connCount];
        int[][] destSlotArrays = new int[connCount][];
        boolean[] exhausted = new boolean[connCount];
        boolean[] destDirty = new boolean[connCount];
        int activeCount = 0;

        for (int i = 0; i < connCount; i++) {
            PipeTileEntity.Connection connection = connections.get(i);
            ItemSink sink = connection.getItemSink();
            if (sink != null) {
                if (sink.mayAcceptItems()) {
                    destSinks[i] = sink;
                    activeCount++;
                    continue;
                }
                exhausted[i] = true;
                continue;
            }
            IInventory destination = connection.getItemInventory();
            if (destination != null) {
                int[] slots = InventoryUtils.getAccessibleSlots(destination, connection.getDirection());
                if (slots.length > 0 && !InventoryUtils.isFull(destination, slots)) {
                    destInvs[i] = destination;
                    destSlotArrays[i] = slots;
                    activeCount++;
                    continue;
                }
            }
            exhausted[i] = true;
        }

        if (activeCount == 0) {
            return;
        }

        boolean sourceDirty = false;
        int nextP = tileEntity.getRoundRobinIndex(side, this) % connCount;

        while (itemsToTransfer > 0 && activeCount > 0 && availableInSource > 0) {
            int sweepBudget = Math.min(itemsToTransfer, availableInSource);
            int remainingInSweep = sweepBudget;
            int remainingActiveInSweep = activeCount;
            int startP = nextP;
            int maxShareSeen = 0;
            boolean progressed = false;

            for (int offset = 0; offset < connCount && remainingInSweep > 0; offset++) {
                int idx = (startP + offset) % connCount;
                if (exhausted[idx]) {
                    continue;
                }
                int share = (remainingInSweep + remainingActiveInSweep - 1) / remainingActiveInSweep;
                if (share <= 0) {
                    break;
                }

                PipeTileEntity.Connection connection = connections.get(idx);
                Predicate<ItemStack> predicate = noFilters ? null
                    : stack -> canInsert(connection, stack, filters) != blacklist;
                int moved;
                if (destSinks[idx] != null) {
                    moved = InventoryUtils
                        .moveItemsToSinkNoDirty(source, sourceSide, sourceSlots, destSinks[idx], predicate, share);
                } else {
                    moved = InventoryUtils.moveItemsNoDirty(
                        source,
                        sourceSide,
                        sourceSlots,
                        destInvs[idx],
                        connection.getDirection(),
                        destSlotArrays[idx],
                        predicate,
                        share);
                }

                remainingActiveInSweep--;
                if (moved > 0) {
                    sourceDirty = true;
                    if (destInvs[idx] != null) {
                        destDirty[idx] = true;
                    }
                    itemsToTransfer -= moved;
                    remainingInSweep -= moved;
                    progressed = true;
                    if (share >= maxShareSeen) {
                        maxShareSeen = share;
                        nextP = (idx + 1) % connCount;
                    }
                }
                if (moved < share) {
                    exhausted[idx] = true;
                    activeCount--;
                }
            }

            if (!progressed) {
                break;
            }
            if (itemsToTransfer > 0 && activeCount > 0) {
                availableInSource = InventoryUtils
                    .countExtractableItems(source, sourceSide, sourceSlots, itemsToTransfer);
            }
        }

        if (sourceDirty) {
            InventoryUtils.markDirtyIfNeeded(source);
            for (int i = 0; i < connCount; i++) {
                if (destDirty[i] && destInvs[i] != null) {
                    InventoryUtils.markDirtyIfNeeded(destInvs[i]);
                }
            }
        }
        tileEntity.setRoundRobinIndex(side, this, nextP);
    }

    protected void insertOrdered(PipeLogicTileEntity tileEntity, ForgeDirection side, ForgeDirection sourceSide,
        List<PipeTileEntity.Connection> connections, IInventory source) {
        if (connections.isEmpty()) {
            return;
        }
        int itemsToTransfer = getRate(tileEntity, side);
        if (itemsToTransfer <= 0) {
            return;
        }
        boolean blacklist = tileEntity.getFilterMode(side, this) == UpgradeTileEntity.FilterMode.BLACKLIST;
        List<Filter<?, ?>> filters = tileEntity.getFilters(side, this);
        boolean noFilters = filters.isEmpty();
        if (noFilters && blacklist) {
            return;
        }

        int[] sourceSlots = InventoryUtils.getAccessibleSlots(source, sourceSide);
        if (sourceSlots.length == 0 || InventoryUtils.countExtractableItems(source, sourceSide, sourceSlots, 1) <= 0) {
            return;
        }

        boolean sourceDirty = false;
        for (PipeTileEntity.Connection connection : connections) {
            Predicate<ItemStack> predicate = noFilters ? null
                : stack -> canInsert(connection, stack, filters) != blacklist;
            ItemSink sink = connection.getItemSink();
            if (sink != null) {
                if (!sink.mayAcceptItems()) {
                    continue;
                }
                int moved = InventoryUtils
                    .moveItemsToSinkNoDirty(source, sourceSide, sourceSlots, sink, predicate, itemsToTransfer);
                if (moved > 0) {
                    sourceDirty = true;
                    itemsToTransfer -= moved;
                    if (itemsToTransfer <= 0) {
                        break;
                    }
                }
                continue;
            }
            IInventory destination = connection.getItemInventory();
            if (destination == null) {
                continue;
            }
            int[] destSlots = InventoryUtils.getAccessibleSlots(destination, connection.getDirection());
            if (destSlots.length == 0 || InventoryUtils.isFull(destination, destSlots)) {
                continue;
            }
            int moved = InventoryUtils.moveItemsNoDirty(
                source,
                sourceSide,
                sourceSlots,
                destination,
                connection.getDirection(),
                destSlots,
                predicate,
                itemsToTransfer);
            if (moved > 0) {
                sourceDirty = true;
                InventoryUtils.markDirtyIfNeeded(destination);
                itemsToTransfer -= moved;
                if (itemsToTransfer <= 0) {
                    break;
                }
            }
        }
        if (sourceDirty) {
            InventoryUtils.markDirtyIfNeeded(source);
        }
    }

    @SuppressWarnings("unchecked")
    private boolean canInsert(PipeTileEntity.Connection connection, ItemStack stack, List<Filter<?, ?>> filters) {
        if (filters.isEmpty()) {
            return true;
        }
        boolean hasRegular = false;
        boolean matchedRegular = false;
        for (int i = 0, size = filters.size(); i < size; i++) {
            Filter<?, ItemStack> f = (Filter<?, ItemStack>) filters.get(i);
            if (!matchesConnection(connection, f)) {
                continue;
            }
            if (f.isInvert()) {
                if (matches(f, stack)) {
                    return false;
                }
            } else {
                hasRegular = true;
                if (!matchedRegular && matches(f, stack)) {
                    matchedRegular = true;
                }
            }
        }
        return !hasRegular || matchedRegular;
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
