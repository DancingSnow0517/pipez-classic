package de.maxhenkel.pipez.utils;

import net.minecraft.init.Blocks;
import net.minecraft.inventory.ISidedInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.IBlockAccess;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import cpw.mods.fml.common.Loader;
import gregtech.api.GregTechAPI;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.metatileentity.IMetaTileEntityCable;
import gregtech.api.interfaces.tileentity.IEnergyConnected;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.metatileentity.BaseMetaPipeEntity;
import gregtech.api.metatileentity.BaseMetaTileEntity;
import gregtech.api.metatileentity.MetaPipeEntity;
import gregtech.api.metatileentity.MetaTileEntity;
import gregtech.api.metatileentity.implementations.MTECable;
import gregtech.common.covers.Cover;
import gregtech.common.covers.CoverFluidRegulator;

public final class GregTechUtils {

    private static Boolean gregTechLoaded;

    private GregTechUtils() {}

    public static boolean isGregTechLoaded() {
        if (gregTechLoaded == null) {
            gregTechLoaded = Loader.isModLoaded("gregtech");
        }
        return gregTechLoaded;
    }

    public static boolean isGregTechTileEntity(TileEntity te) {
        return isGregTechLoaded() && GtBridge.isGregTechTileEntity(te);
    }

    public static boolean canConnectItem(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && GtBridge.canConnectItem(te, side);
    }

    public static boolean canConnectFluid(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && GtBridge.canConnectFluid(te, side);
    }

    public static boolean canConnectEu(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && GtBridge.canConnectEu(te, side);
    }

    public static boolean isEuReceiver(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && GtBridge.isEuReceiver(te, side);
    }

    public static boolean canAcceptEuThisTick(TileEntity te, ForgeDirection side) {
        return isGregTechLoaded() && GtBridge.canAcceptEuThisTick(te, side);
    }

    public static boolean isGtCable(TileEntity te) {
        return isGregTechLoaded() && GtBridge.isGtCable(te);
    }

    public static boolean hasAdjacentGtCable(IBlockAccess world, int x, int y, int z) {
        if (!isGregTechLoaded()) {
            return false;
        }
        for (ForgeDirection dir : ForgeDirection.VALID_DIRECTIONS) {
            TileEntity te = world.getTileEntity(x + dir.offsetX, y + dir.offsetY, z + dir.offsetZ);
            if (te != null && GtBridge.isGtCable(te)) {
                return true;
            }
        }
        return false;
    }

    public static long injectEu(TileEntity te, ForgeDirection side, long voltage, long amperage) {
        if (!isGregTechLoaded() || voltage <= 0L || amperage <= 0L) {
            return 0L;
        }
        return GtBridge.injectEu(te, side, voltage, amperage);
    }

    public static boolean tryConnectCable(TileEntity te, ForgeDirection side, long pipeVoltage) {
        return isGregTechLoaded() && GtBridge.tryConnectCable(te, side, pipeVoltage);
    }

    public static void syncGtCableConnections(World world, int x, int y, int z) {
        if (!isGregTechLoaded() || world.isRemote) {
            return;
        }
        GtBridge.syncGtCableConnections(world, x, y, z);
    }

    public static void notifyGtCableUpdate(World world, int x, int y, int z) {
        if (!isGregTechLoaded() || world.isRemote) {
            return;
        }
        GtBridge.notifyGtCableUpdate(world, x, y, z);
    }

    private static final class GtBridge {

        private static final ItemStack PROBE_STACK = new ItemStack(Blocks.stone);

        static boolean isGregTechTileEntity(TileEntity te) {
            return te instanceof IGregTechTileEntity;
        }

        static boolean canConnectItem(TileEntity te, ForgeDirection side) {
            if (!(te instanceof IGregTechTileEntity gtTe) || !(te instanceof ISidedInventory sidedInv)) {
                return false;
            }
            if (!gtTe.canAccessData()) {
                return false;
            }
            int[] slots = sidedInv.getAccessibleSlotsFromSide(side.ordinal());
            if (slots == null || slots.length == 0) {
                return false;
            }
            if (te instanceof BaseMetaTileEntity) {
                IMetaTileEntity mte = gtTe.getMetaTileEntity();
                if (mte instanceof MetaTileEntity meta) {
                    return canAccessAnySlotAtSide(gtTe, meta, slots, side);
                }
            }
            return true;
        }

        private static boolean canAccessAnySlotAtSide(IGregTechTileEntity gtTe, MetaTileEntity meta, int[] slots,
            ForgeDirection side) {
            Cover cover = gtTe.getCoverAtSide(side);
            for (int slot : slots) {
                if (cover.letsItemsOut(slot) && meta.allowPullStack(gtTe, slot, side, PROBE_STACK)) {
                    return true;
                }
                if (cover.letsItemsIn(slot) && meta.allowPutStack(gtTe, slot, side, PROBE_STACK)) {
                    return true;
                }
            }
            return false;
        }

