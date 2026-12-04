package de.maxhenkel.pipez.utils;

import net.minecraft.tileentity.TileEntity;
import net.minecraftforge.common.util.ForgeDirection;

import cofh.api.energy.IEnergyConnection;
import cofh.api.energy.IEnergyProvider;
import cofh.api.energy.IEnergyReceiver;
import cpw.mods.fml.common.ModAPIManager;

public final class RfUtils {

    private static Boolean rfApiAvailable;

    private RfUtils() {}

    public static boolean isRfApiAvailable() {
        if (rfApiAvailable == null) {
            rfApiAvailable = ModAPIManager.INSTANCE.hasAPI("CoFHAPI|energy");
        }
        return rfApiAvailable;
    }

    public static boolean canConnectEnergy(TileEntity te, ForgeDirection from) {
        return isRfApiAvailable() && RfBridge.canConnectEnergy(te, from);
    }

    public static boolean isEnergyReceiver(TileEntity te, ForgeDirection from) {
        return isRfApiAvailable() && RfBridge.isEnergyReceiver(te, from);
    }

    public static boolean isEnergyProvider(TileEntity te, ForgeDirection from) {
        return isRfApiAvailable() && RfBridge.isEnergyProvider(te, from);
    }

    public static int receiveEnergy(TileEntity te, ForgeDirection from, int maxReceive, boolean simulate) {
        return isRfApiAvailable() ? RfBridge.receiveEnergy(te, from, maxReceive, simulate) : 0;
    }

    public static int extractEnergy(TileEntity te, ForgeDirection from, int maxExtract, boolean simulate) {
        return isRfApiAvailable() ? RfBridge.extractEnergy(te, from, maxExtract, simulate) : 0;
    }

    public static int getEnergyStored(TileEntity te, ForgeDirection from) {
        return isRfApiAvailable() ? RfBridge.getEnergyStored(te, from) : 0;
    }

    private static final class RfBridge {

        static boolean canConnectEnergy(TileEntity te, ForgeDirection from) {
            return te instanceof IEnergyConnection conn && conn.canConnectEnergy(from);
        }

        static boolean isEnergyReceiver(TileEntity te, ForgeDirection from) {
            return te instanceof IEnergyReceiver receiver && receiver.canConnectEnergy(from);
        }

        static boolean isEnergyProvider(TileEntity te, ForgeDirection from) {
            return te instanceof IEnergyProvider provider && provider.canConnectEnergy(from);
        }

        static int receiveEnergy(TileEntity te, ForgeDirection from, int maxReceive, boolean simulate) {
            if (te instanceof IEnergyReceiver receiver) {
                return receiver.receiveEnergy(from, maxReceive, simulate);
            }
            return 0;
        }

        static int extractEnergy(TileEntity te, ForgeDirection from, int maxExtract, boolean simulate) {
            if (te instanceof IEnergyProvider provider) {
                return provider.extractEnergy(from, maxExtract, simulate);
            }
            return 0;
        }

        static int getEnergyStored(TileEntity te, ForgeDirection from) {
            if (te instanceof IEnergyProvider provider) {
                return provider.getEnergyStored(from);
            }
            if (te instanceof IEnergyReceiver receiver) {
                return receiver.getEnergyStored(from);
            }
            return 0;
        }
    }
}
