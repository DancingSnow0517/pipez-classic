package de.maxhenkel.pipez;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.World;
import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import cpw.mods.fml.common.network.NetworkRegistry;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.tileentity.ModTileEntities;
import de.maxhenkel.pipez.events.BlockEvents;
import de.maxhenkel.pipez.gui.PipezGuiHandler;
import de.maxhenkel.pipez.items.ModItems;
import de.maxhenkel.pipez.net.ModNetwork;
import de.maxhenkel.pipez.recipes.ModRecipes;

public class CommonProxy {

    public static int pipeRenderId = -1;

    public void preInit(FMLPreInitializationEvent event) {
        PipezMod.SERVER_CONFIG.load(event.getSuggestedConfigurationFile());
        ModBlocks.init();
        ModItems.init();
        ModTileEntities.init();
        ModNetwork.init();
    }

    public void init(FMLInitializationEvent event) {
        NetworkRegistry.INSTANCE.registerGuiHandler(PipezMod.instance, new PipezGuiHandler());
        MinecraftForge.EVENT_BUS.register(new BlockEvents());

        if (Loader.isModLoaded("Waila")) {
            FMLInterModComms.sendMessage(
                "Waila",
                "register",
                "de.maxhenkel.pipez.integration.waila.WailaPipezProvider.callbackRegister");
        }
    }

    public void postInit(FMLPostInitializationEvent event) {
        ModRecipes.init();
    }

    public void handleSyncFilter(NBTTagCompound filterTag, int index) {}

    public Object getClientGuiElement(int id, EntityPlayer player, World world, int x, int y, int z) {
        return null;
    }
}