        static boolean canConnectFluid(TileEntity te, ForgeDirection side) {
            if (!(te instanceof IGregTechTileEntity gtTe) || !(te instanceof IFluidHandler fluidHandler)) {
                return false;
            }
            if (!gtTe.canAccessData()) {
                return false;
            }
            if (gtTe.getCoverAtSide(side) instanceof CoverFluidRegulator) {
                return true;
            }
            FluidTankInfo[] tanks = fluidHandler.getTankInfo(side);
            if (tanks == null || tanks.length == 0) {
                return false;
            }
            if (te instanceof BaseMetaTileEntity) {
                IMetaTileEntity mte = gtTe.getMetaTileEntity();
                if (mte instanceof MetaTileEntity meta) {
                    return meta.isLiquidInput(side) || meta.isLiquidOutput(side);
                }
            }
            return true;
        }

        static boolean isGtCable(TileEntity te) {
            return te instanceof BaseMetaPipeEntity bmpe && bmpe.canAccessData()
                && bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable;
        }

        private static boolean isCableConnectedAtSide(BaseMetaPipeEntity bmpe, ForgeDirection side) {
            if (bmpe.isServerSide() && bmpe.getMetaTileEntity() instanceof MetaPipeEntity pipe) {
                return pipe.isConnectedAtSide(side);
            }
            return (bmpe.getConnections() & side.flag) != 0;
        }

        static boolean canConnectEu(TileEntity te, ForgeDirection side) {
            if (te instanceof BaseMetaPipeEntity bmpe && bmpe.canAccessData()
                && bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable) {
                if (!isCableConnectedAtSide(bmpe, side)) {
                    return false;
                }
                Cover cover = bmpe.getCoverAtSide(side);
                return cover.letsEnergyIn() || cover.letsEnergyOut();
            }
            if (te instanceof IEnergyConnected energy) {
                return energy.inputEnergyFrom(side, false) || energy.outputsEnergyTo(side, false);
            }
            return false;
        }

        static boolean isEuReceiver(TileEntity te, ForgeDirection side) {
            if (te instanceof BaseMetaPipeEntity bmpe && bmpe.canAccessData()
                && bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable) {
                return isCableConnectedAtSide(bmpe, side);
            }
            if (te instanceof IEnergyConnected energy) {
                return energy.inputEnergyFrom(side, false);
            }
            return false;
        }

        static boolean canAcceptEuThisTick(TileEntity te, ForgeDirection side) {
            if (te instanceof BaseMetaTileEntity bmte) {
                return bmte.inputEnergyFrom(side) && bmte.canAcceptEnergyThisTick();
            }
            if (te instanceof BaseMetaPipeEntity bmpe) {
                if (bmpe.canAccessData() && bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable) {
                    return isCableConnectedAtSide(bmpe, side);
                }
                return false;
            }
            if (te instanceof IEnergyConnected energy) {
                return energy.inputEnergyFrom(side);
            }
            return false;
        }

        static boolean tryConnectCable(TileEntity te, ForgeDirection side, long pipeVoltage) {
            if (!(te instanceof BaseMetaPipeEntity bmpe) || !bmpe.canAccessData()) {
                return false;
            }
            if (!(bmpe.getMetaTileEntity() instanceof MTECable cable)) {
                return false;
            }
            if (pipeVoltage < cable.mVoltage) {
                return false;
            }
            if (cable.connect(side) > 0) {
                bmpe.updateConnections();
                bmpe.syncConnectionToClient();
                return true;
            }
            return false;
        }

        static void syncGtCableConnections(World world, int x, int y, int z) {
            if (!world.blockExists(x, y, z)) {
                return;
            }
            TileEntity te = world.getTileEntity(x, y, z);
            if (te instanceof BaseMetaPipeEntity bmpe && bmpe.canAccessData()
                && bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable) {
                bmpe.updateConnections();
                bmpe.syncConnectionToClient();
            }
        }

        static long injectEu(TileEntity te, ForgeDirection side, long voltage, long amperage) {
            if (te instanceof IEnergyConnected energy) {
                return energy.injectEnergyUnits(side, voltage, amperage);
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
                if (te instanceof BaseMetaPipeEntity bmpe && bmpe.getMetaTileEntity() instanceof IMetaTileEntityCable) {
                    bmpe.onNeighborBlockChange(nx, ny, nz);
                    GregTechAPI.causeCableUpdate(world, nx, ny, nz);
                }
            }
        }
    }
}
