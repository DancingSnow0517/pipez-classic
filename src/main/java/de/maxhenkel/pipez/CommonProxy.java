package de.maxhenkel.pipez;

import net.minecraftforge.common.MinecraftForge;

import cpw.mods.fml.common.FMLCommonHandler;
import cpw.mods.fml.common.Loader;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLInterModComms;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;
import de.maxhenkel.pipez.blocks.ModBlocks;
import de.maxhenkel.pipez.blocks.tileentity.ModTileEntities;
import de.maxhenkel.pipez.events.BlockEvents;
import de.maxhenkel.pipez.items.ModItems;
import de.maxhenkel.pipez.recipes.ModRecipes;

public class CommonProxy {

    public static int pipeRenderId = -1;

    public void preInit(FMLPreInitializationEvent event) {
        PipezMod.SERVER_CONFIG.load(event.getSuggestedConfigurationFile());
        ModBlocks.init();
        ModItems.init();
        ModTileEntities.init();
    }

    public void init(FMLInitializationEvent event) {
        BlockEvents blockEvents = new BlockEvents();
        MinecraftForge.EVENT_BUS.register(blockEvents);
        FMLCommonHandler.instance()
            .bus()
            .register(blockEvents);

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
}
