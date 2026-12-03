package de.maxhenkel.pipez.blocks.tileentity;

import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.cleanroommc.modularui.api.IGuiHolder;
import com.cleanroommc.modularui.factory.SidedPosGuiData;
import com.cleanroommc.modularui.screen.ModularPanel;
import com.cleanroommc.modularui.screen.UISettings;
import com.cleanroommc.modularui.value.sync.PanelSyncManager;

import cofh.api.energy.IEnergyReceiver;
import cpw.mods.fml.common.Optional;
import de.maxhenkel.pipez.blocks.tileentity.types.EnergyPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.EuPipeType;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.gui.PipeGuiFactory;
import gregtech.api.interfaces.tileentity.IEnergyConnected;

@Optional.InterfaceList({ @Optional.Interface(iface = "cofh.api.energy.IEnergyReceiver", modid = "CoFHAPI|energy"),
    @Optional.Interface(iface = "gregtech.api.interfaces.tileentity.IEnergyConnected", modid = "gregtech") })
public abstract class PipeLogicTileEntity extends UpgradeTileEntity
    implements IEnergyReceiver, IEnergyConnected, IGuiHolder<SidedPosGuiData> {

    protected final PipeType<?>[] types;
    protected final int[][] rrIndex;
    protected final long[] lastEnergyReceived;
    protected final long[] euLastTick;
    protected final long[] euAmpsUsedThisTick;

    private int recursionDepth;

    public PipeLogicTileEntity(PipeType<?>[] types) {
        super();
        this.types = types;
        this.rrIndex = new int[6][types.length];
        this.lastEnergyReceived = new long[6];
        this.euLastTick = new long[6];
        this.euAmpsUsedThisTick = new long[6];
    }

    public boolean hasType(PipeType<?> type) {
        for (PipeType<?> t : types) {
            if (t == type) {
                return true;
            }
        }
        return false;
    }

    public int getRoundRobinIndex(ForgeDirection direction, PipeType<?> pipeType) {
        if (direction == ForgeDirection.UNKNOWN) {
            return 0;
        }
        return rrIndex[direction.ordinal()][getIndex(pipeType)];
    }

    public void setRoundRobinIndex(ForgeDirection direction, PipeType<?> pipeType, int value) {
        if (direction == ForgeDirection.UNKNOWN) {
            return;
        }
        rrIndex[direction.ordinal()][getIndex(pipeType)] = value;
    }

    public long getLastEnergyReceived(ForgeDirection side) {
        if (side == ForgeDirection.UNKNOWN) {
            return 0L;
        }
        return lastEnergyReceived[side.ordinal()];
    }

    public boolean isEnabled(ForgeDirection side, PipeType<?> pipeType) {
        return getRedstoneMode(side, pipeType) != RedstoneMode.ALWAYS_OFF;
    }

    public int getPreferredPipeIndex(ForgeDirection side) {
        for (int i = 0; i < types.length; i++) {
            if (isEnabled(side, types[i])) {
                return i;
            }
        }
        return 0;
    }

    public boolean shouldWork(ForgeDirection side, PipeType<?> pipeType) {
        RedstoneMode redstoneMode = getRedstoneMode(side, pipeType);
        if (redstoneMode == RedstoneMode.ALWAYS_OFF) {
            return false;
        } else if (redstoneMode == RedstoneMode.OFF_WHEN_POWERED) {
            return !isRedstonePowered();
        } else if (redstoneMode == RedstoneMode.ON_WHEN_POWERED) {
            return isRedstonePowered();
        } else {
            return true;
        }
    }

    public boolean isRedstonePowered() {
        return worldObj != null && worldObj.isBlockIndirectlyGettingPowered(xCoord, yCoord, zCoord);
    }

    public PipeType<?>[] getPipeTypes() {
        return types;
    }

    public int getIndex(PipeType<?> pipeType) {
        for (int i = 0; i < types.length; i++) {
            if (types[i] == pipeType) {
                return i;
            }
        }
        return 0;
    }

    @Override
    public void updateEntity() {
        super.updateEntity();
        if (worldObj == null || worldObj.isRemote) {
            return;
        }
        for (PipeType<?> type : types) {
            type.tick(this);
        }
    }

    @Override
    public boolean canInsert(World world, Connection connection) {
        for (PipeType<?> type : types) {
            if (type.canInsert(connection)) {
                return true;
            }
        }
        return false;
    }

    public boolean pushRecursion() {
        if (recursionDepth >= 1) {
            return true;
        }
        recursionDepth++;
        return false;
    }

    public void popRecursion() {
        if (recursionDepth > 0) {
            recursionDepth--;
        }
    }

    @Override
    @Optional.Method(modid = "CoFHAPI|energy")
    public boolean canConnectEnergy(ForgeDirection from) {
        return from != ForgeDirection.UNKNOWN && hasType(EnergyPipeType.INSTANCE) && isExtracting(from);
    }

    @Override
    @Optional.Method(modid = "CoFHAPI|energy")
    public int receiveEnergy(ForgeDirection from, int maxReceive, boolean simulate) {
        if (worldObj == null || worldObj.isRemote || !canConnectEnergy(from)) {
            return 0;
        }
        if (!simulate) {
            lastEnergyReceived[from.ordinal()] = worldObj.getTotalWorldTime();
        }
        return EnergyPipeType.INSTANCE.receive(this, from, maxReceive, simulate);
    }

    @Override
    @Optional.Method(modid = "CoFHAPI|energy")
    public int getEnergyStored(ForgeDirection from) {
        return 0;
    }

    @Override
    @Optional.Method(modid = "CoFHAPI|energy")
    public int getMaxEnergyStored(ForgeDirection from) {
        return hasType(EnergyPipeType.INSTANCE) && isExtracting(from) ? EnergyPipeType.INSTANCE.getRate(this, from) : 0;
    }

    public long getRemainingEuAmpsThisTick(ForgeDirection side, long maxAmps) {
        if (worldObj == null || side == ForgeDirection.UNKNOWN) {
            return 0L;
        }
        int ord = side.ordinal();
        long now = worldObj.getTotalWorldTime();
        if (euLastTick[ord] != now) {
            euLastTick[ord] = now;
            euAmpsUsedThisTick[ord] = 0L;
        }
        return Math.max(0L, maxAmps - euAmpsUsedThisTick[ord]);
    }

    public void recordEuAmpsUsedThisTick(ForgeDirection side, long amps) {
        if (worldObj == null || side == ForgeDirection.UNKNOWN || amps <= 0L) {
            return;
        }
        int ord = side.ordinal();
        long now = worldObj.getTotalWorldTime();
        if (euLastTick[ord] != now) {
            euLastTick[ord] = now;
            euAmpsUsedThisTick[ord] = 0L;
        }
        euAmpsUsedThisTick[ord] += amps;
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public byte getColorization() {
        return -1;
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public byte setColorization(byte aColor) {
        return -1;
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public boolean inputEnergyFrom(ForgeDirection side) {
        return side != ForgeDirection.UNKNOWN && hasType(EuPipeType.INSTANCE) && isExtracting(side);
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public boolean inputEnergyFrom(ForgeDirection side, boolean waitForActive) {
        return inputEnergyFrom(side);
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public boolean outputsEnergyTo(ForgeDirection side) {
        return side != ForgeDirection.UNKNOWN && hasType(EuPipeType.INSTANCE)
            && !isExtracting(side)
            && !isDisconnected(side);
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public boolean outputsEnergyTo(ForgeDirection side, boolean waitForActive) {
        return outputsEnergyTo(side);
    }

    @Override
    @Optional.Method(modid = "gregtech")
    public long injectEnergyUnits(ForgeDirection side, long aVoltage, long aAmperage) {
        if (worldObj == null || worldObj.isRemote || !inputEnergyFrom(side)) {
            return 0L;
        }
        return EuPipeType.INSTANCE.inject(this, side, aVoltage, aAmperage);
    }

    @Override
    public ModularPanel buildUI(SidedPosGuiData data, PanelSyncManager syncManager, UISettings settings) {
        return PipeGuiFactory.buildUI(this, data, syncManager, settings);
    }
}
