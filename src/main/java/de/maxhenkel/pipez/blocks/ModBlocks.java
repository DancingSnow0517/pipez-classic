package de.maxhenkel.pipez.blocks;

import net.minecraft.block.Block;

import cpw.mods.fml.common.registry.GameRegistry;

public final class ModBlocks {

    public static ItemPipeBlock ITEM_PIPE;
    public static FluidPipeBlock FLUID_PIPE;
    public static EnergyPipeBlock ENERGY_PIPE;
    public static UniversalPipeBlock UNIVERSAL_PIPE;

    private ModBlocks() {}

    public static void init() {
        ITEM_PIPE = register(new ItemPipeBlock(), "item_pipe");
        FLUID_PIPE = register(new FluidPipeBlock(), "fluid_pipe");
        ENERGY_PIPE = register(new EnergyPipeBlock(), "energy_pipe");
        UNIVERSAL_PIPE = register(new UniversalPipeBlock(), "universal_pipe");
    }

    private static <T extends Block> T register(T block, String name) {
        GameRegistry.registerBlock(block, name);
        return block;
    }
}
