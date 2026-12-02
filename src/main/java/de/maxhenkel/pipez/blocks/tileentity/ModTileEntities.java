package de.maxhenkel.pipez.blocks.tileentity;

import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.PipezMod;

public final class ModTileEntities {

    private ModTileEntities() {}

    public static void init() {
        GameRegistry.registerTileEntity(ItemPipeTileEntity.class, PipezMod.MODID + ":item_pipe");
        GameRegistry.registerTileEntity(FluidPipeTileEntity.class, PipezMod.MODID + ":fluid_pipe");
        GameRegistry.registerTileEntity(EnergyPipeTileEntity.class, PipezMod.MODID + ":energy_pipe");
        GameRegistry.registerTileEntity(UniversalPipeTileEntity.class, PipezMod.MODID + ":universal_pipe");
        GameRegistry.registerTileEntity(EuPipeTileEntity.class, PipezMod.MODID + ":eu_pipe");
    }
}
