package de.maxhenkel.pipez.blocks;

import net.minecraft.item.ItemStack;

import cpw.mods.fml.common.registry.GameRegistry;
import de.maxhenkel.pipez.EuTier;

public final class ModBlocks {

    public static PipeBlock PIPE;

    private ModBlocks() {}

    public static void init() {
        PIPE = new PipeBlock();
        GameRegistry.registerBlock(PIPE, PipeItemBlock.class, "pipe");
    }

    public static ItemStack createPipeStack(int variant, int count) {
        return new ItemStack(PIPE, count, PipeBlock.getVariant(variant));
    }

    public static ItemStack createEuPipeStack(EuTier tier, int count) {
        return new ItemStack(PIPE, count, PipeBlock.getMetaForEuTier(tier));
    }
}
