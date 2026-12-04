package de.maxhenkel.pipez.blocks.tileentity.types;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.PipeBlock;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.utils.RfUtils;

public class EnergyPipeType extends PipeType<Void> {

    public static final EnergyPipeType INSTANCE = new EnergyPipeType();

    @Override
    public String getKey() {
        return "Energy";
    }

    @Override
    public boolean canInsert(PipeTileEntity.Connection connection) {
        return connection.isEnergyReceiver();
    }

    @Nullable
    @Override
    public Filter<?, Void> createFilter() {
        return null;
    }

    @Override
    public boolean hasFilter() {
        return false;
    }

    @Override
    public String getTranslationKey() {
        return "tooltip.pipez.energy";
    }

    @Override
    public ItemStack getIcon() {
        return ModBlocks.createPipeStack(PipeBlock.ENERGY, 1);
    }

    @Override
    public String getTransferText(@Nullable Upgrade upgrade) {
        return StatCollector.translateToLocalFormatted("tooltip.pipez.rate.energy", getRate(upgrade));
    }

    @Override
    public NBTTagCompound writeTransferTooltip(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        return createLocalizedTooltip("tooltip.pipez.rate.energy", TooltipArg.literal(getRate(upgrade)));
    }

    @Override
    public void tick(PipeLogicTileEntity tileEntity) {
        if (!RfUtils.isRfApiAvailable()) {
            return;
        }
        long now = tileEntity.getWorldObj()
            .getTotalWorldTime();
        for (ForgeDirection side : ForgeDirection.VALID_DIRECTIONS) {
            if (!tileEntity.isExtracting(side)) {
                continue;
            }
            if (now - tileEntity.getLastEnergyReceived(side) > 1L) {
                pullEnergy(tileEntity, side);
            }
        }
    }

    public void pullEnergy(PipeLogicTileEntity tileEntity, ForgeDirection side) {
        if (!tileEntity.isExtracting(side) || !tileEntity.shouldWork(side, this)) {
            return;
        }
        PipeTileEntity.Connection extractingConnection = tileEntity.getExtractingConnection(side);
        if (extractingConnection == null) {
            return;
        }
        TileEntity sourceTe = extractingConnection.getTileEntity();
        ForgeDirection sourceSide = extractingConnection.getDirection();
        if (sourceTe == null || !RfUtils.isEnergyProvider(sourceTe, sourceSide)
            || RfUtils.getEnergyStored(sourceTe, sourceSide) <= 0) {
            return;
        }

        List<PipeTileEntity.Connection> connections = tileEntity.getSortedConnections(side, this);
        if (tileEntity.getDistribution(side, this) == UpgradeTileEntity.Distribution.ROUND_ROBIN) {
            insertEqually(tileEntity, side, sourceTe, sourceSide, connections);
        } else {
            insertOrdered(tileEntity, side, sourceTe, sourceSide, connections);
        }
    }

    public int receive(PipeLogicTileEntity tileEntity, ForgeDirection side, int amount, boolean simulate) {
        if (!RfUtils.isRfApiAvailable() || !tileEntity.isExtracting(side) || !tileEntity.shouldWork(side, this)) {
            return 0;
        }
        List<PipeTileEntity.Connection> connections = tileEntity.getSortedConnections(side, this);
        int maxTransfer = Math.min(getRate(tileEntity, side), amount);
        if (tileEntity.getDistribution(side, this) == UpgradeTileEntity.Distribution.ROUND_ROBIN) {
            return receiveEqually(tileEntity, side, connections, maxTransfer, simulate);
        } else {
            return receiveOrdered(tileEntity, side, connections, maxTransfer, simulate);
        }
    }

    protected void insertEqually(PipeLogicTileEntity tileEntity, ForgeDirection side, TileEntity sourceTe,
        ForgeDirection sourceSide, List<PipeTileEntity.Connection> connections) {
        if (connections.isEmpty()) {
            return;
        }
        if (tileEntity.pushRecursion()) {
            return;
        }
        try {
            int completeAmount = getRate(tileEntity, side);
            int energyToTransfer = completeAmount;
            int p = tileEntity.getRoundRobinIndex(side, this) % connections.size();

            List<PipeTileEntity.Connection> destinations = new ArrayList<>(connections.size());
            for (int i = 0; i < connections.size(); i++) {
                int index = (i + p) % connections.size();
                PipeTileEntity.Connection connection = connections.get(index);
                TileEntity destTe = connection.getTileEntity();
                if (destTe != null && RfUtils.isEnergyReceiver(destTe, connection.getDirection())
                    && RfUtils.receiveEnergy(destTe, connection.getDirection(), 1, true) >= 1) {
                    destinations.add(connection);
                }
            }

            for (PipeTileEntity.Connection destConn : destinations) {
                TileEntity destTe = destConn.getTileEntity();
                if (destTe == null) {
                    p = (p + 1) % connections.size();
                    continue;
                }
                int share = Math.min(Math.max(completeAmount / destinations.size(), 1), energyToTransfer);
                int simExtract = RfUtils.extractEnergy(sourceTe, sourceSide, share, true);
                if (simExtract > 0) {
                    int accepted = RfUtils.receiveEnergy(destTe, destConn.getDirection(), simExtract, false);
                    if (accepted > 0) {
                        RfUtils.extractEnergy(sourceTe, sourceSide, accepted, false);
                        energyToTransfer -= accepted;
                    }
                }
                p = (p + 1) % connections.size();
                if (energyToTransfer <= 0) {
                    break;
                }
            }

            tileEntity.setRoundRobinIndex(side, this, p);
        } finally {
            tileEntity.popRecursion();
        }
    }

