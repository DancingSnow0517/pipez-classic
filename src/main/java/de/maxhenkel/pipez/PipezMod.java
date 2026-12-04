package de.maxhenkel.pipez;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import cpw.mods.fml.common.Mod;
import cpw.mods.fml.common.SidedProxy;
import cpw.mods.fml.common.event.FMLInitializationEvent;
import cpw.mods.fml.common.event.FMLPostInitializationEvent;
import cpw.mods.fml.common.event.FMLPreInitializationEvent;

@Mod(
    modid = PipezMod.MODID,
    version = Tags.VERSION,
    name = "Pipez",
    acceptedMinecraftVersions = "[1.7.10]",
    dependencies = "required-after:gtnhlib;required-after:modularui2;after:gregtech;after:etfuturum")
public class PipezMod {

    public static final String MODID = "pipez";
    public static final Logger LOGGER = LogManager.getLogger(MODID);

    @Mod.Instance(MODID)
    public static PipezMod instance;

    @SidedProxy(clientSide = "de.maxhenkel.pipez.ClientProxy", serverSide = "de.maxhenkel.pipez.CommonProxy")
    public static CommonProxy proxy;

    public static ServerConfig SERVER_CONFIG = new ServerConfig();

    @Mod.EventHandler
    public void preInit(FMLPreInitializationEvent event) {
        proxy.preInit(event);
    }

    @Mod.EventHandler
    public void init(FMLInitializationEvent event) {
        proxy.init(event);
    }

    @Mod.EventHandler
    public void postInit(FMLPostInitializationEvent event) {
        proxy.postInit(event);
    }
}
