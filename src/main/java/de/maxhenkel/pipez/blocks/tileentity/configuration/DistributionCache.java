package de.maxhenkel.pipez.blocks.tileentity.configuration;

import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.item.ItemStack;

import de.maxhenkel.pipez.blocks.tileentity.UpgradeTileEntity;
import de.maxhenkel.pipez.blocks.tileentity.types.PipeType;

public class DistributionCache extends CachedPipeConfiguration<UpgradeTileEntity.Distribution> {

    public DistributionCache(Supplier<ItemStack[]> upgradeInventory,
        Function<PipeType<?>, UpgradeTileEntity.Distribution> defaultValue, Runnable onDirty) {
        super(upgradeInventory, defaultValue, onDirty);
    }

    @Override
    public UpgradeTileEntity.Distribution get(PipeType<?> pipeType, ItemStack stack) {
        return pipeType.getDistribution(stack);
    }

    @Override
    public void set(PipeType<?> pipeType, ItemStack stack, UpgradeTileEntity.Distribution value) {
        pipeType.setDistribution(stack, value);
    }
}