    protected int receiveEqually(PipeLogicTileEntity tileEntity, ForgeDirection side,
        List<PipeTileEntity.Connection> connections, int maxReceive, boolean simulate) {
        if (connections.isEmpty() || maxReceive <= 0) {
            return 0;
        }
        if (tileEntity.pushRecursion()) {
            return 0;
        }
        try {
            int actuallyTransferred = 0;
            int energyToTransfer = maxReceive;
            int p = tileEntity.getRoundRobinIndex(side, this) % connections.size();

            List<PipeTileEntity.Connection> destinations = new ArrayList<>(connections.size());
            List<Integer> destIndices = new ArrayList<>(connections.size());
            for (int i = 0; i < connections.size(); i++) {
                int index = (i + p) % connections.size();
                PipeTileEntity.Connection connection = connections.get(index);
                TileEntity destTe = connection.getTileEntity();
                if (destTe != null && RfUtils.isEnergyReceiver(destTe, connection.getDirection())
                    && RfUtils.receiveEnergy(destTe, connection.getDirection(), maxReceive, true) >= 1) {
                    destinations.add(connection);
                    destIndices.add(index);
                }
            }

            for (int i = 0; i < destinations.size(); i++) {
                PipeTileEntity.Connection destConn = destinations.get(i);
                TileEntity destTe = destConn.getTileEntity();
                if (destTe != null) {
                    int maxTransfer = Math.min(Math.max(maxReceive / destinations.size(), 1), energyToTransfer);
                    int inserted = RfUtils
                        .receiveEnergy(destTe, destConn.getDirection(), Math.min(maxTransfer, maxReceive), simulate);
                    if (inserted > 0) {
                        energyToTransfer -= inserted;
                        actuallyTransferred += inserted;
                    }
                }
                p = (destIndices.get(i) + 1) % connections.size();
                if (energyToTransfer <= 0) {
                    break;
                }
            }

            if (!simulate) {
                tileEntity.setRoundRobinIndex(side, this, p);
            }
            return actuallyTransferred;
        } finally {
            tileEntity.popRecursion();
        }
    }

    protected void insertOrdered(PipeLogicTileEntity tileEntity, ForgeDirection side, TileEntity sourceTe,
        ForgeDirection sourceSide, List<PipeTileEntity.Connection> connections) {
        if (tileEntity.pushRecursion()) {
            return;
        }
        try {
            int energyToTransfer = getRate(tileEntity, side);
            for (PipeTileEntity.Connection connection : connections) {
                if (energyToTransfer <= 0) {
                    break;
                }
                TileEntity destTe = connection.getTileEntity();
                if (destTe == null || !RfUtils.isEnergyReceiver(destTe, connection.getDirection())) {
                    continue;
                }
                int simExtract = RfUtils.extractEnergy(sourceTe, sourceSide, energyToTransfer, true);
                if (simExtract > 0) {
                    int accepted = RfUtils.receiveEnergy(destTe, connection.getDirection(), simExtract, false);
                    if (accepted > 0) {
                        RfUtils.extractEnergy(sourceTe, sourceSide, accepted, false);
                        energyToTransfer -= accepted;
                    }
                }
            }
        } finally {
            tileEntity.popRecursion();
        }
    }

    protected int receiveOrdered(PipeLogicTileEntity tileEntity, ForgeDirection side,
        List<PipeTileEntity.Connection> connections, int maxReceive, boolean simulate) {
        if (maxReceive <= 0) {
            return 0;
        }
        if (tileEntity.pushRecursion()) {
            return 0;
        }
        try {
            int actuallyTransferred = 0;
            int energyToTransfer = maxReceive;
            for (PipeTileEntity.Connection connection : connections) {
                if (energyToTransfer <= 0) {
                    break;
                }
                TileEntity destTe = connection.getTileEntity();
                if (destTe == null || !RfUtils.isEnergyReceiver(destTe, connection.getDirection())) {
                    continue;
                }
                int inserted = RfUtils
                    .receiveEnergy(destTe, connection.getDirection(), Math.min(energyToTransfer, maxReceive), simulate);
                energyToTransfer -= inserted;
                actuallyTransferred += inserted;
            }
            return actuallyTransferred;
        } finally {
            tileEntity.popRecursion();
        }
    }

    @Override
    public int getRate(@Nullable Upgrade upgrade) {
        if (upgrade == null) {
            return PipezMod.SERVER_CONFIG.energyPipeAmount;
        }
        switch (upgrade) {
            case BASIC:
                return PipezMod.SERVER_CONFIG.energyPipeAmountBasic;
            case IMPROVED:
                return PipezMod.SERVER_CONFIG.energyPipeAmountImproved;
            case ADVANCED:
                return PipezMod.SERVER_CONFIG.energyPipeAmountAdvanced;
            case ULTIMATE:
                return PipezMod.SERVER_CONFIG.energyPipeAmountUltimate;
            case INFINITY:
            default:
                return Integer.MAX_VALUE;
        }
    }
}
