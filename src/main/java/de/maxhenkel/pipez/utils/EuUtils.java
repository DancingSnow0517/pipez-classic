package de.maxhenkel.pipez.utils;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.Loader;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.metatileentity.IMetaTileEntityCable;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;

public final class EuUtils {

    private static Boolean gregTechLoaded;

    private EuUtils() {}

    public static boolean isGregTechLoaded() {
        if (gregTechLoaded == null) {
            gregTechLoaded = Loader.isModLoaded("gregtech");
        }
        return gregTechLoaded;
    }

    public static boolean canConnectEu(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && te != null && GtBridge.canConnectEu(te, side);
    }

    public static boolean isEuReceiver(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && te != null && GtBridge.isEuReceiver(te, side);
    }

    public static boolean canAcceptEuThisTick(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && te != null && GtBridge.canAcceptEuThisTick(te, side);
    }

    public static boolean isGtCable(TileEntity te) {
        return isGregTechLoaded() && te != null && GtBridge.isGtCable(te);
    }

    public static boolean hasAdjacentGtCable(IBlockAccess world, int x, int y, int z) {
        if (!isGregTechLoaded() || world == null) {
            return false;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = world.getTileEntity(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ);
            if (GtBridge.isGtCable(te)) {
                return true;
            }
        }
        return false;
    }

    public static long injectEu(TileEntity te, ForgeDirection side, long voltage, long amperage) {
        if (!isGregTechLoaded() || te == null || voltage <= 0L || amperage <= 0L) {
            return 0L;
        }
        return GtBridge.injectEu(te, side, voltage, amperage);
    }

    public static void notifyGtCableUpdate(World world, int x, int y, int z) {
        if (!isGregTechLoaded() || world == null || world.isRemote) {
            return;
        }
        GtBridge.notifyGtCableUpdate(world, x, y, z);
    }

    private static final class GtBridge {

        static boolean isGtCable(TileEntity te) {
            return te instanceof BaseMetaPipeEntity
                && ((BaseMetaPipeEntity) te).getMetaTileEntity() instanceof IMetaTileEntityCable;
        }

        static boolean canConnectEu(TileEntity te, ForgeDirection side) {
            if (isGtCable(te)) {
                return true;
            }
            if (te instanceof IEnergyConnected) {
                IEnergyConnected energy = (IEnergyConnected) te;
                return energy.inputEnergyFrom(side, false) || energy.outputsEnergyTo(side, false);
            }
            return false;
        }

        static boolean isEuReceiver(TileEntity te, ForgeDirection side) {
            if (isGtCable(te)) {
                return true;
            }
            if (te instanceof IEnergyConnected) {
                return ((IEnergyConnected) te).inputEnergyFrom(side, false);
            }
            return false;
        }

        static boolean canAcceptEuThisTick(TileEntity te, ForgeDirection side) {
            if (te instanceof BaseMetaTileEntity) {
                BaseMetaTileEntity bmte = (BaseMetaTileEntity) te;
                return bmte.inputEnergyFrom(side) && bmte.canAcceptEnergyThisTick();
            }
            if (te instanceof BaseMetaPipeEntity) {
                BaseMetaPipeEntity bmpe = (BaseMetaPipeEntity) te;
                if (bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable) {
                    return (bmpe.getConnections() & side.flag) != 0;
                }
                return false;
            }
            if (te instanceof IEnergyConnected) {
                return ((IEnergyConnected) te).inputEnergyFrom(side);
            }
            return false;
        }

        static long injectEu(TileEntity te, ForgeDirection side, long voltage, long amperage) {
            if (te instanceof IEnergyConnected) {
                return ((IEnergyConnected) te).injectEnergyUnits(side, voltage, amperage);
            }
            return 0L;
        }

        static void notifyGtCableUpdate(World world, int x, int y, int z) {
            for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
                int nx = x + dir.offsetX;
                int ny = y + dir.offsetY;
                int nz = z + dir.offsetZ;
                if (!world.blockExists(nx, ny, nz)) {
                    continue;
                }
                TileEntity te = world.getTileEntity(nx, ny, nz);
                if (te instanceof BaseMetaPipeEntity
                    && ((BaseMetaPipeEntity) te).getMetaTileEntity() instanceof IMetaTileEntityCable) {
                    ((BaseMetaPipeEntity) te).onNeighborBlockChange(nx, ny, nz);
                    GregTechAPI.causeCableUpdate(world, nx, ny, nz);
                }
            }
        }
    }
}
