package de.maxhenkel.pipez.blocks;

import java.util.EnumMap;
import java.util.Map;

import net.minecraft.block.Block;

import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.EuTier;

public final class ModBlocks {

    public static ItemPipeBlock ITEM_PIPE;
    public static FluidPipeBlock FLUID_PIPE;
    public static EnergyPipeBlock ENERGY_PIPE;
    public static UniversalPipeBlock UNIVERSAL_PIPE;
    public static final Map<EuTier, EuPipeBlock> EU_PIPES = new EnumMap<>(EuTier.class);

    private ModBlocks() {}

    public static void init() {
        ITEM_PIPE = register(new ItemPipeBlock(), "item_pipe");
        FLUID_PIPE = register(new FluidPipeBlock(), "fluid_pipe");
        ENERGY_PIPE = register(new EnergyPipeBlock(), "energy_pipe");
        UNIVERSAL_PIPE = register(new UniversalPipeBlock(), "universal_pipe");

        for (EuTier tier : EuTier.values()) {
            EuPipeBlock euPipe = new EuPipeBlock(tier);
            GameRegistry.registerBlock(euPipe, EuPipeItemBlock.class, tier.getBlockName());
            EU_PIPES.put(tier, euPipe);
        }
    }

    public static EuPipeBlock getEuPipe(EuTier tier) {
        return EU_PIPES.get(tier);
    }

    private static <T extends Block> T register(T block, String name) {
        GameRegistry.registerBlock(block, name);
        return block;
    }
}
