package de.maxhenkel.pipez.blocks.tileentity.types;

import java.util.ArrayList;
import java.util.List;

import javax.annotation.Nullable;

import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import de.maxhenkel.pipez.EuTier;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.Upgrade;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.tileentity.EuPipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.PipeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.utils.GregTechUtils;

public class EuPipeType extends PipeType<Void> {

    public static final EuPipeType INSTANCE = new EuPipeType();

    private static final int MAX_GLOBAL_RECURSION = 8;
    private static int globalRecursionDepth;

    @Override
    public String getKey() {
        return "Eu";
    }

    @Override
    public boolean canInsert(PipeTileEntity.Connection connection) {
        return connection.isEuReceiver();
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
        return "tooltip.pipez.eu";
    }

    @Override
    public ItemStack getIcon() {
        return ModBlocks.createEuPipeStack(EuTier.LV, 1);
    }

    @Override
    public String getTransferText(@Nullable Upgrade upgrade) {
        return StatCollector.translateToLocalFormatted("tooltip.pipez.rate.eu_amps", formatAmps(upgrade));
    }

    @Override
    public String getTransferText(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        return StatCollector.translateToLocalFormatted("tooltip.pipez.rate.eu", formatAmps(upgrade));
    }

    @Override
    public NBTTagCompound writeTransferTooltip(PipeLogicTileEntity tileEntity, @Nullable Upgrade upgrade) {
        TooltipArg ampsArg = upgrade == Upgrade.INFINITY ? TooltipArg.translated("tooltip.pipez.rate.infinity")
            : TooltipArg.literal(getRate(upgrade));
        return createLocalizedTooltip("tooltip.pipez.rate.eu", ampsArg);
    }

    private String formatAmps(@Nullable Upgrade upgrade) {
        if (upgrade == Upgrade.INFINITY) {
            return StatCollector.translateToLocal("tooltip.pipez.rate.infinity");
        }
        return String.valueOf(getRate(upgrade));
    }

    @Override
    public void tick(PipeLogicTileEntity tileEntity) {
        // GregTech EU transfer is push-driven via IEnergyConnected.injectEnergyUnits.
    }

    public long inject(PipeLogicTileEntity tileEntity, ForgeDirection side, long voltage, long amperage) {
        if (!GregTechUtils.isGregTechLoaded() || !(tileEntity instanceof EuPipeTileEntity euPipe)) {
            return 0L;
        }
        if (side == ForgeDirection.UNKNOWN || voltage <= 0L || amperage <= 0L) {
            return 0L;
        }
        if (!tileEntity.isExtracting(side) || !tileEntity.shouldWork(side, this)) {
            return 0L;
        }

        EuTier tier = euPipe.getTier();

        long maxAmps = getRate(tileEntity, side);
        long remainingBudget = tileEntity.getRemainingEuAmpsThisTick(side, maxAmps);
        long allowedAmps = Math.min(amperage, remainingBudget);
        if (allowedAmps <= 0L) {
            return 0L;
        }

        List<PipeTileEntity.Connection> connections = tileEntity.getSortedConnections(side, this);
        if (connections.isEmpty()) {
            return 0L;
        }

        if (voltage > tier.getVoltage()) {
            if (hasAcceptingDestination(connections)) {
                burnPipe(tileEntity);
            }
            return 0L;
        }

        if (globalRecursionDepth >= MAX_GLOBAL_RECURSION || tileEntity.pushRecursion()) {
            return 0L;
        }
        globalRecursionDepth++;
        try {
            long used;
            if (tileEntity.getDistribution(side, this) == UpgradeTileEntity.Distribution.ROUND_ROBIN) {
                used = injectEqually(tileEntity, side, connections, voltage, allowedAmps);
            } else {
                used = injectOrdered(connections, voltage, allowedAmps);
            }
            if (used > 0L) {
                tileEntity.recordEuAmpsUsedThisTick(side, used);
            }
            return used;
        } finally {
            globalRecursionDepth--;
            tileEntity.popRecursion();
        }
    }

