package de.maxhenkel.pipez.blocks.tileentity.types;

import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.Fluid;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.FluidFilter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.utils.NbtCompareUtils;

public class FluidPipeType extends PipeType<Fluid> {

    public static final FluidPipeType INSTANCE = new FluidPipeType();

    @Override
    public String getKey() {
        return "Fluid";
    }

    @Override
    public boolean canInsert(PipeTileEntity.Connection connection) {
        return connection.getFluidHandler() != null;
    }

    @Override
    public Filter<?, Fluid> createFilter() {
        return new FluidFilter();
    }

    @Override
    public String getTranslationKey() {
        return "tooltip.pipez.fluid";
    }

    @Override
    public ItemStack getIcon() {
        return ModBlocks.createPipeStack(PipeBlock.FLUID, 1);
    }

    @Override
    public String getTransferText(@Nullable Upgrade upgrade) {
        return StatCollector.translateToLocalFormatted("tooltip.pipez.rate.fluid", getRate(upgrade));
    }

    @Override
    public NBTTagCompound writeTransferTooltip(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        return createLocalizedTooltip("tooltip.pipez.rate.fluid", TooltipArg.literal(getRate(upgrade)));
    }

    @Override
    public void tick(PipeLogicTileEntity tileEntity) {
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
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
            IFluidHandler fluidHandler = extractingConnection.getFluidHandler();
            if (fluidHandler == null) {
                continue;
            }

            List<PipeTileEntity.Connection> connections = tileEntity.getSortedConnections(side, this);
            if (tileEntity.getDistribution(side, this) == UpgradeTileEntity.Distribution.ROUND_ROBIN) {
                insertEqually(tileEntity, side, extractingConnection.getDirection(), connections, fluidHandler);
            } else {
                insertOrdered(tileEntity, side, extractingConnection.getDirection(), connections, fluidHandler);
            }
        }
    }

    protected void insertEqually(PipeLogicTileEntity tileEntity, ForgeDirection side, ForgeDirection sourceSide,
        List<PipeTileEntity.Connection> connections, IFluidHandler source) {
        if (connections.isEmpty()) {
            return;
        }
        int completeAmount = getRate(tileEntity, side);
        int mbToTransfer = completeAmount;
        boolean[] connectionsFull = new boolean[connections.size()];
        int p = tileEntity.getRoundRobinIndex(side, this) % connections.size();
        boolean blacklist = tileEntity.getFilterMode(side, this) == UpgradeTileEntity.FilterMode.BLACKLIST;
        List<Filter<?, ?>> filters = tileEntity.getFilters(side, this);

        while (mbToTransfer > 0 && hasNotInserted(connectionsFull)) {
            PipeTileEntity.Connection connection = connections.get(p);
            IFluidHandler destination = connection.getFluidHandler();
            boolean hasInserted = false;
            if (destination != null && !connectionsFull[p]) {
                int maxMove = Math
                    .min(Math.max(completeAmount / getConnectionsNotFullCount(connectionsFull), 1), mbToTransfer);
                int moved = transferFluid(source, sourceSide, destination, connection, filters, blacklist, maxMove);
                if (moved > 0) {
                    mbToTransfer -= moved;
                    hasInserted = true;
                }
            }
            if (!hasInserted) {
                connectionsFull[p] = true;
            }
            p = (p + 1) % connections.size();
        }

        tileEntity.setRoundRobinIndex(side, this, p);
    }

    protected void insertOrdered(PipeLogicTileEntity tileEntity, ForgeDirection side, ForgeDirection sourceSide,
        List<PipeTileEntity.Connection> connections, IFluidHandler source) {
        int mbToTransfer = getRate(tileEntity, side);
        boolean blacklist = tileEntity.getFilterMode(side, this) == UpgradeTileEntity.FilterMode.BLACKLIST;
        List<Filter<?, ?>> filters = tileEntity.getFilters(side, this);

        for (PipeTileEntity.Connection connection : connections) {
            IFluidHandler destination = connection.getFluidHandler();
            if (destination == null) {
                continue;
            }
            int moved = transferFluid(source, sourceSide, destination, connection, filters, blacklist, mbToTransfer);
            mbToTransfer -= moved;
            if (mbToTransfer <= 0) {
                break;
            }
        }
    }

    private int transferFluid(IFluidHandler source, ForgeDirection sourceSide, IFluidHandler destination,
        PipeTileEntity.Connection destConnection, List<Filter<?, ?>> filters, boolean blacklist, int maxAmount) {
        if (maxAmount <= 0) {
            return 0;
        }
        ForgeDirection destSide = destConnection.getDirection();
        FluidTankInfo[] tankInfos = source.getTankInfo(sourceSide);
        if (tankInfos != null && tankInfos.length > 0) {
            for (FluidTankInfo info : tankInfos) {
                if (info == null || info.fluid == null || info.fluid.amount <= 0) {
                    continue;
                }
                FluidStack candidate = new FluidStack(info.fluid, Math.min(info.fluid.amount, maxAmount));
                int moved = tryTransferCandidate(
                    source,
                    sourceSide,
                    destination,
                    destSide,
                    destConnection,
                    filters,
                    blacklist,
                    candidate);
                if (moved > 0) {
                    return moved;
                }
            }
            return 0;
        }

        FluidStack drainedSim = source.drain(sourceSide, maxAmount, false);
        if (drainedSim == null || drainedSim.amount <= 0) {
            return 0;
        }
        return tryTransferCandidate(
            source,
            sourceSide,
            destination,
            destSide,
            destConnection,
            filters,
            blacklist,
            drainedSim);
    }

    private int tryTransferCandidate(IFluidHandler source, ForgeDirection sourceSide, IFluidHandler destination,
        ForgeDirection destSide, PipeTileEntity.Connection destConnection, List<Filter<?, ?>> filters,
        boolean blacklist, FluidStack candidate) {
        if (candidate.getFluid() == null) {
            return 0;
        }
        if (!source.canDrain(sourceSide, candidate.getFluid())) {
            return 0;
        }
        if (canInsert(destConnection, candidate, filters) == blacklist) {
            return 0;
        }
        if (!destination.canFill(destSide, candidate.getFluid())) {
            return 0;
        }
        FluidStack drainedSim = source.drain(sourceSide, candidate, false);
        if (drainedSim == null || drainedSim.amount <= 0) {
            return 0;
        }
        int acceptedSim = destination.fill(destSide, drainedSim, false);
        if (acceptedSim <= 0) {
            return 0;
        }
        FluidStack toDrain = new FluidStack(drainedSim, acceptedSim);
        FluidStack actuallyDrained = source.drain(sourceSide, toDrain, true);
        if (actuallyDrained == null || actuallyDrained.amount <= 0) {
            return 0;
        }
        return destination.fill(destSide, actuallyDrained, true);
    }

    @SuppressWarnings("unchecked")
    private boolean canInsert(PipeTileEntity.Connection connection, FluidStack stack, List<Filter<?, ?>> filters) {
        if (filters.isEmpty()) {
            return true;
        }
        boolean hasRegular = false;
        boolean matchedRegular = false;
        for (int i = 0, size = filters.size(); i < size; i++) {
            Filter<?, Fluid> f = (Filter<?, Fluid>) filters.get(i);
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

    private boolean matches(Filter<?, Fluid> filter, FluidStack stack) {
        NBTTagCompound metadata = filter.getMetadata();
        if (metadata == null) {
            return filter.getTag() == null || filter.getTag()
                .contains(stack.getFluid());
        }
        NBTTagCompound stackNBT = stack.tag;
        if (filter.isExactMetadata()) {
            NBTTagCompound compareTarget = stackNBT != null ? stackNBT : new NBTTagCompound();
            if (NbtCompareUtils.deepExactCompare(metadata, compareTarget)) {
                return filter.getTag() == null || filter.getTag()
                    .contains(stack.getFluid());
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
                .contains(stack.getFluid());
        }
    }

    private boolean hasNotInserted(boolean[] connectionsFull) {
        for (boolean b : connectionsFull) {
            if (!b) {
                return true;
            }
        }
        return false;
    }

    @Override
    public int getRate(@Nullable Upgrade upgrade) {
        if (upgrade == null) {
            return PipezMod.SERVER_CONFIG.fluidPipeAmount;
        }
        switch (upgrade) {
            case BASIC:
                return PipezMod.SERVER_CONFIG.fluidPipeAmountBasic;
            case IMPROVED:
                return PipezMod.SERVER_CONFIG.fluidPipeAmountImproved;
            case ADVANCED:
                return PipezMod.SERVER_CONFIG.fluidPipeAmountAdvanced;
            case ULTIMATE:
                return PipezMod.SERVER_CONFIG.fluidPipeAmountUltimate;
            case INFINITY:
            default:
                return Integer.MAX_VALUE;
        }
    }
}
