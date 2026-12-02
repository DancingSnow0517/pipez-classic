package de.maxhenkel.pipez;

import net.minecraft.client.Minecraft;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.util.ForgeDirection;

import cpw.mods.fml.client.registry.RenderingRegistry;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import de.maxhenkel.pipez.blocks.tileentity.PipeLogicTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;
import de.maxhenkel.pipez.client.PipeBlockRenderer;
import de.maxhenkel.pipez.client.PipeHighlightHandler;
import de.maxhenkel.pipez.gui.ExtractContainer;
import de.maxhenkel.pipez.gui.ExtractScreen;
import de.maxhenkel.pipez.gui.FilterContainer;
import de.maxhenkel.pipez.gui.FilterScreen;
import de.maxhenkel.pipez.gui.PipezGuiHandler;
import de.maxhenkel.pipez.integration.nei.NEIPipezHandler;

public class ClientProxy extends CommonProxy {

    @Override
    public void preInit(FMLPreInitializationEvent event) {
        super.preInit(event);
        pipeRenderId = RenderingRegistry.getNextAvailableRenderId();
        RenderingRegistry.registerBlockHandler(new PipeBlockRenderer());
    }

    @Override
    public void init(FMLInitializationEvent event) {
        super.init(event);
        MinecraftForge.EVENT_BUS.register(new PipeHighlightHandler());
        if (Loader.isModLoaded("NotEnoughItems")) {
            NEIPipezHandler.register();
        }
    }

    @Override
    public void handleSyncFilter(NBTTagCompound filterTag, int index) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.currentScreen instanceof FilterScreen) {
            FilterScreen screen = (FilterScreen) mc.currentScreen;
            FilterContainer container = screen.getFilterContainer();
            PipeType<?>[] types = container.getPipe()
                .getPipeTypes();
            if (index >= 0 && index < types.length && filterTag != null) {
                Filter<?, ?> filter = types[index].createFilter();
                if (filter != null) {
                    filter.readFromNBT(filterTag);
                    screen.applySyncedFilter(filter);
                }
            }
        }
    }

    @Override
    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (!(te instanceof PipeLogicTileEntity)) {
            return null;
        }
        PipeLogicTileEntity pipe = (PipeLogicTileEntity) te;
        if (id < PipezGuiHandler.FILTER_GUI_OFFSET) {
            ForgeDirection side = ForgeDirection.getOrientation(id / 10);
            int index = (id % 10) - 1;
            return new ExtractScreen(new ExtractContainer(player.inventory, pipe, side, index));
        } else {
            int rem = id - PipezGuiHandler.FILTER_GUI_OFFSET;
            ForgeDirection side = ForgeDirection.getOrientation(rem / 10);
            int index = Math.max(0, (rem % 10) - 1);
            PipeType<?>[] types = pipe.getPipeTypes();
            Filter<?, ?> filter = index < types.length ? types[index].createFilter() : null;
            return new FilterScreen(new FilterContainer(player.inventory, pipe, side, index, filter));
        }
    }
}