    private long injectEqually(PipeLogicTileEntity tileEntity, ForgeDirection side,
        List<PipeTileEntity.Connection> connections, long voltage, long maxAmps) {
        int size = connections.size();
        int p = tileEntity.getRoundRobinIndex(side, this) % size;

        List<PipeTileEntity.Connection> destinations = new ArrayList<>(size);
        List<Integer> destIndices = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            int index = (i + p) % size;
            PipeTileEntity.Connection conn = connections.get(index);
            TileEntity destTe = conn.getTileEntity();
            if (destTe != null && !(destTe instanceof PipeTileEntity)
                && GregTechUtils.canAcceptEuThisTick(destTe, conn.getDirection())) {
                destinations.add(conn);
                destIndices.add(index);
            }
        }
        if (destinations.isEmpty()) {
            return 0L;
        }

        long ampsLeft = maxAmps;
        long totalUsed = 0L;
        boolean[] exhausted = new boolean[destinations.size()];
        int remainingDests = destinations.size();

        while (ampsLeft > 0L && remainingDests > 0) {
            boolean progressed = false;
            for (int i = 0; i < destinations.size() && ampsLeft > 0L; i++) {
                if (exhausted[i]) {
                    continue;
                }
                PipeTileEntity.Connection conn = destinations.get(i);
                TileEntity destTe = conn.getTileEntity();
                if (destTe == null || destTe instanceof PipeTileEntity) {
                    exhausted[i] = true;
                    remainingDests--;
                    continue;
                }
                long share = Math.min(Math.max(ampsLeft / remainingDests, 1L), ampsLeft);
                long accepted = GregTechUtils.injectEu(destTe, conn.getDirection(), voltage, share);
                if (accepted > 0L) {
                    ampsLeft -= accepted;
                    totalUsed += accepted;
                    progressed = true;
                    p = (destIndices.get(i) + 1) % size;
                }
                if (accepted < share) {
                    exhausted[i] = true;
                    remainingDests--;
                }
            }
            if (!progressed) {
                break;
            }
        }

        tileEntity.setRoundRobinIndex(side, this, p);
        return totalUsed;
    }

    private long injectOrdered(List<PipeTileEntity.Connection> connections, long voltage, long maxAmps) {
        long ampsLeft = maxAmps;
        long totalUsed = 0L;
        for (PipeTileEntity.Connection conn : connections) {
            if (ampsLeft <= 0L) {
                break;
            }
            TileEntity destTe = conn.getTileEntity();
            if (destTe == null || destTe instanceof PipeTileEntity) {
                continue;
            }
            long accepted = GregTechUtils.injectEu(destTe, conn.getDirection(), voltage, ampsLeft);
            if (accepted > 0L) {
                ampsLeft -= accepted;
                totalUsed += accepted;
            }
        }
        return totalUsed;
    }

    private boolean hasAcceptingDestination(List<PipeTileEntity.Connection> connections) {
        for (PipeTileEntity.Connection conn : connections) {
            TileEntity destTe = conn.getTileEntity();
            if (destTe != null && !(destTe instanceof PipeTileEntity)
                && GregTechUtils.canAcceptEuThisTick(destTe, conn.getDirection())) {
                return true;
            }
        }
        return false;
    }

    private void burnPipe(PipeLogicTileEntity tileEntity) {
        World world = tileEntity.getWorldObj();
        if (world == null || world.isRemote) {
            return;
        }
        int x = tileEntity.xCoord;
        int y = tileEntity.yCoord;
        int z = tileEntity.zCoord;
        world.playSoundEffect(x + 0.5D, y + 0.5D, z + 0.5D, "random.fizz", 0.8F, 2.0F);
        world.setBlock(x, y, z, Blocks.fire);
    }

    @Override
    public int getRate(@Nullable Upgrade upgrade) {
        if (upgrade == null) {
            return PipezMod.SERVER_CONFIG.euPipeAmperage;
        }
        switch (upgrade) {
            case BASIC:
                return PipezMod.SERVER_CONFIG.euPipeAmperageBasic;
            case IMPROVED:
                return PipezMod.SERVER_CONFIG.euPipeAmperageImproved;
            case ADVANCED:
                return PipezMod.SERVER_CONFIG.euPipeAmperageAdvanced;
            case ULTIMATE:
                return PipezMod.SERVER_CONFIG.euPipeAmperageUltimate;
            case INFINITY:
            default:
                return Integer.MAX_VALUE;
        }
    }
}
