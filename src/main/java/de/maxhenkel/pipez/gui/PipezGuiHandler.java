package de.maxhenkel.pipez.gui;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.common.network.IGuiHandler;
import de.maxhenkel.pipez.Filter;
import de.maxhenkel.pipez.PipezMod;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.net.ModNetwork;
import de.maxhenkel.pipez.net.SyncFilterMessage;

public class PipezGuiHandler implements IGuiHandler {

    public static final int FILTER_GUI_OFFSET = 100;
    private static final Map<UUID, Filter<?, ?>> PENDING_FILTERS = new ConcurrentHashMap<>();

    public static void openExtractGui(EntityPlayer player, PipeLogicTileEntity pipe, ForgeDirection side, int index) {
        int encodedIndex = Math.max(-1, Math.min(index, 8)) + 1;
        int guiId = side.ordinal() * 10 + encodedIndex;
        player.openGui(PipezMod.instance, guiId, pipe.getWorldObj(), pipe.xCoord, pipe.yCoord, pipe.zCoord);
    }

    public static void openFilterGui(EntityPlayerMP player, PipeLogicTileEntity pipe, ForgeDirection side, int index,
        Filter<?, ?> filter) {
        PENDING_FILTERS.put(player.getUniqueID(), filter);
        int encodedIndex = Math.max(0, Math.min(index, 8)) + 1;
        int guiId = FILTER_GUI_OFFSET + side.ordinal() * 10 + encodedIndex;
        player.openGui(PipezMod.instance, guiId, pipe.getWorldObj(), pipe.xCoord, pipe.yCoord, pipe.zCoord);
        ModNetwork.INSTANCE.sendTo(new SyncFilterMessage(filter, index), player);
    }

    @Override
    public Object getServerGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof PipeLogicTileEntity)) {
            return null;
        }
        PipeLogicTileEntity pipe = (PipeLogicTileEntity) te;
        if (id < FILTER_GUI_OFFSET) {
            ForgeDirection side = ForgeDirection.getOrientation(id / 10);
            int index = (id % 10) - 1;
            return new ExtractContainer(player.inventory, pipe, side, index);
        } else {
            int rem = id - FILTER_GUI_OFFSET;
            ForgeDirection side = ForgeDirection.getOrientation(rem / 10);
            int index = Math.max(0, (rem % 10) - 1);
            Filter<?, ?> filter = PENDING_FILTERS.remove(player.getUniqueID());
            if (filter == null) {
                PipeType<?>[] types = pipe.getPipeTypes();
                if (index < types.length) {
                    filter = types[index].createFilter();
                }
            }
            return new FilterContainer(player.inventory, pipe, side, index, filter);
        }
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return PipezMod.proxy.getClientGuiElement(id, player, world, x, y, z);
    }
}
